package physics;

import model.Ball;
import sync.CyclicBarrier;

import java.util.List;

/**
 * Thread worker per la fisica parallela.
 *
 * Ogni worker è responsabile di un sottoinsieme (slice) della lista di palline.
 * Per ogni frame, il ciclo è:
 *
 *   1. Aspetta il segnale di inizio dal Master  (startBarrier)
 *   2. Calcola updatePosition + handleBorderCollision sulla sua slice
 *   3. Segnala al Master che ha finito               (endBarrier)
 *
 * Il Master, dopo endBarrier, esegue resolveBallCollisions (sequenziale)
 * e poi avvia il prossimo sotto-passo (friction), sempre con lo stesso schema.
 *
 * Usare due fasi separate (posizione | frizione) permette al Master di
 * eseguire la collision detection tra le due fasi senza alcun lock aggiuntivo,
 * perché i worker sono fermi alla barriera.
 */
public class PhysicsWorker extends Thread {

    // Riferimento condiviso alla lista viva di palline (aggiornata dal Master ogni frame)
    private volatile List<Ball> balls;

    // Indici della slice assegnata a questo worker [fromIndex, toIndex)
    private volatile int fromIndex;
    private volatile int toIndex;

    // dt corrente, impostato dal Master prima di ogni fase
    private volatile double dt;
    private volatile double friction;

    // Quale sotto-passo eseguire in questo ciclo
    private volatile Task currentTask = Task.NONE;

    private final CyclicBarrier startBarrier;
    private final CyclicBarrier endBarrier;

    private volatile boolean running = true;

    public enum Task {
        NONE,
        UPDATE_POSITION,   // aggiorna posizione + rimbalzo sui bordi
        APPLY_FRICTION     // applica attrito
    }

    public PhysicsWorker(String name, CyclicBarrier startBarrier, CyclicBarrier endBarrier) {
        super(name);
        this.startBarrier = startBarrier;
        this.endBarrier = endBarrier;
        setDaemon(true);  // muore quando muore il main thread
    }

    /**
     * Configura la slice e il task per il prossimo ciclo.
     * Chiamato dal Master prima di aprire la startBarrier.
     */
    public void configure(List<Ball> balls, int from, int to, double dt, double friction, Task task) {
        this.balls = balls;
        this.fromIndex = from;
        this.toIndex = to;
        this.dt = dt;
        this.friction = friction;
        this.currentTask = task;
    }

    @Override
    public void run() {
        while (running) {
            try {
                // --- FASE 1: aspetta il via dal Master ---
                startBarrier.await();

                if (!running) break;

                // --- FASE 2: esegui il task sulla slice ---
                executeTask();

                // --- FASE 3: segnala al Master che ho finito ---
                endBarrier.await();

            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }
    }

    private void executeTask() {
        List<Ball> snapshot = balls;   // copia locale del riferimento (volatile read una volta)
        int from = fromIndex;
        int to = Math.min(toIndex, snapshot.size());  // bounds-safe se le palline cambiano numero

        switch (currentTask) {
            case UPDATE_POSITION -> {
                for (int i = from; i < to; i++) {
                    Ball b = snapshot.get(i);
                    if (b.isActive()) {
                        b.updatePosition(dt);
                    }
                }
            }
            case APPLY_FRICTION -> {
                for (int i = from; i < to; i++) {
                    Ball b = snapshot.get(i);
                    if (b.isActive()) {
                        b.applyFriction(friction);
                    }
                }
            }
            case NONE -> {
                // Usato come task "svegliati e muori" durante lo shutdown
            }
        }
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}

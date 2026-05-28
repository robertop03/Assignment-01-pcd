package physics;

import model.Ball;
import model.GameState;
import sync.CyclicBarrier;

import java.util.List;

/**
 * Thread Master del game loop fisico.
 *
 * Architettura thread (versione 1 — monitor custom, no Executor):
 *
 *   1 thread  → PhysicsEngine (questo, il Master / game loop)
 *   1 thread  → BotController (asincrono, già esistente)
 *   1 thread  → EDT Swing (rendering, già gestito da Swing)
 *   N thread  → PhysicsWorker (N = numero di core logici)
 *   ─────────────────────────────────────────────────────
 *   Totale    → 3 + N thread
 *
 * Protocollo di sincronizzazione per ogni frame:
 *
 *   Master configura i worker  (slice + task)
 *        ↓
 *   [startBarrier] — Master + N worker si sincronizzano
 *        ↓  worker eseguono UPDATE_POSITION in parallelo
 *   [endBarrier]   — Master aspetta la fine di tutti i worker
 *        ↓
 *   Master esegue handleBorderCollisions + resolveBallCollisions (sequenziale)
 *        ↓
 *   Master configura i worker  (task = APPLY_FRICTION)
 *   [startBarrier] → worker eseguono APPLY_FRICTION in parallelo
 *   [endBarrier]   → Master riprende il controllo
 *        ↓
 *   Master esegue checkHoles, removeInactive, changeTurn, sleep(16ms)
 */
public class PhysicsEngine extends Thread {

    private final GameState gameState;
    private volatile boolean running;

    private final int nWorkers;
    private final PhysicsWorker[] workers;

    // +1 perché il Master stesso partecipa alle barriere
    private final CyclicBarrier startBarrier;
    private final CyclicBarrier endBarrier;

    public PhysicsEngine(GameState gameState) {
        super("physics-engine-master");
        this.gameState = gameState;
        this.running = true;

        this.nWorkers = Runtime.getRuntime().availableProcessors();

        // Il Master partecipa alle barriere: parties = nWorkers + 1
        this.startBarrier = new CyclicBarrier(nWorkers + 1);
        this.endBarrier   = new CyclicBarrier(nWorkers + 1);

        this.workers = new PhysicsWorker[nWorkers];
        for (int i = 0; i < nWorkers; i++) {
            workers[i] = new PhysicsWorker("physics-worker-" + i, startBarrier, endBarrier);
            workers[i].start();
        }

        System.out.println("[PhysicsEngine] Avviato con " + nWorkers + " worker thread.");
    }

    @Override
    public void run() {
        long previousTime = System.nanoTime();

        while (running) {
            long currentTime = System.nanoTime();
            double dt = (currentTime - previousTime) / 1_000_000_000.0;
            previousTime = currentTime;

            try {
                gameState.parallelStep(dt * 60, this);
            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
                break;
            }

            try {
                Thread.sleep(16); // ~60 FPS
            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }

        shutdownWorkers();
    }

    /**
     * Esegue una fase parallela su tutti i worker.
     *
     * Il Master:
     *  1. Distribuisce la slice a ogni worker
     *  2. Entra in startBarrier → tutti partono insieme
     *  3. Non fa nulla durante la fase worker (è bloccato in endBarrier)
     *  4. Esce da endBarrier → tutti i worker hanno finito
     *
     * @param balls   lista corrente di palline (può cambiare taglia tra frame)
     * @param dt      delta time
     * @param friction coefficiente di attrito
     * @param task    il sotto-passo da eseguire
     */
    public void runParallelPhase(List<Ball> balls, double dt, double friction,
                                  PhysicsWorker.Task task)
            throws InterruptedException {

        int total = balls.size();
        int slice = (total + nWorkers - 1) / nWorkers; // ceil division

        for (int i = 0; i < nWorkers; i++) {
            int from = i * slice;
            int to   = Math.min(from + slice, total);
            workers[i].configure(balls, from, to, dt, friction, task);
        }

        // Via! Master entra in startBarrier → sblocca i worker
        startBarrier.await();

        // Master aspetta che tutti i worker abbiano finito
        endBarrier.await();
    }

    /**
     * Ferma tutti i worker inviando un interrupt e configurando un task NONE
     * che li fa uscire dal ciclo.
     */
    private void shutdownWorkers() {
        for (PhysicsWorker w : workers) {
            w.shutdown();
        }
        // Sveglia i worker bloccati in startBarrier.await() con un interrupt
        // (shutdown() chiama interrupt() sul worker thread, che lancia
        // InterruptedException dentro CyclicBarrier.await() → il worker esce)
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}

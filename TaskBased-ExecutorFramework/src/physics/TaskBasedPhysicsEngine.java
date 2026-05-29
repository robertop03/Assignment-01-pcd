package physics;

import model.Ball;
import model.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Game loop della versione Task-based.
 *
 * Differenza rispetto alla versione con thread espliciti:
 * - non esistono PhysicsWorker permanenti;
 * - ad ogni frame le fasi parallelizzabili sono modellate come task;
 * - i task vengono sottomessi a un ExecutorService fixed-size;
 * - il pool gestisce il riuso dei thread e la schedulazione dei task.
 */
public class TaskBasedPhysicsEngine implements Runnable, PhysicsScheduler {

    private static final long FRAME_SLEEP_MS = 16;

    private final GameState gameState;
    private final ExecutorService physicsPool;
    private final int nWorkers;

    private volatile boolean running;

    public TaskBasedPhysicsEngine(GameState gameState) {
        this(gameState, Runtime.getRuntime().availableProcessors() + 1);
    }

    public TaskBasedPhysicsEngine(GameState gameState, int nWorkers) {
        if (nWorkers <= 0) {
            throw new IllegalArgumentException("nWorkers must be positive");
        }

        this.gameState = gameState;
        this.nWorkers = nWorkers;
        this.physicsPool = Executors.newFixedThreadPool(nWorkers, task -> {
            Thread thread = new Thread(task);
            thread.setName("physics-pool-worker-" + thread.getId());
            thread.setDaemon(true);
            return thread;
        });
        this.running = true;

        System.out.println("[TaskBasedPhysicsEngine] Avviato con " + nWorkers + " worker nel pool.");
    }

    @Override
    public void run() {
        long previousTime = System.nanoTime();

        while (running && !Thread.currentThread().isInterrupted()) {
            long currentTime = System.nanoTime();
            double dt = (currentTime - previousTime) / 1_000_000_000.0;
            previousTime = currentTime;

            try {
                gameState.taskBasedStep(dt * 60, this);
                Thread.sleep(FRAME_SLEEP_MS);
            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }

        shutdown();
    }

    /**
     * Esegue una fase parallela dividendo la lista di palline in slice.
     * Ogni slice diventa un task Callable<Void> sottomesso al pool.
     */
    @Override
    public void runParallelPhase(List<Ball> balls, double dt, double friction, PhysicsTask task)
            throws InterruptedException {

        int total = balls.size();

        if (total == 0) {
            return;
        }

        int slice = (total + nWorkers - 1) / nWorkers;
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int i = 0; i < nWorkers; i++) {
            int from = i * slice;
            int to = Math.min(from + slice, total);

            if (from >= to) {
                break;
            }

            tasks.add(() -> {
                executeSlice(balls, from, to, dt, friction, task);
                return null;
            });
        }

        List<Future<Void>> futures = physicsPool.invokeAll(tasks);

        for (Future<Void> future : futures) {
            try {
                future.get();
            } catch (ExecutionException e) {
                throw new IllegalStateException("Error while executing a physics task", e.getCause());
            }
        }
    }

    private void executeSlice(List<Ball> balls, int from, int to, double dt, double friction, PhysicsTask task) {
        for (int i = from; i < to; i++) {
            Ball ball = balls.get(i);

            if (!ball.isActive()) {
                continue;
            }

            switch (task) {
                case UPDATE_POSITION -> ball.updatePosition(dt);
                case APPLY_FRICTION -> ball.applyFriction(friction);
            }
        }
    }

    public void shutdown() {
        running = false;
        physicsPool.shutdownNow();

        try {
            if (!physicsPool.awaitTermination(1, TimeUnit.SECONDS)) {
                System.err.println("[TaskBasedPhysicsEngine] Physics pool did not terminate cleanly.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
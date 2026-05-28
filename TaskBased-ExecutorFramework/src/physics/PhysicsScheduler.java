package physics;

import model.Ball;

import java.util.List;

/**
 * Astrazione del componente che esegue una fase fisica parallelizzabile.
 *
 * In questo modo GameState non dipende dal meccanismo concreto usato per
 * parallelizzare: nella versione 1 può essere un master-worker con thread
 * espliciti, mentre nella versione 2 può essere un ExecutorService.
 */
public interface PhysicsScheduler {

    void runParallelPhase(List<Ball> balls, double dt, double friction, PhysicsTask task)
            throws InterruptedException;
}

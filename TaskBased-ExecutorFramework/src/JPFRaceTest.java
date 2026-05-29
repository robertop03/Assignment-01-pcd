import model.*;
import physics.*;
import java.util.List;

public class JPFRaceTest {

    public static void main(String[] args) throws Exception {
        GameState gs = new GameState(400, 300, 0);

        Thread viewThread = new Thread(new Runnable() {
            public void run() {
                GameSnapshot snap = gs.snapshot();
                assert snap != null;
            }
        }, "view-thread");

        Thread physicsThread = new Thread(new Runnable() {
            public void run() {
                PhysicsScheduler sequential = new PhysicsScheduler() {
                    public void runParallelPhase(List<Ball> balls, double dt, double friction, PhysicsTask task)
                            throws InterruptedException {
                        for (Ball b : balls) {
                            if (!b.isActive()) continue;
                            if (task == PhysicsTask.UPDATE_POSITION) {
                                b.updatePosition(dt);
                            } else if (task == PhysicsTask.APPLY_FRICTION) {
                                b.applyFriction(friction);
                            }
                        }
                    }
                };
                try {
                    gs.taskBasedStep(1.0, sequential);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "physics-thread");

        viewThread.start();
        physicsThread.start();
        viewThread.join();
        physicsThread.join();
    }
}
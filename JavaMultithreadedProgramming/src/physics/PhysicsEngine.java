package physics;

import model.GameState;

public class PhysicsEngine extends Thread {

    private final GameState gameState;
    private volatile boolean running;

    public PhysicsEngine(GameState gameState) {
        super("physics-engine");
        this.gameState = gameState;
        this.running = true;
    }

    @Override
    public void run() {
        long previousTime = System.nanoTime();

        while (running) {
            long currentTime = System.nanoTime();
            double dt = (currentTime - previousTime) / 1_000_000_000.0;
            previousTime = currentTime;

            gameState.step(dt * 60);

            try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}
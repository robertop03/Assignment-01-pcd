package controller;

import model.GameState;

import java.util.Random;

public class BotController extends Thread {

    private final GameState gameState;
    private final Random random;
    private volatile boolean running;

    public BotController(GameState gameState) {
        super("bot-controller");
        this.gameState = gameState;
        this.random = new Random();
        this.running = true;
    }

    @Override
    public void run() {
        while (running) {
            try {
                boolean canPlay = gameState.awaitBotTurnReady();

                if (!canPlay) {
                    running = false;
                    break;
                }

                double dx = -1.0 + random.nextDouble() * 2.0;
                double dy = -1.0 + random.nextDouble() * 2.0;

                double length = Math.sqrt(dx * dx + dy * dy);

                if (length > 0) {
                    dx = dx / length;
                    dy = dy / length;

                    double power = 8.0 + random.nextDouble() * 8.0;

                    gameState.impulseBot(dx * power, dy * power);
                }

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
import controller.BotController;
import model.GameState;
import physics.TaskBasedPhysicsEngine;
import view.PooolFrame;

import javax.swing.SwingUtilities;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    public static void main(String[] args) {
        int smallBallsNumber = 500;

        if (args.length > 0) {
            try {
                smallBallsNumber = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                System.err.println("Invalid balls number. Using default: " + smallBallsNumber);
            }
        }

        GameState gameState = new GameState(1200, 800, smallBallsNumber);

        TaskBasedPhysicsEngine physicsEngine = new TaskBasedPhysicsEngine(gameState);
        BotController botController = new BotController(gameState);

        ExecutorService appExecutor = Executors.newFixedThreadPool(2, task -> {
            Thread thread = new Thread(task);
            thread.setName("app-task-" + thread.getId());
            return thread;
        });

        appExecutor.execute(physicsEngine);
        appExecutor.execute(botController);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            physicsEngine.shutdown();
            botController.shutdown();
            appExecutor.shutdownNow();
        }, "shutdown-hook"));

        SwingUtilities.invokeLater(() -> {
            PooolFrame frame = new PooolFrame(gameState);
            frame.setVisible(true);
        });
    }
}
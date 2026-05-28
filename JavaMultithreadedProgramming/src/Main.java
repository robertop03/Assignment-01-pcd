import controller.BotController;
import model.GameState;
import physics.PhysicsEngine;
import view.PooolFrame;

import javax.swing.*;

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

        PhysicsEngine physicsEngine = new PhysicsEngine(gameState);
        BotController botController = new BotController(gameState);

        physicsEngine.start();
        botController.start();

        SwingUtilities.invokeLater(() -> {
            PooolFrame frame = new PooolFrame(gameState);
            frame.setVisible(true);
        });
    }
}
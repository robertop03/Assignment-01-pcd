import controller.BotController;
import model.GameState;
import physics.PhysicsEngine;
import view.PooolFrame;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {
        GameState gameState = new GameState(1200, 800, 1000);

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
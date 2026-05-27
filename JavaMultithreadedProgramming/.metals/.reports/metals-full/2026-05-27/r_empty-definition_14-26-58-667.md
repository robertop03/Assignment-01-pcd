error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/Main.java:_empty_/PhysicsEngine#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/Main.java
empty definition using pc, found symbol in pc: _empty_/PhysicsEngine#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 293
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/Main.java
text:
```scala
import controller.BotController;
import model.GameState;
import physics.PhysicsEngine;
import view.PooolFrame;

import javax.swing.*;

public class Main {

    public static void main(String[] args) {
        GameState gameState = new GameState(1200, 800, 1500);

        PhysicsEn@@gine physicsEngine = new PhysicsEngine(gameState);
        BotController botController = new BotController(gameState);

        physicsEngine.start();
        botController.start();

        SwingUtilities.invokeLater(() -> {
            PooolFrame frame = new PooolFrame(gameState);
            frame.setVisible(true);
        });
    }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: _empty_/PhysicsEngine#
error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/Main.java:_empty_/BotController#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/Main.java
empty definition using pc, found symbol in pc: _empty_/BotController#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 363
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

        PhysicsEngine physicsEngine = new PhysicsEngine(gameState);
        BotControl@@ler botController = new BotController(gameState);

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

empty definition using pc, found symbol in pc: _empty_/BotController#
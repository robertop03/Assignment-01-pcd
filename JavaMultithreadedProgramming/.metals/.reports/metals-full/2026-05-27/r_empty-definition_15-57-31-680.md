error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java:
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java
empty definition using pc, found symbol in pc: 
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 570
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java
text:
```scala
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
            if(gameState.isBotTurnReady()){
                double@@ dx = -2.0 + random.nextDouble() * 4.0;
                double dy = -2.0 + random.nextDouble() * 4.0;

                gameState.impulseBot(dx, dy);
            }
           

            try {
                Thread.sleep(200);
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
```


#### Short summary: 

empty definition using pc, found symbol in pc: 
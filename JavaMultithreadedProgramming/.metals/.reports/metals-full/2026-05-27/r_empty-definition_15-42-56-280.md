error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java:_empty_/GameState#isBotTurnReady#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java
empty definition using pc, found symbol in pc: _empty_/GameState#isBotTurnReady#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 528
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
            if(gameState.@@isBotTurnReady()){
                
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

empty definition using pc, found symbol in pc: _empty_/GameState#isBotTurnReady#
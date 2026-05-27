error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java:java/lang/Math#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/BotController.java
empty definition using pc, found symbol in pc: java/lang/Math#
found definition using semanticdb; symbol controller/BotController#gameState.
empty definition using fallback
non-local guesses:

offset: 675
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
            if (gameState.isBotTurnReady()) {
    double dx = -1.0 + random.nextDouble() * 2.0;
    double dy = -1.0 + random.nextDouble() * 2.0;

    double length = M@@ath.sqrt(dx * dx + dy * dy);

    if (length > 0) {
        dx = dx / length;
        dy = dy / length;

        double power = 8.0 + random.nextDouble() * 8.0;

        gameState.impulseBot(dx * power, dy * power);
    }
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

empty definition using pc, found symbol in pc: java/lang/Math#
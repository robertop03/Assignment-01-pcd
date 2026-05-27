error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/HumanController.java:
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/HumanController.java
empty definition using pc, found symbol in pc: 
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 2019
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/controller/HumanController.java
text:
```scala
package controller;

import model.GameState;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class HumanController extends KeyAdapter {

    private final GameState gameState;

    private boolean up;
    private boolean down;
    private boolean left;
    private boolean right;

    private boolean charging;
    private long chargeStartTime;

    private static final double MIN_POWER = 4.0;
    private static final double MAX_POWER = 18.0;
    private static final long MAX_CHARGE_TIME_MS = 1500;

    public HumanController(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> up = true;
            case KeyEvent.VK_DOWN -> down = true;
            case KeyEvent.VK_LEFT -> left = true;
            case KeyEvent.VK_RIGHT -> right = true;

            case KeyEvent.VK_SPACE -> {
                if (!charging && gameState.isHumanTurnReady()) {
                    charging = true;
                    chargeStartTime = System.currentTimeMillis();
                }
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> up = false;
            case KeyEvent.VK_DOWN -> down = false;
            case KeyEvent.VK_LEFT -> left = false;
            case KeyEvent.VK_RIGHT -> right = false;

            case KeyEvent.VK_SPACE -> {
                if (charging) {
                    charging = false;
                    shoot();
                }
            }
        }
    }

    private void shoot() {
        int dx = 0;
        int dy = 0;

        if (left) {
            dx -= 1;
        }

        if (right) {
            dx += 1;
        }

        if (up) {
            dy -= 1;
        }

        if (down) {
            dy += 1;
        }

        if (dx@@ == 0 && dy == 0) {
            return;
        }

        double length = Math.sqrt(dx * dx + dy * dy);

        double dirX = dx / length;
        double dirY = dy / length;

        long elapsed = System.currentTimeMillis() - chargeStartTime;
        double chargeRatio = Math.min(1.0, elapsed / (double) MAX_CHARGE_TIME_MS);

        double power = MIN_POWER + chargeRatio * (MAX_POWER - MIN_POWER);

        gameState.impulseHuman(dirX * power, dirY * power);
    }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: 
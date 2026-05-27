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

    private int lastDx = 0;
    private int lastDy = -1; // direzione iniziale: verso l'alto

    public HumanController(GameState gameState) {
        this.gameState = gameState;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> {
                up = true;
                lastDx = 0;
                lastDy = -1;
            }
            case KeyEvent.VK_DOWN -> {
                down = true;
                lastDx = 0;
                lastDy = 1;
            }
            case KeyEvent.VK_LEFT -> {
                left = true;
                lastDx = -1;
                lastDy = 0;
            }
            case KeyEvent.VK_RIGHT -> {
                right = true;
                lastDx = 1;
                lastDy = 0;
            }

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

        /*
        * Se al momento del rilascio di SPACE non sto premendo
        * nessuna freccia, uso l'ultima direzione scelta.
        */
        if (dx == 0 && dy == 0) {
            dx = lastDx;
            dy = lastDy;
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
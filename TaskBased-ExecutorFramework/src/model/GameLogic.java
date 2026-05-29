package model;

import java.util.List;

/**
 * Logica di gioco pura: buchi, punteggio, turni, fine partita.
 * Non ha stato proprio: legge e modifica GameState tramite i
 * metodi che gli vengono passati esplicitamente.
 */
public class GameLogic {

    private static final double HOLE_RADIUS = 110;

    private final int width;

    public GameLogic(int width) {
        this.width = width;
    }

    /**
     * Controlla se qualche pallina è finita in una buca.
     * Restituisce il risultato tramite un oggetto HoleCheckResult.
     */
    public HoleCheckResult checkHoles(List<Ball> balls) {
        Vec2 leftHole  = new Vec2(0, 0);
        Vec2 rightHole = new Vec2(width, 0);

        int humanScoreDelta = 0;
        int botScoreDelta   = 0;
        boolean gameOver    = false;
        String winner       = null;

        for (Ball b : balls) {
            if (!b.isActive()) continue;

            boolean inLeft  = distance(b.position(), leftHole)  < HOLE_RADIUS;
            boolean inRight = distance(b.position(), rightHole) < HOLE_RADIUS;

            if (inLeft || inRight) {
                if (b.type() == BallType.HUMAN) {
                    b.deactivate();
                    gameOver = true;
                    winner   = "Bot";
                } else if (b.type() == BallType.BOT) {
                    b.deactivate();
                    gameOver = true;
                    winner   = "Human";
                } else {
                    b.deactivate();
                    Player scorer = b.lastTouchedBy();
                    if      (scorer == Player.HUMAN) humanScoreDelta++;
                    else if (scorer == Player.BOT)   botScoreDelta++;
                }
            }
        }

        return new HoleCheckResult(gameOver, winner, humanScoreDelta, botScoreDelta);
    }

    /**
     * Rimuove le palline piccole inattive e controlla se la partita è finita.
     * Restituisce null se la partita continua, il nome del vincitore altrimenti.
     */
    public String checkEndCondition(List<Ball> balls, int humanScore, int botScore) {
        balls.removeIf(b -> b.type() == BallType.SMALL && !b.isActive());

        boolean anySmallActive = false;
        for (Ball b : balls) {
            if (b.type() == BallType.SMALL && b.isActive()) {
                anySmallActive = true;
                break;
            }
        }

        if (!anySmallActive) {
            if      (humanScore > botScore) return "Human";
            else if (botScore > humanScore) return "Bot";
            else                            return "Draw";
        }

        return null; // partita ancora in corso
    }

    public boolean allBallsStopped(List<Ball> balls) {
        for (Ball b : balls) {
            if (b.isActive() && b.velocity().module() > 0.05) return false;
        }
        return true;
    }

    private double distance(Vec2 a, Vec2 b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Risultato del controllo buche: immutabile, passato a GameState
     * che aggiorna il proprio stato in base ai valori restituiti.
     */
    public record HoleCheckResult(
            boolean gameOver,
            String winner,
            int humanScoreDelta,
            int botScoreDelta
    ) {}
}
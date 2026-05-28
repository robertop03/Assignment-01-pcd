package model;

import physics.PhysicsEngine;
import physics.PhysicsWorker;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Stato del gioco.
 *
 * Rispetto alla versione originale, il metodo step() sequenziale è stato
 * sostituito da parallelStep(), che delega al PhysicsEngine Master la
 * distribuzione del lavoro sui worker thread.
 *
 * Protocollo di ogni frame:
 *
 *   [PARALLELO]   updatePosition su tutti i thread worker
 *   [SEQUENZIALE] handleBorderCollision (veloce, eseguito dal Master)
 *   [SEQUENZIALE] resolveBallCollisions (dipendenze tra celle adiacenti)
 *   [PARALLELO]   applyFriction su tutti i thread worker
 *   [SEQUENZIALE] checkHoles, removeInactive, changeTurn (logica di gioco)
 *
 * NOTA sul lock: il ReentrantLock protegge solo impulseHuman/impulseBot,
 * snapshot() e awaitBotTurnReady(). Il parallelStep() viene chiamato
 * esclusivamente dal Master thread, quindi le sue sezioni interne non
 * hanno bisogno del lock (l'accesso è già serializzato da chi chiama).
 */
public class GameState {

    private static final double COLLISION_CELL_SIZE = 40.0;

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition botTurnReady = lock.newCondition();

    private final int width;
    private final int height;

    private final List<Ball> balls;
    private final Ball humanBall;
    private final Ball botBall;

    private int humanScore;
    private int botScore;

    private boolean gameOver;
    private String winner;

    private final double friction = 0.975;

    private Player currentTurn;
    private boolean shotInProgress;

    public GameState(int width, int height, int smallBallsNumber) {
        this.width = width;
        this.height = height;
        this.balls = new ArrayList<>();

        Random random = new Random();
        int id = 0;

        this.humanBall = new Ball(id++, BallType.HUMAN, 18, new Vec2(width * 0.33, height * 0.82));
        this.botBall   = new Ball(id++, BallType.BOT,   18, new Vec2(width * 0.70, height * 0.82));

        balls.add(humanBall);
        balls.add(botBall);

        for (int i = 0; i < smallBallsNumber; i++) {
            double radius = 5;
            Vec2 position = generateNonOverlappingPosition(random, radius);
            balls.add(new Ball(id++, BallType.SMALL, radius, position));
        }

        this.humanScore    = 0;
        this.botScore      = 0;
        this.gameOver      = false;
        this.winner        = "";
        this.currentTurn   = Player.HUMAN;
        this.shotInProgress = false;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Metodi pubblici di controllo (usati da HumanController e BotController)
    // ─────────────────────────────────────────────────────────────────────────

    public void impulseHuman(double dx, double dy) {
        lock.lock();
        try {
            if (gameOver || currentTurn != Player.HUMAN || shotInProgress || !humanBall.isActive()) return;
            humanBall.addVelocity(new Vec2(dx, dy));
            shotInProgress = true;
        } finally {
            lock.unlock();
        }
    }

    public void impulseBot(double dx, double dy) {
        lock.lock();
        try {
            if (gameOver || currentTurn != Player.BOT || shotInProgress || !botBall.isActive()) return;
            botBall.addVelocity(new Vec2(dx, dy));
            shotInProgress = true;
        } finally {
            lock.unlock();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Game loop parallelo — chiamato esclusivamente dal PhysicsEngine (Master)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Esegue un frame fisico completo usando i worker thread del Master.
     *
     * Viene chiamato solo dal thread PhysicsEngine: non serve il lock
     * sulla sezione di fisica pura. Il lock viene acquisito solo alla fine,
     * per la logica di gioco (checkHoles, changeTurn, ecc.).
     *
     * @param dt     delta time scalato (~1.0 per 60 FPS)
     * @param master il PhysicsEngine che coordina i worker
     */
    public void parallelStep(double dt, PhysicsEngine master) throws InterruptedException {
        // Leggi gameOver senza lock: volatile read sarebbe ideale, ma poiché
        // questa lettura avviene sempre sullo stesso thread (Master), è safe.
        if (gameOver) return;

        // FASE 1 — Aggiornamento posizioni in parallelo (N worker)
        master.runParallelPhase(balls, dt, friction, PhysicsWorker.Task.UPDATE_POSITION);

        // FASE 2 — Rimbalzo sui bordi: sequenziale, veloce O(n)
        //          Eseguito dal Master mentre i worker sono fermi
        for (Ball b : balls) {
            if (b.isActive()) {
                handleBorderCollision(b);
            }
        }

        // FASE 3 — Risoluzione collisioni tra palline: sequenziale
        //          Le dipendenze tra celle adiacenti rendono questa fase
        //          difficile da parallelizzare correttamente in V1.
        resolveBallCollisions();

        // FASE 4 — Attrito in parallelo (N worker)
        master.runParallelPhase(balls, dt, friction, PhysicsWorker.Task.APPLY_FRICTION);

        // FASE 5 — Logica di gioco: sequenziale, protetta dal lock
        //          (BotController potrebbe chiamare impulseBot() in questo momento)
        lock.lock();
        try {
            checkHoles();
            removeInactiveSmallBallsIfNeeded();

            if (gameOver) {
                botTurnReady.signalAll();
            }

            if (shotInProgress && allBallsStopped() && !gameOver) {
                changeTurn();
            }
        } finally {
            lock.unlock();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Fisica interna (eseguita dal Master thread)
    // ─────────────────────────────────────────────────────────────────────────

    private void handleBorderCollision(Ball b) {
        Vec2 p = b.position();
        Vec2 v = b.velocity();
        double r = b.radius();

        if (p.x - r < 0)      { p.x = r;           v.x = -v.x; }
        if (p.x + r > width)  { p.x = width - r;   v.x = -v.x; }
        if (p.y - r < 0)      { p.y = r;            v.y = -v.y; }
        if (p.y + r > height) { p.y = height - r;  v.y = -v.y; }
    }

    private void resolveBallCollisions() {
        Map<Long, List<Ball>> grid = new HashMap<>();

        for (Ball b : balls) {
            if (b.isActive()) {
                int cellX = cellIndex(b.position().x);
                int cellY = cellIndex(b.position().y);
                long key  = cellKey(cellX, cellY);
                grid.computeIfAbsent(key, ignored -> new ArrayList<>()).add(b);
            }
        }

        for (Map.Entry<Long, List<Ball>> entry : grid.entrySet()) {
            long key   = entry.getKey();
            int cellX  = keyToCellX(key);
            int cellY  = keyToCellY(key);
            List<Ball> currentCell = entry.getValue();

            resolveCollisionsInsideCell(currentCell);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    boolean isCurrentCell      = (dx == 0 && dy == 0);
                    boolean isAlreadyProcessed = (dx < 0 || (dx == 0 && dy < 0));

                    if (!isCurrentCell && !isAlreadyProcessed) {
                        List<Ball> nearCell = grid.get(cellKey(cellX + dx, cellY + dy));
                        if (nearCell != null) {
                            resolveCollisionsBetweenCells(currentCell, nearCell);
                        }
                    }
                }
            }
        }
    }

    private void resolveCollision(Ball a, Ball b) {
        Vec2 pa = a.position();
        Vec2 pb = b.position();
        Vec2 va = a.velocity();
        Vec2 vb = b.velocity();

        double dx = pb.x - pa.x;
        double dy = pb.y - pa.y;

        double distance    = Math.sqrt(dx * dx + dy * dy);
        double minDistance = a.radius() + b.radius();

        if (distance == 0 || distance >= minDistance) return;

        updateLastTouchedBy(a, b);

        double nx = dx / distance;
        double ny = dy / distance;

        double overlap     = minDistance - distance;
        double invMassA    = 1.0 / a.mass();
        double invMassB    = 1.0 / b.mass();
        double invMassSum  = invMassA + invMassB;

        pa.x -= nx * overlap * (invMassA / invMassSum);
        pa.y -= ny * overlap * (invMassA / invMassSum);
        pb.x += nx * overlap * (invMassB / invMassSum);
        pb.y += ny * overlap * (invMassB / invMassSum);

        double relVx = vb.x - va.x;
        double relVy = vb.y - va.y;
        double velAlongNormal = relVx * nx + relVy * ny;

        if (velAlongNormal > 0) return;

        double restitution = 1.0;
        double impulse  = -(1.0 + restitution) * velAlongNormal / invMassSum;
        double impulseX = impulse * nx;
        double impulseY = impulse * ny;

        va.x -= invMassA * impulseX;
        va.y -= invMassA * impulseY;
        vb.x += invMassB * impulseX;
        vb.y += invMassB * impulseY;
    }

    private void resolveCollisionsInsideCell(List<Ball> cell) {
        for (int i = 0; i < cell.size(); i++) {
            for (int j = i + 1; j < cell.size(); j++) {
                resolveCollision(cell.get(i), cell.get(j));
            }
        }
    }

    private void resolveCollisionsBetweenCells(List<Ball> first, List<Ball> second) {
        for (Ball a : first) {
            for (Ball b : second) {
                resolveCollision(a, b);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Logica di gioco (eseguita con lock acquisito)
    // ─────────────────────────────────────────────────────────────────────────

    private void checkHoles() {
        double holeRadius = 110;
        Vec2 leftHole  = new Vec2(0, 0);
        Vec2 rightHole = new Vec2(width, 0);

        for (Ball b : balls) {
            if (!b.isActive()) continue;

            boolean inLeft  = distance(b.position(), leftHole)  < holeRadius;
            boolean inRight = distance(b.position(), rightHole) < holeRadius;

            if (inLeft || inRight) {
                if (b.type() == BallType.HUMAN) {
                    gameOver = true;
                    winner   = "Bot";
                } else if (b.type() == BallType.BOT) {
                    gameOver = true;
                    winner   = "Human";
                } else {
                    b.deactivate();
                    Player scorer = b.lastTouchedBy();
                    if      (scorer == Player.HUMAN) humanScore++;
                    else if (scorer == Player.BOT)   botScore++;
                }
            }
        }
    }

    private void removeInactiveSmallBallsIfNeeded() {
        balls.removeIf(b -> b.type() == BallType.SMALL && !b.isActive());

        boolean anySmallActive = false;
        for (Ball b : balls) {
            if (b.type() == BallType.SMALL && b.isActive()) {
                anySmallActive = true;
                break;
            }
        }

        if (!anySmallActive && !gameOver) {
            gameOver = true;
            if      (humanScore > botScore) winner = "Human";
            else if (botScore > humanScore) winner = "Bot";
            else                            winner = "Draw";
        }
    }

    private boolean allBallsStopped() {
        for (Ball b : balls) {
            if (b.isActive() && b.velocity().module() > 0.05) return false;
        }
        return true;
    }

    private void changeTurn() {
        shotInProgress = false;
        if (currentTurn == Player.HUMAN) {
            currentTurn = Player.BOT;
            botTurnReady.signalAll();
        } else {
            currentTurn = Player.HUMAN;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utility
    // ─────────────────────────────────────────────────────────────────────────

    private double distance(Vec2 a, Vec2 b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private int cellIndex(double coord)            { return (int) Math.floor(coord / COLLISION_CELL_SIZE); }
    private long cellKey(int cx, int cy)           { return (((long) cx) << 32) ^ (cy & 0xffffffffL); }
    private int keyToCellX(long key)               { return (int) (key >> 32); }
    private int keyToCellY(long key)               { return (int) key; }

    private void updateLastTouchedBy(Ball a, Ball b) {
        if (a.type() == BallType.HUMAN && b.type() == BallType.SMALL) b.setLastTouchedBy(Player.HUMAN);
        if (a.type() == BallType.BOT   && b.type() == BallType.SMALL) b.setLastTouchedBy(Player.BOT);
        if (b.type() == BallType.HUMAN && a.type() == BallType.SMALL) a.setLastTouchedBy(Player.HUMAN);
        if (b.type() == BallType.BOT   && a.type() == BallType.SMALL) a.setLastTouchedBy(Player.BOT);
    }

    private Vec2 generateNonOverlappingPosition(Random random, double radius) {
        for (int attempt = 0; attempt < 10_000; attempt++) {
            double x = width  * 0.28 + random.nextDouble() * width  * 0.44;
            double y = height * 0.30 + random.nextDouble() * height * 0.35;
            Vec2 candidate = new Vec2(x, y);
            boolean valid = true;
            for (Ball other : balls) {
                if (distance(candidate, other.position()) < radius + other.radius() + 2) {
                    valid = false;
                    break;
                }
            }
            if (valid) return candidate;
        }
        return new Vec2(
            width  * 0.28 + random.nextDouble() * width  * 0.44,
            height * 0.30 + random.nextDouble() * height * 0.35
        );
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Metodi usati da BotController e dalla View
    // ─────────────────────────────────────────────────────────────────────────

    public GameSnapshot snapshot() {
        lock.lock();
        try {
            List<Ball> copy = new ArrayList<>(balls.size());
            for (Ball b : balls) {
                if (b.isActive()) copy.add(b.copy());
            }
            return new GameSnapshot(copy, humanScore, botScore, gameOver, winner, currentTurn, shotInProgress);
        } finally {
            lock.unlock();
        }
    }

    public boolean awaitBotTurnReady() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (!gameOver && !(currentTurn == Player.BOT && !shotInProgress)) {
                botTurnReady.await();
            }
            return !gameOver;
        } finally {
            lock.unlock();
        }
    }

    public boolean isHumanTurnReady() {
        lock.lock();
        try {
            return !gameOver && currentTurn == Player.HUMAN && !shotInProgress;
        } finally {
            lock.unlock();
        }
    }
}

package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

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

        this.humanBall = new Ball(
                id++,
                BallType.HUMAN,
                18,
                new Vec2(width * 0.33, height * 0.82)
        );

        this.botBall = new Ball(
                id++,
                BallType.BOT,
                18,
                new Vec2(width * 0.70, height * 0.82)
        );

        balls.add(humanBall);
        balls.add(botBall);

        for (int i = 0; i < smallBallsNumber; i++) {
           double radius = 5;

           Vec2 position = generateNonOverlappingPosition(random, radius);
           Ball small = new Ball(
                    id++,
                    BallType.SMALL,
                    radius,
                    position
            );

            balls.add(small);
        }

        this.humanScore = 0;
        this.botScore = 0;
        this.gameOver = false;
        this.winner = "";
        this.currentTurn = Player.HUMAN;
        this.shotInProgress = false;
    }

    public void impulseHuman(double dx, double dy) {
        lock.lock();
        try{
             if (gameOver || currentTurn != Player.HUMAN || shotInProgress || !humanBall.isActive()) {
                return;
            }

            humanBall.addVelocity(new Vec2(dx, dy));
            shotInProgress = true;
        }finally{
            lock.unlock();
        }
       
    }

   public void impulseBot(double dx, double dy) {
        lock.lock();
        try{
             if (gameOver || currentTurn != Player.BOT || shotInProgress || !botBall.isActive()) {
                return;
            }

            botBall.addVelocity(new Vec2(dx, dy));
            shotInProgress = true;
        }finally{
            lock.unlock();
        }
       
    }

    public void step(double dt) {
        lock.lock();
        try{
             if (gameOver) {
                return;
            }

            for (Ball b : balls) {
                if (b.isActive()) {
                    b.updatePosition(dt);
                    handleBorderCollision(b);
                }
            }

            resolveBallCollisions();

            for (Ball b : balls) {
                if (b.isActive()) {
                    b.applyFriction(friction);
                }
            }

            checkHoles();
            removeInactiveSmallBallsIfNeeded();
            if (gameOver) {
                botTurnReady.signalAll();
            }

            if (shotInProgress && allBallsStopped() && !gameOver) {
                changeTurn();
            }
        }finally{
            lock.unlock();
        }
       
    }

    private void handleBorderCollision(Ball b) {
        Vec2 p = b.position();
        Vec2 v = b.velocity();
        double r = b.radius();

        if (p.x - r < 0) {
            p.x = r;
            v.x = -v.x;
        }

        if (p.x + r > width) {
            p.x = width - r;
            v.x = -v.x;
        }

        if (p.y - r < 0) {
            p.y = r;
            v.y = -v.y;
        }

        if (p.y + r > height) {
            p.y = height - r;
            v.y = -v.y;
        }
    }

    private void checkHoles() {
        double holeRadius = 110;

        Vec2 leftHole = new Vec2(0, 0);
        Vec2 rightHole = new Vec2(width, 0);

        for (Ball b : balls) {
            if (!b.isActive()) {
                continue;
            }

            boolean inLeftHole = distance(b.position(), leftHole) < holeRadius;
            boolean inRightHole = distance(b.position(), rightHole) < holeRadius;

            if (inLeftHole || inRightHole) {
                if (b.type() == BallType.HUMAN) {
                    gameOver = true;
                    winner = "Bot";
                } else if (b.type() == BallType.BOT) {
                    gameOver = true;
                    winner = "Human";
                } else {
                    Player scorer = b.lastTouchedBy();
                    b.deactivate();

                   if (scorer == Player.HUMAN) {
                        humanScore++;
                    } else if (scorer == Player.BOT) {
                        botScore++;
                    }
                    // Altrimenti scorer == NULL => non aumento il punteggio a nessuno dei 2 player.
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

            if (humanScore > botScore) {
                winner = "Human";
            } else if (botScore > humanScore) {
                winner = "Bot";
            } else {
                winner = "Draw";
            }
        }
    }

    private double distance(Vec2 a, Vec2 b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private void resolveBallCollisions() {
        Map<Long, List<Ball>> grid = new HashMap<>();

        for (Ball b : balls) {
            if (b.isActive()) {
                int cellX = cellIndex(b.position().x);
                int cellY = cellIndex(b.position().y);
                long key = cellKey(cellX, cellY);

                grid.computeIfAbsent(key, ignored -> new ArrayList<>()).add(b);
            }
        }

        for (Map.Entry<Long, List<Ball>> entry : grid.entrySet()) {
            long key = entry.getKey();
            int cellX = keyToCellX(key);
            int cellY = keyToCellY(key);
            List<Ball> currentCell = entry.getValue();

            resolveCollisionsInsideCell(currentCell);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    // Verifichiamo che la cella adiacente sia valida (non la corrente e non già processata)
                    boolean isCurrentCell = (dx == 0 && dy == 0);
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

        double distance = Math.sqrt(dx * dx + dy * dy);
        double minDistance = a.radius() + b.radius();

        if (distance == 0 || distance >= minDistance) {
            return;
        }

        updateLastTouchedBy(a, b);

        double nx = dx / distance;
        double ny = dy / distance;

        double overlap = minDistance - distance;

        double invMassA = 1.0 / a.mass();
        double invMassB = 1.0 / b.mass();
        double invMassSum = invMassA + invMassB;

        /*
        * Prima separiamo le palline.
        * Così evitiamo che rimangano sovrapposte.
        */
        pa.x -= nx * overlap * (invMassA / invMassSum);
        pa.y -= ny * overlap * (invMassA / invMassSum);

        pb.x += nx * overlap * (invMassB / invMassSum);
        pb.y += ny * overlap * (invMassB / invMassSum);

        /*
        * Poi aggiorniamo le velocità.
        */
        double relativeVelocityX = vb.x - va.x;
        double relativeVelocityY = vb.y - va.y;

        double velocityAlongNormal =
                relativeVelocityX * nx + relativeVelocityY * ny;

        /*
        * Se si stanno già allontanando, non serve altro impulso.
        */
        if (velocityAlongNormal > 0) {
            return;
        }

        double restitution = 1.0; // 1.0 = collisione elastica

        double impulse = -(1.0 + restitution) * velocityAlongNormal;
        impulse = impulse / invMassSum;

        double impulseX = impulse * nx;
        double impulseY = impulse * ny;

        va.x -= invMassA * impulseX;
        va.y -= invMassA * impulseY;

        vb.x += invMassB * impulseX;
        vb.y += invMassB * impulseY;
    }

    private void resolveCollisionsInsideCell(List<Ball> cell) {
        for (int i = 0; i < cell.size(); i++) {
            Ball a = cell.get(i);

            for (int j = i + 1; j < cell.size(); j++) {
                Ball b = cell.get(j);
                resolveCollision(a, b);
            }
        }
    }

    private void resolveCollisionsBetweenCells(List<Ball> firstCell, List<Ball> secondCell) {
        for (Ball a : firstCell) {
            for (Ball b : secondCell) {
                resolveCollision(a, b);
            }
        }
    }

    private int cellIndex(double coordinate) {
        return (int) Math.floor(coordinate / COLLISION_CELL_SIZE);
    }

    private long cellKey(int cellX, int cellY) {
        return (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
    }

    private int keyToCellX(long key) {
        return (int) (key >> 32);
    }

    private int keyToCellY(long key) {
        return (int) key;
    }

    private void updateLastTouchedBy(Ball a, Ball b) {
        if (a.type() == BallType.HUMAN && b.type() == BallType.SMALL) {
            b.setLastTouchedBy(Player.HUMAN);
        }

        if (a.type() == BallType.BOT && b.type() == BallType.SMALL) {
            b.setLastTouchedBy(Player.BOT);
        }

        if (b.type() == BallType.HUMAN && a.type() == BallType.SMALL) {
            a.setLastTouchedBy(Player.HUMAN);
        }

        if (b.type() == BallType.BOT && a.type() == BallType.SMALL) {
            a.setLastTouchedBy(Player.BOT);
        }
    }

    private Vec2 generateNonOverlappingPosition(Random random, double radius) {
        int maxAttempts = 10_000;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            double x = width * 0.28 + random.nextDouble() * width * 0.44;
            double y = height * 0.30 + random.nextDouble() * height * 0.35;

            Vec2 candidate = new Vec2(x, y);

            boolean valid = true;

            for (Ball other : balls) {
                double minDistance = radius + other.radius() + 2;

                if (distance(candidate, other.position()) < minDistance) {
                    valid = false;
                    break;
                }
            }

            if (valid) {
                return candidate;
            }
        }

        return new Vec2(
                width * 0.28 + random.nextDouble() * width * 0.44,
                height * 0.30 + random.nextDouble() * height * 0.35
        );
    }

    private boolean allBallsStopped() {
        for (Ball b : balls) {
            if (!b.isActive()) {
                continue;
            }

            if (b.velocity().module() > 0.05) {
                return false;
            }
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


    public GameSnapshot snapshot() {
        lock.lock();
        try {
            List<Ball> copy = new ArrayList<>(balls.size());

            for (Ball b : balls) {
                if (b.isActive()) {
                    copy.add(b.copy());
                }
            }

            return new GameSnapshot(
                    copy,
                    humanScore,
                    botScore,
                    gameOver,
                    winner,
                    currentTurn,
                    shotInProgress
            );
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
            return !gameOver
                    && currentTurn == Player.HUMAN
                    && !shotInProgress;
        } finally {
            lock.unlock();
        }
    }
}
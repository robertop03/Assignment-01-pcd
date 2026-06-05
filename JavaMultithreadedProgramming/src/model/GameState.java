package model;

import physics.CollisionResolver;
import physics.PhysicsEngine;
import physics.PhysicsWorker;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Stato del gioco. Orchestra le altre classi per ogni frame.
 *
 * Responsabilità:
 * - tenere lo stato (balls, score, turno, gameOver)
 * - esporre i metodi pubblici ai controller e alla view
 * - coordinare CollisionResolver e GameLogic dentro parallelStep()
 */
public class GameState {

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition botTurnReady = lock.newCondition();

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

    private final CollisionResolver collisionResolver;
    private final GameLogic gameLogic;

    private final ConcurrentLinkedQueue<Vec2> pendingHumanImpulses = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Vec2> pendingBotImpulses = new ConcurrentLinkedQueue<>();


    public GameState(int width, int height, int smallBallsNumber) {

        BallFactory factory = new BallFactory(width, height);
        this.balls = factory.createBalls(smallBallsNumber);

        this.humanBall = balls.get(0);
        this.botBall   = balls.get(1);

        this.humanScore     = 0;
        this.botScore       = 0;
        this.gameOver       = false;
        this.winner         = "";
        this.currentTurn    = Player.HUMAN;
        this.shotInProgress = false;

        this.collisionResolver = new CollisionResolver(width, height);
        this.gameLogic         = new GameLogic(width);
    }

    // Metodi pubblici per i controller

    public void impulseHuman(double dx, double dy) {
        lock.lock();
        try {
            if (gameOver || currentTurn != Player.HUMAN || shotInProgress || !humanBall.isActive()) return;
            pendingHumanImpulses.add(new Vec2(dx, dy));
            shotInProgress = true;
        } finally {
            lock.unlock();
        }
    }

    public void impulseBot(double dx, double dy) {
        lock.lock();
        try {
            if (gameOver || currentTurn != Player.BOT || shotInProgress || !botBall.isActive()) return;
            pendingBotImpulses.add(new Vec2(dx, dy));
            shotInProgress = true;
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

    // Game loop parallelo — chiamato esclusivamente dal PhysicsEngine (Master)

    public void parallelStep(double dt, PhysicsEngine master) throws InterruptedException {
        if (gameOver) return;

        // FASE 1 — posizioni in parallelo
        master.runParallelPhase(balls, dt, friction, PhysicsWorker.Task.UPDATE_POSITION);

        // FASE 2 — rimbalzo sui bordi (sequenziale, Master)
        collisionResolver.handleBorderCollisions(balls);

        // FASE 3 — collisioni tra palline (sequenziale, Master)
        collisionResolver.resolveBallCollisions(balls);

        // FASE 4 — attrito in parallelo
        master.runParallelPhase(balls, dt, friction, PhysicsWorker.Task.APPLY_FRICTION);

        // FASE 5 — logica di gioco (con lock, BotController può intervenire)
        lock.lock();
        try {
            // Applica impulsi pendenti: workers sono fermi, nessun data race
            Vec2 imp;
            while ((imp = pendingHumanImpulses.poll()) != null) humanBall.addVelocity(imp);
            while ((imp = pendingBotImpulses.poll()) != null)   botBall.addVelocity(imp);

            GameLogic.HoleCheckResult result = gameLogic.checkHoles(balls);
            humanScore += result.humanScoreDelta();
            botScore   += result.botScoreDelta();

            if (result.gameOver()) {
                gameOver = true;
                winner   = result.winner();
            }

            if (!gameOver) {
                String endWinner = gameLogic.checkEndCondition(balls, humanScore, botScore);
                if (endWinner != null) {
                    gameOver = true;
                    winner   = endWinner;
                }
            }

            if (gameOver) {
                botTurnReady.signalAll();
            }

            if (shotInProgress && gameLogic.allBallsStopped(balls) && !gameOver) {
                changeTurn();
            }
        } finally {
            lock.unlock();
        }
    }

    // Metodi per la view

    public GameSnapshot snapshot() {
        lock.lock();
        try {
            List<Ball> copy = new java.util.ArrayList<>(balls.size());
            for (Ball b : balls) {
                if (b.isActive()) copy.add(b.copy());
            }
            return new GameSnapshot(copy, humanScore, botScore, gameOver, winner, currentTurn, shotInProgress);
        } finally {
            lock.unlock();
        }
    }

    // Privati

    private void changeTurn() {
        shotInProgress = false;
        if (currentTurn == Player.HUMAN) {
            currentTurn = Player.BOT;
            botTurnReady.signalAll();
        } else {
            currentTurn = Player.HUMAN;
        }
    }
}
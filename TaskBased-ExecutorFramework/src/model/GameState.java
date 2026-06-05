package model;

import physics.CollisionResolver;
import physics.PhysicsScheduler;
import physics.PhysicsTask;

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

    // lista usata SOLO dal physics engine, mai toccata dalla view
    private final List<Ball> balls;
    private final Ball humanBall;
    private final Ball botBall;

    // lista usata SOLO dalla view, aggiornata a fine ogni step
    private List<Ball> renderedBalls;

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

        this.humanScore = 0;
        this.botScore   = 0;
        this.gameOver   = false;
        this.winner     = "";
        this.currentTurn    = Player.HUMAN;
        this.shotInProgress = false;

        // inizializza renderedBalls con una copia dello stato iniziale
        this.renderedBalls = copyActiveBalls(balls);

        this.collisionResolver = new CollisionResolver(width, height);
        this.gameLogic         = new GameLogic(width);
    }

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

    public void cancelWaiters() {
        lock.lock();
        try {
            gameOver = true;
            botTurnReady.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public void taskBasedStep(double dt, PhysicsScheduler scheduler) throws InterruptedException {
        // controlla gameOver con il lock, poi lo rilascia subito
        lock.lock();
        try {
            if (gameOver) return;
        } finally {
            lock.unlock();
        }

        // fase fisica: senza lock, balls è toccata SOLO da questo thread
        scheduler.runParallelPhase(balls, dt, friction, PhysicsTask.UPDATE_POSITION);
        collisionResolver.handleBorderCollisions(balls);
        collisionResolver.resolveBallCollisions(balls);
        scheduler.runParallelPhase(balls, dt, friction, PhysicsTask.APPLY_FRICTION);

        // aggiorna stato di gioco e renderedBalls dentro il lock
        lock.lock();
        try {
            Vec2 imp;

            while ((imp = pendingHumanImpulses.poll()) != null) {
                humanBall.addVelocity(imp);
            }

            while ((imp = pendingBotImpulses.poll()) != null) {
                botBall.addVelocity(imp);
            }
            updateGameLogicAfterPhysicsStep();
            renderedBalls = copyActiveBalls(balls); // aggiorna il buffer per la view
        } finally {
            lock.unlock();
        }
    }

    private void updateGameLogicAfterPhysicsStep() {
        // chiamato sempre dentro il lock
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
    }

    public GameSnapshot snapshot() {
        lock.lock();
        try {
            // legge renderedBalls, mai toccata dalla fisica
            return new GameSnapshot(renderedBalls, humanScore, botScore,
                                    gameOver, winner, currentTurn, shotInProgress);
        } finally {
            lock.unlock();
        }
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

    // helper: crea una nuova lista con copie delle ball attive
    private List<Ball> copyActiveBalls(List<Ball> source) {
        List<Ball> copy = new java.util.ArrayList<>(source.size());
        for (Ball b : source) {
            if (b.isActive()) {
                copy.add(b.copy());
            }
        }
        return copy;
    }

    
}
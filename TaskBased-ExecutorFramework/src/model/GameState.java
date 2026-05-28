package model;

import physics.CollisionResolver;
import physics.PhysicsScheduler;
import physics.PhysicsTask;

import java.util.List;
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

    public GameState(int width, int height, int smallBallsNumber) {
        BallFactory factory = new BallFactory(width, height);
        this.balls = factory.createBalls(smallBallsNumber);

        this.humanBall = balls.get(0);
        this.botBall = balls.get(1);

        this.humanScore = 0;
        this.botScore = 0;
        this.gameOver = false;
        this.winner = "";
        this.currentTurn = Player.HUMAN;
        this.shotInProgress = false;

        this.collisionResolver = new CollisionResolver(width, height);
        this.gameLogic = new GameLogic(width);
    }

    public void impulseHuman(double dx, double dy) {
        lock.lock();

        try {
            if (gameOver || currentTurn != Player.HUMAN || shotInProgress || !humanBall.isActive()) {
                return;
            }

            humanBall.addVelocity(new Vec2(dx, dy));
            shotInProgress = true;
        } finally {
            lock.unlock();
        }
    }

    public void impulseBot(double dx, double dy) {
        lock.lock();

        try {
            if (gameOver || currentTurn != Player.BOT || shotInProgress || !botBall.isActive()) {
                return;
            }

            botBall.addVelocity(new Vec2(dx, dy));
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


    /*
     * Metodo usato dalla versione 2.
     * Le fasi parallelizzabili sono eseguite tramite ExecutorService.
     */
    public void taskBasedStep(double dt, PhysicsScheduler scheduler) throws InterruptedException {
        if (gameOver) {
            return;
        }

        scheduler.runParallelPhase(balls, dt, friction, PhysicsTask.UPDATE_POSITION);

        collisionResolver.handleBorderCollisions(balls);

        collisionResolver.resolveBallCollisions(balls);

        scheduler.runParallelPhase(balls, dt, friction, PhysicsTask.APPLY_FRICTION);

        updateGameLogicAfterPhysicsStep();
    }

    private void updateGameLogicAfterPhysicsStep() {
        lock.lock();

        try {
            GameLogic.HoleCheckResult result = gameLogic.checkHoles(balls);

            humanScore += result.humanScoreDelta();
            botScore += result.botScoreDelta();

            if (result.gameOver()) {
                gameOver = true;
                winner = result.winner();
            }

            if (!gameOver) {
                String endWinner = gameLogic.checkEndCondition(balls, humanScore, botScore);

                if (endWinner != null) {
                    gameOver = true;
                    winner = endWinner;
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

    public GameSnapshot snapshot() {
        lock.lock();

        try {
            List<Ball> copy = new java.util.ArrayList<>(balls.size());

            for (Ball ball : balls) {
                if (ball.isActive()) {
                    copy.add(ball.copy());
                }
            }

            return new GameSnapshot(copy, humanScore, botScore, gameOver, winner, currentTurn, shotInProgress);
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
}
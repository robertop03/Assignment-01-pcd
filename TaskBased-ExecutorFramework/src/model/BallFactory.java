package model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Responsabile della creazione della lista iniziale di palline.
 * Usa SpatialGrid per il posizionamento efficiente senza sovrapposizioni.
 */
public class BallFactory {

    private static final double CELL_SIZE = 15.0;
    private static final int MAX_ATTEMPTS = 1000;

    private final int width;
    private final int height;
    private final SpatialGrid grid;

    public BallFactory(int width, int height) {
        this.width = width;
        this.height = height;
        this.grid = new SpatialGrid(CELL_SIZE);
    }

    public List<Ball> createBalls(int smallBallsNumber) {
        List<Ball> balls = new ArrayList<>();
        Map<Long, List<Ball>> placementGrid = new HashMap<>();
        Random random = new Random();
        int id = 0;

        Ball humanBall = new Ball(id++, BallType.HUMAN, 18, new Vec2(width * 0.33, height * 0.82));
        Ball botBall   = new Ball(id++, BallType.BOT,   18, new Vec2(width * 0.70, height * 0.82));

        balls.add(humanBall);
        balls.add(botBall);
        addToPlacementGrid(placementGrid, humanBall);
        addToPlacementGrid(placementGrid, botBall);

        for (int i = 0; i < smallBallsNumber; i++) {
            double radius = 5;
            Vec2 position = generateNonOverlappingPosition(random, radius, placementGrid);
            Ball small = new Ball(id++, BallType.SMALL, radius, position);
            balls.add(small);
            addToPlacementGrid(placementGrid, small);
        }

        return balls;
    }

    private Vec2 generateNonOverlappingPosition(Random random, double radius,
                                                 Map<Long, List<Ball>> placementGrid) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            double x = width  * 0.28 + random.nextDouble() * width  * 0.44;
            double y = height * 0.30 + random.nextDouble() * height * 0.35;
            Vec2 candidate = new Vec2(x, y);

            if (isPositionValid(candidate, radius, placementGrid)) {
                return candidate;
            }
        }

        // Fallback: può sovrapporsi, ma evita loop infinito
        return new Vec2(
            width  * 0.28 + random.nextDouble() * width  * 0.44,
            height * 0.30 + random.nextDouble() * height * 0.35
        );
    }

    private boolean isPositionValid(Vec2 candidate, double radius,
                                     Map<Long, List<Ball>> placementGrid) {
        int cellX = grid.cellIndex(candidate.x);
        int cellY = grid.cellIndex(candidate.y);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                List<Ball> nearby = placementGrid.get(grid.cellKey(cellX + dx, cellY + dy));
                if (nearby == null) continue;

                for (Ball other : nearby) {
                    double minDist = radius + other.radius() + 2;
                    if (grid.distance(candidate, other.position()) < minDist) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void addToPlacementGrid(Map<Long, List<Ball>> placementGrid, Ball ball) {
        int cellX = grid.cellIndex(ball.position().x);
        int cellY = grid.cellIndex(ball.position().y);
        long key  = grid.cellKey(cellX, cellY);
        placementGrid.computeIfAbsent(key, ignored -> new ArrayList<>()).add(ball);
    }
}
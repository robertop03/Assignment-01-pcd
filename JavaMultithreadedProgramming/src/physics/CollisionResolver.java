package physics;

import model.Ball;
import model.BallType;
import model.Player;
import model.SpatialGrid;
import model.Vec2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Responsabile della risoluzione delle collisioni tra palline
 * e del rimbalzo sui bordi del campo.
 * Non ha stato proprio: riceve i dati necessari ad ogni chiamata.
 */
public class CollisionResolver {

    private static final double CELL_SIZE = 15.0;

    private final int width;
    private final int height;
    private final SpatialGrid grid;

    public CollisionResolver(int width, int height) {
        this.width = width;
        this.height = height;
        this.grid = new SpatialGrid(CELL_SIZE);
    }

    public void handleBorderCollisions(List<Ball> balls) {
        for (Ball b : balls) {
            if (b.isActive()) {
                handleBorderCollision(b);
            }
        }
    }

    public void resolveBallCollisions(List<Ball> balls) {
        Map<Long, List<Ball>> spatialGrid = new HashMap<>();

        for (Ball b : balls) {
            if (b.isActive()) {
                int cellX = grid.cellIndex(b.position().x);
                int cellY = grid.cellIndex(b.position().y);
                long key  = grid.cellKey(cellX, cellY);
                spatialGrid.computeIfAbsent(key, ignored -> new ArrayList<>()).add(b);
            }
        }

        for (Map.Entry<Long, List<Ball>> entry : spatialGrid.entrySet()) {
            long key  = entry.getKey();
            int cellX = grid.keyToCellX(key);
            int cellY = grid.keyToCellY(key);
            List<Ball> currentCell = entry.getValue();

            resolveCollisionsInsideCell(currentCell);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    boolean isCurrentCell      = (dx == 0 && dy == 0);
                    boolean isAlreadyProcessed = (dx < 0 || (dx == 0 && dy < 0));

                    if (!isCurrentCell && !isAlreadyProcessed) {
                        List<Ball> nearCell = spatialGrid.get(grid.cellKey(cellX + dx, cellY + dy));
                        if (nearCell != null) {
                            resolveCollisionsBetweenCells(currentCell, nearCell);
                        }
                    }
                }
            }
        }
    }

    private void handleBorderCollision(Ball b) {
        Vec2 p = b.position();
        Vec2 v = b.velocity();
        double r = b.radius();

        if (p.x - r < 0)      { p.x = r;          v.x = -v.x; }
        if (p.x + r > width)  { p.x = width - r;  v.x = -v.x; }
        if (p.y - r < 0)      { p.y = r;           v.y = -v.y; }
        if (p.y + r > height) { p.y = height - r; v.y = -v.y; }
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

        double overlap    = minDistance - distance;
        double invMassA   = 1.0 / a.mass();
        double invMassB   = 1.0 / b.mass();
        double invMassSum = invMassA + invMassB;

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

    private void updateLastTouchedBy(Ball a, Ball b) {
        if (a.type() == BallType.HUMAN && b.type() == BallType.SMALL) b.setLastTouchedBy(Player.HUMAN);
        if (a.type() == BallType.BOT   && b.type() == BallType.SMALL) b.setLastTouchedBy(Player.BOT);
        if (b.type() == BallType.HUMAN && a.type() == BallType.SMALL) a.setLastTouchedBy(Player.HUMAN);
        if (b.type() == BallType.BOT   && a.type() == BallType.SMALL) a.setLastTouchedBy(Player.BOT);
    }
}
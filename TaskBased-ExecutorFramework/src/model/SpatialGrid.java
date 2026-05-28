package model;

/**
 * Utility stateless per la griglia spaziale.
 * Usata sia da CollisionResolver che da BallFactory.
 */
public class SpatialGrid {

    private final double cellSize;

    public SpatialGrid(double cellSize) {
        this.cellSize = cellSize;
    }

    public int cellIndex(double coordinate) {
        return (int) Math.floor(coordinate / cellSize);
    }

    public long cellKey(int cellX, int cellY) {
        return (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
    }

    public int keyToCellX(long key) {
        return (int) (key >> 32);
    }

    public int keyToCellY(long key) {
        return (int) key;
    }

    public double distance(Vec2 a, Vec2 b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
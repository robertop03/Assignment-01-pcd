package model;

public class Vec2 {
    public double x;
    public double y;

    public Vec2(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public Vec2 copy() {
        return new Vec2(x, y);
    }

    public void add(Vec2 other) {
        this.x += other.x;
        this.y += other.y;
    }

    public void scale(double k) {
        this.x *= k;
        this.y *= k;
    }

    public double module() {
        return Math.sqrt(x * x + y * y);
    }
}
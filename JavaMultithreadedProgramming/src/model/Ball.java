package model;

public class Ball {
    private final int id;
    private final BallType type;
    private final double radius;

    private Player lastTouchedBy;

    private Vec2 position;
    private Vec2 velocity;
    private boolean active;

    public Ball(int id, BallType type, double radius, Vec2 position) {
        this.id = id;
        this.type = type;
        this.radius = radius;
        this.position = position;
        this.velocity = new Vec2(0, 0);
        this.active = true;
        this.lastTouchedBy = null;
    }

    public int id() {
        return id;
    }

    public BallType type() {
        return type;
    }

    public double radius() {
        return radius;
    }

    public double mass() {
        return radius * radius;
    }

    public Vec2 position() {
        return position;
    }

    public Vec2 velocity() {
        return velocity;
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        active = false;
    }

    public void addVelocity(Vec2 impulse) {
        velocity.add(impulse);
    }

    public void updatePosition(double dt) {
        position.x += velocity.x * dt;
        position.y += velocity.y * dt;
    }

    public void applyFriction(double friction) {
        velocity.scale(friction);

        if (velocity.module() < 0.08) {
            velocity.x = 0;
            velocity.y = 0;
        }
    }

    public Player lastTouchedBy() {
        return lastTouchedBy;
    }

    public void setLastTouchedBy(Player player) {
        this.lastTouchedBy = player;
    }

    public Ball copy() {
        Ball b = new Ball(id, type, radius, position.copy());
        b.velocity = velocity.copy();
        b.active = active;
        b.lastTouchedBy = lastTouchedBy;
        return b;
    }
}
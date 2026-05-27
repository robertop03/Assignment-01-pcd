error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/model/Ball.java:_empty_/BallType#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/model/Ball.java
empty definition using pc, found symbol in pc: _empty_/BallType#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 558
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/model/Ball.java
text:
```scala
package model;

public class Ball {
    private final int id;
    private final BallType type;
    private final double radius;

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
    }

    public int id() {
        return id;
    }

    public BallT@@ype type() {
        return type;
    }

    public double radius() {
        return radius;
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

        if (velocity.module() < 0.01) {
            velocity.x = 0;
            velocity.y = 0;
        }
    }

    public Ball copy() {
        Ball b = new Ball(id, type, radius, position.copy());
        b.velocity = velocity.copy();
        b.active = active;
        return b;
    }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: _empty_/BallType#
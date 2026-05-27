error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolPanel.java:java/awt/Color#BLACK.
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolPanel.java
empty definition using pc, found symbol in pc: java/awt/Color#BLACK.
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 1120
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolPanel.java
text:
```scala
package view;

import model.*;

import javax.swing.*;
import java.awt.*;

public class PooolPanel extends JPanel {

    private final GameState gameState;

    public PooolPanel(GameState gameState) {
        this.gameState = gameState;
        setBackground(Color.WHITE);
        setFocusable(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        GameSnapshot snapshot = gameState.snapshot();

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        drawBoard(g2);
        drawBalls(g2, snapshot);
        drawScore(g2, snapshot);

        if (snapshot.gameOver()) {
            drawGameOver(g2, snapshot);
        }
    }

    private void drawBoard(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        g2.setColor(Color.LIGHT_GRAY);
        g2.drawLine(w / 2, 0, w / 2, h);
        g2.drawLine(0, h / 2, w, h / 2);

        g2.setColor(Color.BLA@@CK);
        int holeRadius = 300;
        g2.fillOval(-holeRadius / 2, -holeRadius / 2, holeRadius, holeRadius);
        g2.fillOval(w - holeRadius / 2, -holeRadius / 2, holeRadius, holeRadius);
    }

    private void drawBalls(Graphics2D g2, GameSnapshot snapshot) {
        for (Ball b : snapshot.balls()) {
            Vec2 p = b.position();
            int r = (int) b.radius();

            if (b.type() == BallType.SMALL) {
                g2.setColor(Color.WHITE);
                g2.fillOval((int) p.x - r, (int) p.y - r, 2 * r, 2 * r);
                g2.setColor(Color.BLACK);
                g2.drawOval((int) p.x - r, (int) p.y - r, 2 * r, 2 * r);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillOval((int) p.x - r, (int) p.y - r, 2 * r, 2 * r);
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3));
                g2.drawOval((int) p.x - r, (int) p.y - r, 2 * r, 2 * r);

                g2.setFont(new Font("Arial", Font.BOLD, 14));
                String label = b.type() == BallType.HUMAN ? "H" : "B";
                g2.drawString(label, (int) p.x - 5, (int) p.y + 5);
            }
        }
    }

    private void drawScore(Graphics2D g2, GameSnapshot snapshot) {
        g2.setColor(Color.BLUE);
        g2.setFont(new Font("Arial", Font.BOLD, 80));

        g2.drawString(String.valueOf(snapshot.humanScore()), 80, getHeight() - 160);
        g2.drawString(String.valueOf(snapshot.botScore()), getWidth() - 140, getHeight() - 160);

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("Arial", Font.BOLD, 24));

        String turnText;

        if (snapshot.shotInProgress()) {
            turnText = "Shot in progress...";
        } else {
            turnText = "Turn: " + snapshot.currentTurn();
        }

        g2.drawString(turnText, getWidth() / 2 - 90, getHeight() - 40);
    }

    private void drawGameOver(Graphics2D g2, GameSnapshot snapshot) {
        g2.setColor(Color.RED);
        g2.setFont(new Font("Arial", Font.BOLD, 40));
        g2.drawString("Game Over - Winner: " + snapshot.winner(), 300, 120);
    }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: java/awt/Color#BLACK.
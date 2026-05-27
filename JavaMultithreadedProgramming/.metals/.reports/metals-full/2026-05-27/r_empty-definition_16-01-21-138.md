error id: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolFrame.java:java/awt/event/WindowEvent#
file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolFrame.java
empty definition using pc, found symbol in pc: java/awt/event/WindowEvent#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 712
uri: file:///C:/Users/rober/Desktop/magistrale/2_semestre/pcd/Assignment01/JavaMultithreadedProgramming/src/view/PooolFrame.java
text:
```scala
package view;

import controller.HumanController;
import model.GameState;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowAdapter;

public class PooolFrame extends JFrame {

    public PooolFrame(GameState gameState) {
        super("Poool Sketch");

        PooolPanel panel = new PooolPanel(gameState);
        panel.addKeyListener(new HumanController(gameState));

        setContentPane(panel);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.Windo@@wEvent e) {
                panel.requestFocusInWindow();
            }
        });

        Timer timer = new Timer(16, e -> panel.repaint());
        timer.start();
    }
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: java/awt/event/WindowEvent#
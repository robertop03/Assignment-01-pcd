package view;

import controller.HumanController;
import model.GameState;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class PooolFrame extends JFrame {

    public PooolFrame(GameState gameState) {
        super("Poool Sketch");

        PooolPanel panel = new PooolPanel(gameState);
        panel.addKeyListener(new HumanController(gameState));

        setContentPane(panel);
        panel.setPreferredSize(new java.awt.Dimension(1200, 800));
        pack();

        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                SwingUtilities.invokeLater(panel::requestFocusInWindow);
            }
        });

        Timer timer = new Timer(16, e -> panel.repaint());
        timer.start();
    }
}
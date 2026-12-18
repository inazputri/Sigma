package sigma;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import sigma.gui.LoginFrame;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            new LoginFrame().setVisible(true);
        });
    }
}

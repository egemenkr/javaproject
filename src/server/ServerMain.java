package server;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class ServerMain {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new ServerGUI().setVisible(true));
    }
}

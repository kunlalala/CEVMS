import service.ServiceFactory;
import ui.common.LoginFrame;

import javax.swing.SwingUtilities;

/**
 * Application entry point.
 */
public class Main {
    public static void main(String[] args) {
        ServiceFactory.getInstance();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true)); //Everything in swing interface must run inside EDT
    }
}

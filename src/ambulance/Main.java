package ambulance;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point: run this class to start the Emergency Ambulance Dispatch Simulator. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }
            new MainFrame(new DispatchService()).setVisible(true);
        });
    }
}

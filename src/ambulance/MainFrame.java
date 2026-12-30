package ambulance;

import javax.swing.JFrame;

/** Main window: a frame that holds the five screens (see MainPanel). */
public class MainFrame extends JFrame {
    private final MainPanel panel;

    public MainFrame(DispatchService svc) {
        super("RescueGrid - Emergency Ambulance Dispatch Simulator");
        panel = new MainPanel(svc);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(panel);
        setSize(1100, 760);
        setExtendedState(MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
    }

    public void show(String screen) { panel.show(screen); }
}

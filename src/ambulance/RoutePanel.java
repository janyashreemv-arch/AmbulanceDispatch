package ambulance;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Draws the route: ambulance start -> caller -> hospital, with the ambulance moving along it. */
public class RoutePanel extends JPanel {
    private static final Color P9 = new Color(0x2e1065), P8 = new Color(0x4c1d95), P7 = new Color(0x6d28d9),
            P5 = new Color(0x8b5cf6), P3 = new Color(0xc4b5fd), P1 = new Color(0xede9fe), MUT = new Color(0x6b6485);
    private static final String[] STAGES = {"Dispatched", "En Route", "At Scene", "To Hospital", "Completed"};
    private final Incident inc;

    public RoutePanel(Incident inc) {
        this.inc = inc;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(640, 215));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 215));
        setBorder(javax.swing.BorderFactory.createLineBorder(P3));
    }

    private double split() { return inc.s1 / (inc.s1 + inc.s2); }

    private double progress() {
        double f = inc.stageDur <= 0 ? 1 : Math.min(1, Math.max(0, (System.currentTimeMillis() - inc.stageStart) / (double) inc.stageDur));
        double q = split() * 100;
        switch (inc.status) {
            case "En Route": return f * q;
            case "At Scene": return q;
            case "To Hospital": return q + f * (100 - q);
            case "Completed": return 100;
            default: return 0;
        }
    }
    private void centered(Graphics2D g, String s, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2, y);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(P8);
        String head = "Incident #" + inc.id + "   " + inc.caller + ", " + inc.place
                + (inc.landmark == null || inc.landmark.isEmpty() ? "" : " (" + inc.landmark + ")");
        g.drawString(head, 14, 22);
        g.setColor(inc.severity.getColor());
        g.fillRoundRect(w - 90, 8, 76, 20, 12, 12);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        centered(g, inc.severity.toString(), w - 52, 23);
        g.setColor(MUT);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString(inc.vehicleId + " - " + inc.vehicleType + " - Total ETA "
                + DispatchService.minutes(inc.s1 + inc.s2) + " min", 14, 42);

        int x0 = 80, x1 = w - 80, y = 100;
        int mid = (int) (x0 + (x1 - x0) * split());
        int m1 = Math.max(1, Math.min(DispatchService.TRIP_MINUTES - 1, (int) Math.round(inc.s1 / 60.0)));
        int m2 = DispatchService.TRIP_MINUTES - m1;
        double p = progress() / 100.0;
        int ax = (int) (x0 + (x1 - x0) * p);
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(P1);
        g.drawLine(x0, y, x1, y);
        g.setColor(P5);
        g.drawLine(x0, y, ax, y);

        g.setColor(P9);
        g.fillOval(x0 - 9, y - 9, 18, 18);
        g.setColor(new Color(0xdb2777));
        g.fillOval(mid - 9, y - 9, 18, 18);
        g.setColor(new Color(0x0d9488));
        g.fillOval(x1 - 9, y - 9, 18, 18);

        g.setColor(Color.WHITE);
        g.fillRoundRect(ax - 20, y - 40, 40, 22, 8, 8);
        g.setColor(P7);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(ax - 20, y - 40, 40, 22, 8, 8);
        g.setColor(new Color(0xdc2626));
        g.fillRect(ax - 3, y - 36, 6, 14);
        g.fillRect(ax - 7, y - 32, 14, 6);

        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.setColor(P9);
        centered(g, "Ambulance", x0, y + 28);
        centered(g, inc.place, mid, y + 28);
        centered(g, inc.hospital, x1, y + 28);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(MUT);
        centered(g, "from " + inc.from, x0, y + 44);
        centered(g, m1 + " min to reach caller", mid, y + 44);
        centered(g, m2 + " min from caller", x1, y + 44);

        int idx = java.util.Arrays.asList(STAGES).indexOf(inc.status);
        int cw = (w - 28 - 4 * 6) / 5;
        for (int k = 0; k < 5; k++) {
            int cx = 14 + k * (cw + 6);
            g.setColor(k < idx ? P3 : k == idx ? P7 : P1);
            g.fillRoundRect(cx, 180, cw, 24, 10, 10);
            g.setColor(k == idx ? Color.WHITE : k < idx ? P9 : MUT);
            g.setFont(new Font("SansSerif", k == idx ? Font.BOLD : Font.PLAIN, 12));
            centered(g, STAGES[k], cx + cw / 2, 196);
        }
        if (idx < 0) {
            g.setColor(new Color(0x991b1b));
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString("Status: " + inc.status, 14, 196);
        }
        g.dispose();
    }
}

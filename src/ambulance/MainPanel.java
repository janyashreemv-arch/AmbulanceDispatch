package ambulance;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Main content with five screens: Dashboard, Fleet, New Call, Live Tracking and Incident Log. */
public class MainPanel extends JPanel {
	static final Color P9 = new Color(0x3b0764), P8 = new Color(0x581c87), P7 = new Color(0x7e22ce),
	        P5 = new Color(0x9333ea), P3 = new Color(0xd8b4fe), P1 = new Color(0xf3e8ff),
            BG = new Color(0xfaf8ff), INK = new Color(0x1f1535), MUT = new Color(0x6b6485), OK = new Color(0x0d9488);
    static final Font F = new Font("SansSerif", Font.PLAIN, 13), FB = F.deriveFont(Font.BOLD);
    private static final String[] SCREENS = {"Dashboard", "Fleet", "New Call", "Live Tracking", "Incident Log"};

    private final DispatchService svc;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final Map<String, JToggleButton> nav = new LinkedHashMap<>();
    private final JLabel msg = new JLabel(" ");
    private Timer msgTimer;
    private String cur = "Dashboard";

    // dashboard
    private final JLabel[] stat = new JLabel[5];
    // fleet
    private final JComboBox<String> fType = new JComboBox<>(new String[]{"All types", "Basic Life Support", "Advanced Life Support", "Air Ambulance"});
    private final JComboBox<String> fStat = new JComboBox<>(new String[]{"All", "Available", "On duty"});
    private final DefaultTableModel fleetModel = model("Vehicle ID", "Driver", "Type", "Current area", "Status");
    // new call
    private final JTextField caller = new JTextField(), landmark = new JTextField();
    private final JComboBox<String> placeBox = new JComboBox<>();
    private final JComboBox<Severity> sevBox = new JComboBox<>(Severity.values());
    private final JPanel resultHolder = new JPanel(new BorderLayout());
    private RoutePanel resultPanel;
    private Incident lastInc;
    private final AvailTable availCall = new AvailTable();
    private final HospTable hospTable = new HospTable();
    // tracking
    private final AvailTable availTrack = new AvailTable();
    private final JPanel activeList = new JPanel();
    private final Map<Integer, RoutePanel> routePanels = new LinkedHashMap<>();
    private List<Integer> shownIds = new ArrayList<>();
    // log
    private final JComboBox<Object> logSev = new JComboBox<>();
    private final DefaultTableModel logModel = model("#", "Caller", "Location", "Severity", "Ambulance", "Hospital",
            "Dispatched", "Picked up", "Returned", "Status");

    public MainPanel(DispatchService svc) {
        this.svc = svc;
        setBackground(BG);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        body.setBackground(BG);
        body.add(buildDashboard(), "Dashboard");
        body.add(buildFleet(), "Fleet");
        body.add(buildCall(), "New Call");
        body.add(buildTrack(), "Live Tracking");
        body.add(buildLog(), "Incident Log");
        add(body, BorderLayout.CENTER);

        svc.setListener(() -> SwingUtilities.invokeLater(this::refresh));
        new Timer(500, e -> refresh()).start();
        show("Dashboard");
    }

    /* ================= building the screens ================= */

    private JPanel buildHeader() {
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(P9);
        JLabel title = new JLabel("RescueGrid  |  Emergency Ambulance Dispatch Simulator");
        title.setForeground(Color.WHITE);
        title.setFont(F.deriveFont(Font.BOLD, 18f));
        title.setBorder(BorderFactory.createEmptyBorder(10, 16, 6, 16));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bar.setBackground(P9);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup grp = new ButtonGroup();
        for (String s : SCREENS) {
            JToggleButton b = new JToggleButton(s);
            b.setFont(FB);
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
            b.setOpaque(true);
            b.addActionListener(e -> show(s));
            grp.add(b);
            nav.put(s, b);
            bar.add(b);
        }
        top.add(title);
        top.add(bar);
        msg.setFont(FB);
        msg.setOpaque(true);
        msg.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        msg.setBackground(BG);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(top, BorderLayout.NORTH);
        wrap.add(msg, BorderLayout.SOUTH);
        return wrap;
    }

    private JPanel page(String heading) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JLabel h = new JLabel(heading);
        h.setFont(F.deriveFont(Font.BOLD, 20f));
        h.setForeground(P8);
        p.add(h, BorderLayout.NORTH);
        return p;
    }

    private JPanel buildDashboard() {
        JPanel p = page("Dashboard");
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(BG);
        JPanel stats = new JPanel(new GridLayout(1, 5, 12, 0));
        stats.setBackground(BG);
        Color[] cols = {P7, OK, new Color(0xdb2777), new Color(0xea580c), P9};
        String[] names = {"Total vehicles", "Available", "On duty", "Active incidents", "Calls logged"};
        for (int i = 0; i < 5; i++) {
            JPanel box = new JPanel(new GridLayout(2, 1));
            box.setBackground(cols[i]);
            box.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            stat[i] = new JLabel("0");
            stat[i].setFont(F.deriveFont(Font.BOLD, 30f));
            stat[i].setForeground(Color.WHITE);
            JLabel n = new JLabel(names[i]);
            n.setForeground(Color.WHITE);
            n.setFont(F);
            box.add(stat[i]);
            box.add(n);
            stats.add(box);
        }
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setBackground(BG);
        actions.add(button("Log new call", true, e -> show("New Call")));
        actions.add(button("Live tracking", false, e -> show("Live Tracking")));
        actions.add(button("View fleet", false, e -> show("Fleet")));
        actions.add(button("Incident log", false, e -> show("Incident Log")));
        actions.add(button("Reset: make all ambulances available", false, e -> {
            svc.resetAll();
            showMsg("All ambulances are available again.", true);
        }));
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel how = new JLabel("<html><b>How to use</b><ol style='margin-top:4px'>"
                + "<li>Open <b>New Call</b>, type the caller name and the area, choose the severity, then press <b>Dispatch</b> or <b>Book</b> an ambulance.</li>"
                + "<li>Open <b>Live Tracking</b> to watch the ambulance travel to the caller and then to the hospital.</li>"
                + "<li>Open <b>Incident Log</b> to see the dispatch, pickup and return times.</li></ol>"
                + "<span style='color:#6b6485'>Areas, ambulances and hospitals are demo data, not real-time.</span></html>");
        how.setFont(F);
        how.setOpaque(true);
        how.setBackground(P1);
        how.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        how.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(stats);
        center.add(Box.createVerticalStrut(16));
        center.add(actions);
        center.add(Box.createVerticalStrut(16));
        center.add(how);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildFleet() {
        JPanel p = page("Fleet");
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setBackground(BG);
        filters.add(new JLabel("Type:"));
        filters.add(fType);
        filters.add(new JLabel("Status:"));
        filters.add(fStat);
        fType.addActionListener(e -> refresh());
        fStat.addActionListener(e -> refresh());
        JPanel c = new JPanel(new BorderLayout(0, 8));
        c.setBackground(BG);
        c.add(filters, BorderLayout.NORTH);
        c.add(new JScrollPane(table(fleetModel)), BorderLayout.CENTER);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildCall() {
        JPanel p = page("Log Distress Call");
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBackground(BG);

        for (String s : svc.getPlaceNames()) placeBox.addItem(s);
        placeBox.setEditable(true);
        placeBox.setSelectedItem("");
        JPanel form = new JPanel(new GridLayout(2, 4, 10, 2));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(P1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        form.add(label("Caller name"));
        form.add(label("Area / place (type any area)"));
        form.add(label("Landmark (optional)"));
        form.add(label("Severity"));
        form.add(caller);
        form.add(placeBox);
        form.add(landmark);
        form.add(sevBox);
        form.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        buttons.setBackground(BG);
        buttons.add(button("Dispatch nearest ambulance", true, e -> doCall(null)));
        buttons.add(button("Book selected ambulance", true, e -> {
            String id = availCall.selectedId();
            if (id == null) {
                showMsg("Click an ambulance in the list below first, then press Book selected ambulance.", false);
                return;
            }
            doCall(findVehicle(id));
        }));
        buttons.add(button("Simulate concurrent calls", false, e -> simulate()));
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel note = new JLabel("To book: click an ambulance in the list below, then press Book. Any area can be typed. All data is demo, not real-time.");
        note.setForeground(MUT);

        resultHolder.setBackground(BG);
        resultHolder.setPreferredSize(new Dimension(640, 215));
        resultHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 215));

        JPanel lists = new JPanel(new GridLayout(1, 2, 12, 0));
        lists.setBackground(BG);
        lists.add(listBox("Available ambulances (nearest first)", availCall.table));
        lists.add(listBox("Nearby hospitals (nearest first)", hospTable.table));
        lists.setPreferredSize(new Dimension(640, 190));
        lists.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));

        for (JComponent x : new JComponent[]{form, buttons, note, resultHolder, lists}) x.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(form);
        col.add(buttons);
        col.add(note);
        col.add(Box.createVerticalStrut(6));
        col.add(resultHolder);
        col.add(Box.createVerticalStrut(6));
        col.add(lists);
        p.add(new JScrollPane(col), BorderLayout.CENTER);
        return p;
    }

    private JPanel listBox(String title, JTable t) {
        JPanel b = new JPanel(new BorderLayout(0, 4));
        b.setBackground(BG);
        JLabel l = new JLabel(title);
        l.setFont(F.deriveFont(Font.BOLD, 15f));
        l.setForeground(P8);
        b.add(l, BorderLayout.NORTH);
        b.add(new JScrollPane(t), BorderLayout.CENTER);
        return b;
    }

    private JPanel buildTrack() {
        JPanel p = page("Live Dispatch Tracking");
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBackground(BG);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        buttons.setBackground(BG);
        buttons.add(button("Simulate concurrent calls", true, e -> simulate()));
        buttons.add(button("Reset all ambulances", false, e -> {
            svc.resetAll();
            showMsg("All ambulances are available again.", true);
        }));
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel a = new JLabel("Available ambulances");
        a.setFont(F.deriveFont(Font.BOLD, 15f));
        a.setForeground(P8);
        JScrollPane sp = new JScrollPane(availTrack.table);
        sp.setPreferredSize(new Dimension(640, 130));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        JPanel bookRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bookRow.setBackground(BG);
        bookRow.add(button("Book selected ambulance", true, e -> {
            String id = availTrack.selectedId();
            if (id == null) { showMsg("Select an ambulance in the list first.", false); return; }
            show("New Call");
            availCall.refresh("");
            availCall.select(id);
            showMsg("Enter the caller name and area, then press Book selected ambulance.", true);
        }));
        bookRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel d = new JLabel("Active dispatches");
        d.setFont(F.deriveFont(Font.BOLD, 15f));
        d.setForeground(P8);
        activeList.setLayout(new BoxLayout(activeList, BoxLayout.Y_AXIS));
        activeList.setBackground(BG);
        for (Component x : new Component[]{buttons, a, sp, bookRow, d, activeList}) ((javax.swing.JComponent) x).setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(buttons);
        col.add(a);
        col.add(Box.createVerticalStrut(4));
        col.add(sp);
        col.add(bookRow);
        col.add(d);
        col.add(Box.createVerticalStrut(6));
        col.add(activeList);
        JScrollPane scroll = new JScrollPane(col);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildLog() {
        JPanel p = page("Incident Log");
        logSev.addItem("All severities");
        for (Severity s : Severity.values()) logSev.addItem(s);
        logSev.addActionListener(e -> refresh());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setBackground(BG);
        top.add(new JLabel("Severity:"));
        top.add(logSev);
        top.add(button("Clear finished incidents", false, e -> svc.clearFinished()));
        JLabel path = new JLabel("Dispatch log file: " + svc.getLogPath());
        path.setForeground(MUT);
        top.add(path);
        JPanel c = new JPanel(new BorderLayout(0, 8));
        c.setBackground(BG);
        c.add(top, BorderLayout.NORTH);
        c.add(new JScrollPane(table(logModel)), BorderLayout.CENTER);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    /* ================= actions ================= */

    public void show(String screen) {
        cur = screen;
        cards.show(body, screen);
        for (Map.Entry<String, JToggleButton> e : nav.entrySet()) {
            boolean on = e.getKey().equals(screen);
            e.getValue().setSelected(on);
            e.getValue().setBackground(on ? BG : P9);
            e.getValue().setForeground(on ? P8 : P3);
        }
        refresh();
    }

    private EmergencyVehicle findVehicle(String id) {
        for (EmergencyVehicle v : svc.getFleet()) if (v.getVehicleId().equals(id)) return v;
        return null;
    }

    private void doCall(EmergencyVehicle chosen) {
        String name = caller.getText().trim();
        Object item = placeBox.getEditor().getItem();
        String place = svc.canon(item == null ? "" : item.toString());
        if (name.isEmpty() || place.isEmpty()) {
            showMsg("Enter the caller name and the area first.", false);
            return;
        }
        try {
            Incident i = svc.dispatch(name, landmark.getText().trim(), place, (Severity) sevBox.getSelectedItem(), chosen);
            lastInc = i;
            resultHolder.removeAll();
            resultPanel = new RoutePanel(i);
            resultHolder.add(resultPanel, BorderLayout.CENTER);
            resultHolder.revalidate();
            showMsg("Incident #" + i.id + ": " + i.vehicleId + " (" + i.vehicleType + ") is on the way. Patient goes to " + i.hospital + ".", true);
            caller.setText("");
            landmark.setText("");
        } catch (FleetUnavailableException ex) {
            showMsg("FleetUnavailableException: " + ex.getMessage(), false);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "FleetUnavailableException", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void simulate() {
        svc.simulate(5, text -> SwingUtilities.invokeLater(() -> showMsg(text, !text.contains("failed"))));
    }

    private void showMsg(String text, boolean ok) {
        msg.setText(text);
        msg.setForeground(ok ? new Color(0x0f5f58) : new Color(0x991b1b));
        msg.setBackground(ok ? new Color(0xccfbf1) : new Color(0xfee2e2));
        if (msgTimer != null) msgTimer.stop();
        msgTimer = new Timer(8000, e -> {
            msg.setText(" ");
            msg.setBackground(BG);
        });
        msgTimer.setRepeats(false);
        msgTimer.start();
    }

    /* ================= refreshing ================= */

    private void refresh() {
        List<EmergencyVehicle> fleet = svc.getFleet();
        List<Incident> inc = svc.getIncidents();
        switch (cur) {
            case "Dashboard":
                long av = fleet.stream().filter(EmergencyVehicle::isAvailable).count();
                stat[0].setText(String.valueOf(fleet.size()));
                stat[1].setText(String.valueOf(av));
                stat[2].setText(String.valueOf(fleet.size() - av));
                stat[3].setText(String.valueOf(inc.stream().filter(Incident::isActive).count()));
                stat[4].setText(String.valueOf(inc.size()));
                break;
            case "Fleet":
                fleetModel.setRowCount(0);
                String t = (String) fType.getSelectedItem(), s = (String) fStat.getSelectedItem();
                for (EmergencyVehicle v : fleet) {
                    if (fType.getSelectedIndex() > 0 && !v.getTypeName().equals(t)) continue;
                    if (fStat.getSelectedIndex() == 1 && !v.isAvailable()) continue;
                    if (fStat.getSelectedIndex() == 2 && v.isAvailable()) continue;
                    fleetModel.addRow(new Object[]{v.getVehicleId(), v.getDriverName(), v.getTypeName(),
                            v.getCurrentZone(), v.isAvailable() ? "Available" : "On duty"});
                }
                break;
            case "New Call":
                Object it = placeBox.getEditor().getItem();
                String pl = it == null ? "" : svc.canon(it.toString());
                availCall.refresh(pl);
                hospTable.refresh(pl);
                if (resultPanel != null) resultPanel.repaint();
                break;
            case "Live Tracking":
                availTrack.refresh("");
                refreshTracking(inc);
                break;
            case "Incident Log":
                logModel.setRowCount(0);
                Object f = logSev.getSelectedItem();
                for (Incident i : inc) {
                    if (f instanceof Severity && i.severity != f) continue;
                    logModel.addRow(new Object[]{i.id, i.caller, i.place + (i.landmark.isEmpty() ? "" : " (" + i.landmark + ")"),
                            i.severity, i.vehicleId, i.hospital, i.tDispatch, i.tPickup, i.tReturn, i.status});
                }
                break;
            default:
        }
    }

    private void refreshTracking(List<Incident> all) {
        List<Incident> shown = new ArrayList<>();
        for (Incident i : all) if (i.isActive()) shown.add(i);
        int done = 0;
        for (Incident i : all) if (i.status.equals("Completed") && done++ < 3) shown.add(i);
        List<Integer> ids = shown.stream().map(i -> i.id).collect(Collectors.toList());
        if (!ids.equals(shownIds)) {
            shownIds = ids;
            activeList.removeAll();
            if (shown.isEmpty()) {
                JLabel none = new JLabel("No active dispatches. Log a call or press Simulate concurrent calls.");
                none.setForeground(MUT);
                activeList.add(none);
            }
            for (Incident i : shown) {
                RoutePanel rp = routePanels.computeIfAbsent(i.id, k -> new RoutePanel(i));
                rp.setAlignmentX(Component.LEFT_ALIGNMENT);
                activeList.add(rp);
                activeList.add(Box.createVerticalStrut(8));
            }
            activeList.revalidate();
        }
        activeList.repaint();
    }

    /* ================= small helpers ================= */

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setFont(F);
        t.setRowHeight(26);
        t.setGridColor(P1);
        t.setSelectionBackground(P3);
        t.setSelectionForeground(INK);
        t.getTableHeader().setBackground(P8);
        t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setFont(FB);
        t.setFillsViewportHeight(true);
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        t.setDefaultRenderer(Object.class, r);
        return t;
    }

    private static JLabel label(String s) {
        JLabel l = new JLabel(s);
        l.setFont(FB);
        l.setForeground(MUT);
        return l;
    }

    private static JButton button(String text, boolean primary, java.awt.event.ActionListener a) {
        JButton b = new JButton(text);
        b.setFont(FB);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBackground(primary ? P7 : P1);
        b.setForeground(primary ? Color.WHITE : P8);
        b.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        b.addActionListener(a);
        return b;
    }

    /** List of available ambulances; rebuilt only when its content changes so the selection is kept. */
    private class AvailTable {
        final DefaultTableModel m = model("Vehicle ID", "Type", "Driver", "Now at", "ETA to caller");
        final JTable table = table(m);
        private String sig = "";

        void refresh(String place) {
            List<EmergencyVehicle> list = svc.getFleet().stream().filter(EmergencyVehicle::isAvailable).collect(Collectors.toList());
            if (!place.isEmpty()) list.sort(Comparator.comparingDouble(v -> svc.dist(v.getCurrentZone(), place)));
            List<Object[]> rows = new ArrayList<>();
            for (EmergencyVehicle v : list) {
                rows.add(new Object[]{v.getVehicleId(), v.getTypeName(), v.getDriverName(), v.getCurrentZone(),
                        place.isEmpty() ? "-" : DispatchService.minutes(svc.travel(v, v.getCurrentZone(), place)) + " min"});
            }
            String s = rows.stream().map(Arrays::toString).collect(Collectors.joining());
            if (s.equals(sig)) return;
            String keep = selectedId();
            sig = s;
            m.setRowCount(0);
            for (Object[] r : rows) m.addRow(r);
            select(keep);
        }

        String selectedId() {
            int r = table.getSelectedRow();
            return r < 0 ? null : (String) m.getValueAt(r, 0);
        }

        void select(String id) {
            if (id == null) return;
            for (int r = 0; r < m.getRowCount(); r++)
                if (id.equals(m.getValueAt(r, 0))) table.setRowSelectionInterval(r, r);
        }
    }

    /** List of hospitals sorted by distance from the typed area; the nearest one is used for the route. */
    private class HospTable {
        final DefaultTableModel m = model("Hospital", "Area", "ETA from caller", "Route");
        final JTable table = table(m);
        private String sig = "";

        void refresh(String place) {
            List<Hospital> list = svc.getHospitals();
            if (!place.isEmpty()) list.sort(Comparator.comparingDouble(h -> svc.dist(h.zone, place)));
            List<Object[]> rows = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                Hospital h = list.get(i);
                double secs = Math.max(1, svc.dist(h.zone, place.isEmpty() ? h.zone : place) * DispatchService.SECS_PER_UNIT);
                rows.add(new Object[]{h.name, h.zone, place.isEmpty() ? "-" : DispatchService.minutes(secs) + " min",
                        place.isEmpty() ? "" : i == 0 ? "Nearest - used for route" : ""});
            }
            String s = rows.stream().map(Arrays::toString).collect(Collectors.joining());
            if (s.equals(sig)) return;
            sig = s;
            m.setRowCount(0);
            for (Object[] r : rows) m.addRow(r);
        }
    }
}

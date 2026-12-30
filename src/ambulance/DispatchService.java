package ambulance;

import java.io.FileWriter;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** All dispatch rules: demo data, nearest-ambulance logic, threads and file logging. */
public class DispatchService {

	public static final int TRIP_SECS = 600;           // whole trip = 10 minutes
	public static final int TRIP_MINUTES = TRIP_SECS / 60;
	public static final int DISPATCH_SECS = 1;
	public static final int SCENE_SECS = 3;
	public static final double SECS_PER_UNIT = 4.0;    // only for the ETA estimates in the lists
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Map<String, double[]> places = new LinkedHashMap<>();
    private final List<Hospital> hospitals = new ArrayList<>();
    private final List<EmergencyVehicle> fleet = new ArrayList<>();
    private final List<Incident> incidents = new ArrayList<>();
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });
    private final Object logLock = new Object();
    private final File logFile = new File("dispatch_log.txt");   // dispatch logs are stored in this file
    private volatile int epoch = 0;
    private int nextId = 1;
    private volatile Runnable listener = () -> { };

    public DispatchService() {
        loadDemoData();
    }

    /* ================= DEMO DATA: edit here ================= */
    private void loadDemoData() {
        // any other place typed by the user gets a fixed demo position automatically
        places.put("Malleshwaram", new double[]{38, 30});
        places.put("Indiranagar", new double[]{60, 45});
        places.put("Whitefield", new double[]{90, 40});
        places.put("Koramangala", new double[]{58, 65});
        places.put("Jayanagar", new double[]{45, 75});
        places.put("Yelahanka", new double[]{50, 10});
        places.put("Hebbal", new double[]{45, 18});
        places.put("Electronic City", new double[]{65, 92});

        hospitals.add(new Hospital("City General Hospital", "Malleshwaram"));
        hospitals.add(new Hospital("Lakeside Medical Centre", "Koramangala"));
        hospitals.add(new Hospital("Northgate Hospital", "Yelahanka"));
        hospitals.add(new Hospital("Eastview Hospital", "Whitefield"));

        fleet.add(new BasicLifeSupport("AMB-101", "Ravi Kumar", "Indiranagar"));
        fleet.add(new BasicLifeSupport("AMB-102", "Suresh Nair", "Yelahanka"));
        fleet.add(new AdvancedLifeSupport("AMB-103", "Meena Iyer", "Jayanagar"));
        fleet.add(new AdvancedLifeSupport("AMB-104", "Arjun Das", "Whitefield"));
        fleet.add(new BasicLifeSupport("AMB-105", "Kavya Rao", "Malleshwaram"));
        fleet.add(new AirAmbulance("AMB-201", "Imran Khan", "Hebbal"));
    }

    private static final String[] CALLERS = {"Anita Rao", "Vikram Shah", "Sneha Pillai", "Mohan Lal", "Farah Sheikh", "Rahul Dev"};
    private static final String[] LANDMARKS = {"City Mall", "Bus Stand", "Lake View Road", "Railway Station", "College Gate", "Market Square"};

    /* ================= helpers ================= */
    public void setListener(Runnable r) { this.listener = r; }
    private void fire() { listener.run(); }
    public String getLogPath() { return logFile.getAbsolutePath(); }
    public List<String> getPlaceNames() { return new ArrayList<>(places.keySet()); }
    public List<Hospital> getHospitals() { return new ArrayList<>(hospitals); }
    public synchronized List<EmergencyVehicle> getFleet() { return new ArrayList<>(fleet); }
    public synchronized List<Incident> getIncidents() { return new ArrayList<>(incidents); }
    private static String now() { return LocalTime.now().format(TIME); }

    public String canon(String name) {
        String n = name.trim();
        for (String p : places.keySet()) if (p.equalsIgnoreCase(n)) return p;
        return n;
    }

    /** Fixed demo position for any place name, known or typed by the user. */
    public double[] pos(String name) {
        String k = name.trim().toLowerCase();
        for (Map.Entry<String, double[]> e : places.entrySet())
            if (e.getKey().toLowerCase().equals(k)) return e.getValue();
        int h = 5381;
        for (char c : k.toCharArray()) h = ((h << 5) + h + c);
        h = h & 0x7fffffff;
        return new double[]{h % 90 + 5, (h / 97) % 90 + 5};
    }

    public double dist(String a, String b) {
        double[] p = pos(a), q = pos(b);
        return Math.hypot(p[0] - q[0], p[1] - q[1]);
    }

    public double travel(EmergencyVehicle v, String a, String b) {
        return Math.max(1, dist(a, b) * SECS_PER_UNIT / v.getSpeed());
    }

    public static int minutes(double secs) { return Math.max(1, (int) Math.round(secs / 60.0)); }

    private Hospital nearestHospital(String place) {
        Hospital best = hospitals.get(0);
        for (Hospital h : hospitals) if (dist(h.zone, place) < dist(best.zone, place)) best = h;
        return best;
    }

    /* ================= dispatching ================= */

    /** Assigns an ambulance (the nearest suitable one when chosen is null) and starts its own thread. */
    public synchronized Incident dispatch(String caller, String landmark, String place, Severity sev,
                                          EmergencyVehicle chosen) throws FleetUnavailableException {
        EmergencyVehicle v = chosen;
        if (v == null) {
            List<EmergencyVehicle> free = new ArrayList<>();
            for (EmergencyVehicle x : fleet) if (x.isAvailable()) free.add(x);
            if (free.isEmpty())
                throw new FleetUnavailableException("No ambulance is available. All vehicles are on duty. Wait for one to return or press Reset.");
            final int want = Math.min(sev.getRank(), 3);
            free.sort(Comparator.comparingInt((EmergencyVehicle x) -> Math.abs(x.getDispatchPriority() - want))
                    .thenComparingDouble(x -> dist(x.getCurrentZone(), place)));
            v = free.get(0);
        } else if (!v.isAvailable()) {
            throw new FleetUnavailableException(v.getVehicleId() + " is not available.");
        }
        Hospital h = nearestHospital(place);
        Incident inc = new Incident();
        inc.id = nextId++;
        inc.caller = caller;
        inc.landmark = landmark;
        inc.place = place;
        inc.severity = sev;
        inc.vehicleId = v.getVehicleId();
        inc.vehicleType = v.getTypeName();
        inc.from = v.getCurrentZone();
        inc.hospital = h.name;
        inc.hospitalZone = h.zone;
        double d1 = dist(v.getCurrentZone(), place), d2 = dist(place, h.zone);
        double q = (d1 + d2) == 0 ? 0.5 : d1 / (d1 + d2);
        q = Math.max(0.25, Math.min(0.75, q));
        double travelSecs = TRIP_SECS - DISPATCH_SECS - SCENE_SECS;
        inc.s1 = travelSecs * q;
        inc.s2 = travelSecs * (1 - q);
        
        inc.tDispatch = now();
        v.setAvailable(false);
        incidents.add(0, inc);
        log("Incident #" + inc.id + " DISPATCHED | " + sev + " | caller " + caller + " | " + place
                + " | " + inc.vehicleId + " (" + inc.vehicleType + ") | hospital " + h.name);
        final EmergencyVehicle fv = v;
        final int ep = epoch;
        pool.submit(() -> runIncident(inc, fv, ep));      // each dispatch runs on its own thread
        fire();
        return inc;
    }

    private void runIncident(Incident inc, EmergencyVehicle v, int ep) {
        try {
            if (!step(inc, "Dispatched", DISPATCH_SECS, ep)) return;
            if (!step(inc, "En Route", inc.s1, ep)) return;
            inc.tPickup = now();
            v.setCurrentZone(inc.place);
            log("Incident #" + inc.id + " PICKED UP at " + inc.place + " by " + inc.vehicleId);
            if (!step(inc, "At Scene", SCENE_SECS, ep)) return;
            if (!step(inc, "To Hospital", inc.s2, ep)) return;
            synchronized (this) {
                if (ep != epoch) return;
                v.setCurrentZone(inc.hospitalZone);
                v.setAvailable(true);
                inc.tReturn = now();
                inc.status = "Completed";
            }
            log("Incident #" + inc.id + " COMPLETED | " + inc.vehicleId + " returned and is available again");
            fire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean step(Incident inc, String status, double secs, int ep) throws InterruptedException {
        inc.status = status;
        inc.stageStart = System.currentTimeMillis();
        inc.stageDur = (long) (secs * 1000);
        fire();
        long end = inc.stageStart + inc.stageDur;
        while (System.currentTimeMillis() < end) {
            if (ep != epoch) return false;
            Thread.sleep(50);
        }
        return ep == epoch;
    }

    /** Makes every ambulance available again and cancels running dispatches. */
    public synchronized void resetAll() {
        epoch++;
        for (EmergencyVehicle v : fleet) {
            v.setAvailable(true);
            v.setCurrentZone(v.getHomeZone());
        }
        for (Incident i : incidents) if (i.isActive()) i.status = "Cancelled";
        log("RESET: all ambulances available again");
        fire();
    }

    public synchronized void clearFinished() {
        incidents.removeIf(i -> !i.isActive());
        fire();
    }

    /** Fires n calls from different city zones at the same moment, each from its own thread. */
    public void simulate(int n, Consumer<String> report) {
        pool.submit(() -> {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Boolean>> results = new ArrayList<>();
            List<String> names = getPlaceNames();
            Severity[] sevs = Severity.values();
            java.util.Random r = new java.util.Random();
            for (int i = 0; i < n; i++) {
                final String caller = CALLERS[r.nextInt(CALLERS.length)];
                final String lm = LANDMARKS[r.nextInt(LANDMARKS.length)];
                final String place = names.get(r.nextInt(names.size()));
                final Severity sev = sevs[r.nextInt(sevs.length)];
                results.add(pool.submit(() -> {
                    go.await();
                    try {
                        dispatch(caller, lm, place, sev, null);
                        return true;
                    } catch (FleetUnavailableException e) {
                        log("FleetUnavailableException for call from " + place + ": " + e.getMessage());
                        return false;
                    }
                }));
            }
            go.countDown();
            int ok = 0, fail = 0;
            for (Future<Boolean> f : results) {
                try { if (f.get()) ok++; else fail++; } catch (Exception e) { fail++; }
            }
            report.accept(ok + " calls from different areas were dispatched at the same time."
                    + (fail > 0 ? " " + fail + " failed: FleetUnavailableException (no free ambulance)." : ""));
        });
    }

    /* ================= file logging ================= */
    private void log(String text) {
        synchronized (logLock) {
            try (PrintWriter w = new PrintWriter(new FileWriter(logFile, true))) {
                w.println(now() + " | " + text);
            } catch (IOException e) {
                System.err.println("Could not write log file: " + e.getMessage());
            }
        }
    }
}

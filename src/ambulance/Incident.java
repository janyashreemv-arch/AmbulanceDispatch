package ambulance;

import java.util.Arrays;

/** One emergency call and everything that happens to it. */
public class Incident {
    public int id;
    public String caller, landmark, place, vehicleId, vehicleType, from, hospital, hospitalZone;
    public Severity severity;
    public double s1, s2;                       // travel seconds: ambulance->caller, caller->hospital
    public volatile String tDispatch = "-", tPickup = "-", tReturn = "-";
    public volatile String status = "Dispatched";
    public volatile long stageStart = System.currentTimeMillis();
    public volatile long stageDur = 1000;

    public boolean isActive() {
        return Arrays.asList("Dispatched", "En Route", "At Scene", "To Hospital").contains(status);
    }
}

package ambulance;

/** Abstract class holding the common properties of every emergency vehicle. */
public abstract class EmergencyVehicle {
    private final String vehicleId;
    private final String driverName;
    private final String homeZone;
    private volatile String currentZone;
    private volatile boolean available = true;

    protected EmergencyVehicle(String vehicleId, String driverName, String zone) {
        this.vehicleId = vehicleId;
        this.driverName = driverName;
        this.homeZone = zone;
        this.currentZone = zone;
    }

    /** Abstract dispatch priority: 1 = most advanced vehicle, 3 = basic vehicle. */
    public abstract int getDispatchPriority();

    public abstract String getTypeName();

    /** Travel speed multiplier (air ambulances are faster). */
    public abstract double getSpeed();

    public String getVehicleId() { return vehicleId; }
    public String getDriverName() { return driverName; }
    public String getHomeZone() { return homeZone; }
    public String getCurrentZone() { return currentZone; }
    public void setCurrentZone(String zone) { this.currentZone = zone; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}

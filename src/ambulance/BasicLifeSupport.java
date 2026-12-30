package ambulance;

public class BasicLifeSupport extends EmergencyVehicle {
    public BasicLifeSupport(String id, String driver, String zone) { super(id, driver, zone); }
    @Override public int getDispatchPriority() { return 3; }
    @Override public String getTypeName() { return "Basic Life Support"; }
    @Override public double getSpeed() { return 1.0; }
}

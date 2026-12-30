package ambulance;

public class AdvancedLifeSupport extends EmergencyVehicle {
    public AdvancedLifeSupport(String id, String driver, String zone) { super(id, driver, zone); }
    @Override public int getDispatchPriority() { return 2; }
    @Override public String getTypeName() { return "Advanced Life Support"; }
    @Override public double getSpeed() { return 1.0; }
}

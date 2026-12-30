package ambulance;

public class AirAmbulance extends EmergencyVehicle {
    public AirAmbulance(String id, String driver, String zone) { super(id, driver, zone); }
    @Override public int getDispatchPriority() { return 1; }
    @Override public String getTypeName() { return "Air Ambulance"; }
    @Override public double getSpeed() { return 2.0; }
}

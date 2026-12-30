package ambulance;

/** Custom exception thrown when no ambulance can be assigned to a call. */
public class FleetUnavailableException extends Exception {
    public FleetUnavailableException(String message) {
        super(message);
    }
}

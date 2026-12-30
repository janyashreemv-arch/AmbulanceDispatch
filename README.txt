RescueGrid - Emergency Ambulance Dispatch Simulator (Java Swing)
VTU 1BCS302 Micro-Project, Batch 16
Needs Java 17 or newer (check with: java -version)

RUN IN ECLIPSE
1. Unzip this folder.
2. File > Import > General > Existing Projects into Workspace > choose the unzipped folder > Finish.
3. Right-click src/ambulance/Main.java > Run As > Java Application.

RUN IN VS CODE
1. File > Open Folder > choose the unzipped folder (install the "Extension Pack for Java" once).
2. Open src/ambulance/Main.java and press Run.

WHERE EACH REQUIREMENT IS
- Abstract class EmergencyVehicle (vehicle ID, driver name, current zone, availability,
  abstract dispatch priority) ........ EmergencyVehicle.java
- BasicLifeSupport, AdvancedLifeSupport, AirAmbulance subclasses ... one file each
- Emergency severity Enum ............ Severity.java
- Custom FleetUnavailableException ... FleetUnavailableException.java
- Log distress calls, assign nearest ambulance, hospital routing, book an ambulance
  ................................... DispatchService.java (dispatch method)
- Dispatch logs stored in a file ..... dispatch_log.txt (created next to where you run the program)
- Multithreading, concurrent city zone calls ... DispatchService.java (every dispatch runs on its own
  thread; "Simulate concurrent calls" fires several calls at the same moment)
- GUI screens (live dispatch tracking, incident logging) ... MainPanel.java and RoutePanel.java

CHANGING DEMO DATA ON THE DAY
Open DispatchService.java and edit the block "DEMO DATA: edit here" (areas, hospitals, ambulances).
Any area typed on the New Call screen also works. All data is demo data, not real-time.

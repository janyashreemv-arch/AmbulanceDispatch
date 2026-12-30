package ambulance;

import java.awt.Color;

/** Enum that defines how severe an emergency is. */
public enum Severity {
    CRITICAL("Critical", 1, new Color(0xdc2626)),
    HIGH("High", 2, new Color(0xea580c)),
    MEDIUM("Medium", 3, new Color(0xca8a04)),
    LOW("Low", 4, new Color(0x059669));

    private final String label;
    private final int rank;
    private final Color color;

    Severity(String label, int rank, Color color) {
        this.label = label;
        this.rank = rank;
        this.color = color;
    }

    public int getRank() { return rank; }
    public Color getColor() { return color; }

    @Override
    public String toString() { return label; }
}

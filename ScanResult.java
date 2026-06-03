/**
 * Immutable result returned by any MessageScanner implementation.
 * Carries the detected ThreatLevel and a human-readable reason.
 */
public final class ScanResult {

    private final ThreatLevel level;
    private final String reason;

    public ScanResult(ThreatLevel level, String reason) {
        this.level  = level;
        this.reason = reason;
    }

    public ThreatLevel getLevel()  { return level; }
    public String      getReason() { return reason; }

    /** Returns a safe, neutral result. */
    public static ScanResult safe() {
        return new ScanResult(ThreatLevel.SAFE, "No threats detected.");
    }

    @Override
    public String toString() {
        return "[" + level.getLabel() + "] " + reason;
    }
}

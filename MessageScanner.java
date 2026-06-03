/**
 * Strategy interface for individual scam-detection modules.
 * Each implementation focuses on one category of threat.
 * ScamDetector aggregates all implementations and returns the worst result.
 *
 * Design pattern: Strategy Pattern
 */
public interface MessageScanner {
    /**
     * Scans the given message text for a specific category of threat.
     * @param message the raw message text
     * @return a ScanResult indicating the threat level and reason
     */
    ScanResult scan(String message);
}

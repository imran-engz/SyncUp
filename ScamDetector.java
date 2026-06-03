import java.util.Arrays;
import java.util.List;

/**
 * AI Firewall — aggregates all MessageScanner implementations and
 * returns the most severe threat result found in a message.
 *
 * Architecture: Composite + Strategy Pattern.
 * Each sub-detector is independently testable and swappable.
 *
 * Usage:
 *   ScamDetector detector = new ScamDetector();
 *   ScanResult result = detector.scan(messageText);
 *   if (result.getLevel() != ThreatLevel.SAFE) { // show warning }
 */
public class ScamDetector {

    private final List<MessageScanner> scanners;

    public ScamDetector() {
        this.scanners = Arrays.asList(
                new LinkScanner(),
                new KeywordScanner(),
                new UrgencyDetector(),
                new FakePrizeDetector()
        );
    }

    /**
     * Runs all sub-detectors and returns the most severe result.
     * Priority: DANGEROUS > SUSPICIOUS > SAFE
     *
     * @param message the raw message text to analyse
     * @return the most severe ScanResult found, or SAFE if none triggered
     */
    public ScanResult scan(String message) {
        if (message == null || message.trim().isEmpty()) return ScanResult.safe();

        ScanResult worst = ScanResult.safe();

        for (MessageScanner scanner : scanners) {
            ScanResult result = scanner.scan(message);

            // Keep escalating to the worst level found
            if (result.getLevel().ordinal() > worst.getLevel().ordinal()) {
                worst = result;
            }

            // Short-circuit — can't get worse than DANGEROUS
            if (worst.getLevel() == ThreatLevel.DANGEROUS) break;
        }

        return worst;
    }
}

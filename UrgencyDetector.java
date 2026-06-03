import java.util.Arrays;
import java.util.List;

/**
 * Detects manufactured urgency — a core social-engineering technique.
 * Scammers create artificial time pressure to bypass rational thinking.
 * Examples: "ACT NOW", "expires in 24 hours", "LAST CHANCE".
 */
public class UrgencyDetector implements MessageScanner {

    private static final List<String> DANGEROUS_URGENCY = Arrays.asList(
            "act immediately",
            "respond immediately",
            "your account will be deleted",
            "your account will be closed",
            "will be terminated",
            "legal action will be taken",
            "police will be contacted",
            "arrested if you don't",
            "last warning",
            "final notice"
    );

    private static final List<String> SUSPICIOUS_URGENCY = Arrays.asList(
            "act now",
            "act fast",
            "hurry",
            "limited time",
            "expires soon",
            "expires today",
            "expires in",
            "last chance",
            "don't delay",
            "respond within",
            "reply within",
            "24 hours",
            "48 hours",
            "urgent",
            "immediately",
            "asap",
            "as soon as possible",
            "time sensitive",
            "time is running out",
            "do not ignore",
            "do not delete",
            "do not share this"
    );

    @Override
    public ScanResult scan(String message) {
        if (message == null || message.isEmpty()) return ScanResult.safe();

        String lower = message.toLowerCase();

        for (String phrase : DANGEROUS_URGENCY) {
            if (lower.contains(phrase)) {
                return new ScanResult(ThreatLevel.DANGEROUS,
                        "Contains extreme urgency language: \"" + phrase + "\" — a common scam tactic.");
            }
        }

        for (String phrase : SUSPICIOUS_URGENCY) {
            if (lower.contains(phrase)) {
                return new ScanResult(ThreatLevel.SUSPICIOUS,
                        "Contains urgency language: \"" + phrase + "\"");
            }
        }

        return ScanResult.safe();
    }
}

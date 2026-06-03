import java.util.Arrays;
import java.util.List;

/**
 * Scans messages for known phishing and scam keywords.
 * Covers OTP requests, password harvesting, account credential theft,
 * and social-engineering trigger phrases.
 */
public class KeywordScanner implements MessageScanner {

    // These keywords in a message are immediately DANGEROUS
    private static final List<String> DANGEROUS_KEYWORDS = Arrays.asList(
            "enter your otp",
            "share your otp",
            "send otp",
            "give me your otp",
            "otp code",
            "enter your pin",
            "share your pin",
            "share your password",
            "send your password",
            "confirm your password",
            "enter your credit card",
            "card number",
            "cvv number",
            "ssn number",
            "social security",
            "bank account number",
            "verify your account",
            "click here to verify",
            "your account has been compromised",
            "your account will be suspended"
    );

    // These keywords in a message are SUSPICIOUS
    private static final List<String> SUSPICIOUS_KEYWORDS = Arrays.asList(
            "otp",
            "one time password",
            "password",
            "pin number",
            "bank details",
            "credit card",
            "debit card",
            "account suspended",
            "verify now",
            "confirm identity",
            "login credentials",
            "security code",
            "access code",
            "wire transfer",
            "send money",
            "gift card",
            "itunes card",
            "google play card",
            "bitcoin",
            "cryptocurrency transfer",
            "wallet address"
    );

    @Override
    public ScanResult scan(String message) {
        if (message == null || message.isEmpty()) return ScanResult.safe();

        String lower = message.toLowerCase();

        for (String keyword : DANGEROUS_KEYWORDS) {
            if (lower.contains(keyword)) {
                return new ScanResult(ThreatLevel.DANGEROUS,
                        "Contains a dangerous phishing phrase: \"" + keyword + "\"");
            }
        }

        for (String keyword : SUSPICIOUS_KEYWORDS) {
            if (lower.contains(keyword)) {
                return new ScanResult(ThreatLevel.SUSPICIOUS,
                        "Contains a suspicious keyword: \"" + keyword + "\"");
            }
        }

        return ScanResult.safe();
    }
}

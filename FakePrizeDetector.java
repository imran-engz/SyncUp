import java.util.Arrays;
import java.util.List;

/**
 * Detects fake prize, lottery, and reward scams.
 * These messages falsely claim the user has won something to extract
 * personal data, fees, or financial information.
 */
public class FakePrizeDetector implements MessageScanner {

    private static final List<String> DANGEROUS_PRIZE_PHRASES = Arrays.asList(
            "you have won",
            "you've won",
            "you are the winner",
            "congratulations you have been selected",
            "claim your prize",
            "claim your reward",
            "click to claim",
            "you have been chosen",
            "lucky winner",
            "grand prize winner"
    );

    private static final List<String> SUSPICIOUS_PRIZE_PHRASES = Arrays.asList(
            "congratulations",
            "you won",
            "winner",
            "prize",
            "lottery",
            "jackpot",
            "selected for reward",
            "free iphone",
            "free gift",
            "free money",
            "free cash",
            "free voucher",
            "cash reward",
            "cash prize",
            "million dollars",
            "billion dollars",
            "100% free",
            "no cost",
            "claim now",
            "redeem now",
            "promo code",
            "special offer just for you"
    );

    @Override
    public ScanResult scan(String message) {
        if (message == null || message.isEmpty()) return ScanResult.safe();

        String lower = message.toLowerCase();

        for (String phrase : DANGEROUS_PRIZE_PHRASES) {
            if (lower.contains(phrase)) {
                return new ScanResult(ThreatLevel.DANGEROUS,
                        "Fake prize scam detected: \"" + phrase + "\" — do not click any links.");
            }
        }

        for (String phrase : SUSPICIOUS_PRIZE_PHRASES) {
            if (lower.contains(phrase)) {
                return new ScanResult(ThreatLevel.SUSPICIOUS,
                        "Possible fake reward message: \"" + phrase + "\"");
            }
        }

        return ScanResult.safe();
    }
}

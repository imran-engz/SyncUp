import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scans a message for suspicious hyperlinks.
 * Flags shortened URLs, non-standard TLDs used by phishers,
 * and links with IP addresses instead of domain names.
 */
public class LinkScanner implements MessageScanner {

    // Regex to find any URL-like token in the message
    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)(https?://|www\\.)([\\w\\-]+\\.)+[\\w\\-]+(:[0-9]+)?(/[^\\s]*)?",
            Pattern.CASE_INSENSITIVE
    );

    // Regex to detect raw IP-address URLs  e.g. http://192.168.1.1/login
    private static final Pattern IP_URL_PATTERN = Pattern.compile(
            "(?i)https?://\\d{1,3}(\\.\\d{1,3}){3}"
    );

    // Known URL-shortening services often used in phishing
    private static final List<String> SHORTENER_DOMAINS = Arrays.asList(
            "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly",
            "is.gd", "buff.ly", "adf.ly", "short.link", "cutt.ly",
            "rebrand.ly", "tiny.cc", "lnkd.in"
    );

    // Suspicious top-level domains frequently abused in phishing
    private static final List<String> SUSPICIOUS_TLDS = Arrays.asList(
            ".xyz", ".top", ".pw", ".tk", ".ml", ".ga", ".cf",
            ".click", ".loan", ".work", ".date", ".racing", ".win",
            ".stream", ".download", ".party"
    );

    @Override
    public ScanResult scan(String message) {
        if (message == null || message.isEmpty()) return ScanResult.safe();

        String lower = message.toLowerCase();

        // Check for IP-based URLs — always dangerous
        if (IP_URL_PATTERN.matcher(lower).find()) {
            return new ScanResult(ThreatLevel.DANGEROUS,
                    "Contains a link with a raw IP address — common in phishing attacks.");
        }

        Matcher urlMatcher = URL_PATTERN.matcher(lower);
        while (urlMatcher.find()) {
            String url = urlMatcher.group();

            // Check shortened links — suspicious
            for (String shortener : SHORTENER_DOMAINS) {
                if (url.contains(shortener)) {
                    return new ScanResult(ThreatLevel.SUSPICIOUS,
                            "Contains a shortened URL (" + shortener + "). Destination is hidden.");
                }
            }

            // Check suspicious TLDs — suspicious
            for (String tld : SUSPICIOUS_TLDS) {
                if (url.contains(tld)) {
                    return new ScanResult(ThreatLevel.SUSPICIOUS,
                            "Contains a link with a suspicious domain extension (" + tld + ").");
                }
            }
        }

        return ScanResult.safe();
    }
}

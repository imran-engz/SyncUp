import java.awt.Color;

/**
 * Represents the severity of a scam/phishing threat detected in a message.
 * Used by the AI Firewall (ScamDetector) to classify messages.
 */
public enum ThreatLevel {

    SAFE(new Color(39, 174, 96), "✅ SAFE"),
    SUSPICIOUS(new Color(230, 126, 34), "⚠️ SUSPICIOUS"),
    DANGEROUS(new Color(192, 57, 43), "🚨 DANGEROUS");

    private final Color displayColor;
    private final String label;

    ThreatLevel(Color displayColor, String label) {
        this.displayColor = displayColor;
        this.label = label;
    }

    public Color getDisplayColor() { return displayColor; }
    public String getLabel()       { return label; }
}

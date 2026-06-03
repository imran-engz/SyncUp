/**
 * Breaks a message into bullet points by splitting on sentence boundaries,
 * conjunctions, and common list indicators — making dense messages
 * easy to scan at a glance.
 */
public class BulletPointExplanation implements ExplanationStrategy {

    @Override
    public String explain(String text) {
        if (text == null || text.trim().isEmpty())
            return "(Empty message)";

        // Strip sender prefix  e.g. "Alice: Please do X, then Y"
        String body = text.contains(":") ? text.substring(text.indexOf(":") + 1).trim() : text;

        // Split on: sentence endings, semicolons, "and", "but", "also", "then"
        String[] rawParts = body.split(
                "(?<=[.!?;])\\s+|\\s+(?i)(and|but|also|then|furthermore|additionally|moreover)\\s+"
        );

        StringBuilder sb = new StringBuilder("📋 Key Points:\n");
        int pointNum = 1;
        for (String part : rawParts) {
            String trimmed = part.trim()
                    .replaceAll("(?i)^(and|but|also|then|furthermore|additionally|moreover)\\s+", "");
            if (trimmed.isEmpty()) continue;
            // Capitalise first letter
            trimmed = Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
            // Ensure ends with punctuation
            if (!trimmed.matches(".*[.!?]$")) trimmed += ".";
            sb.append("  ").append(pointNum++).append(". ").append(trimmed).append("\n");
        }

        if (pointNum == 1) {
            // Could not split — just present as-is
            sb.append("  1. ").append(body).append("\n");
        }

        return sb.toString().trim();
    }
}

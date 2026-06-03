/**
 * Condenses a message into a short TL;DR (1-2 sentences).
 * Extracts the most important sentence based on word count
 * and keyword significance.
 */
public class ShortSummaryExplanation implements ExplanationStrategy {

    private static final String[] IMPORTANT_WORDS = {
            "deadline", "urgent", "meeting", "submit", "due",
            "project", "exam", "task", "important", "required",
            "must", "need", "please", "confirm", "review"
    };

    @Override
    public String explain(String text) {
        if (text == null || text.trim().isEmpty())
            return "(No content to summarize)";

        String body = text.contains(":") ? text.substring(text.indexOf(":") + 1).trim() : text;

        // Split into sentences
        String[] sentences = body.split("(?<=[.!?])\\s+");

        if (sentences.length == 0) {
            return "📝 TL;DR:\n  " + truncate(body, 120);
        }

        // Score each sentence by important-word count
        String best = sentences[0];
        int bestScore = score(sentences[0]);

        for (String sentence : sentences) {
            int s = score(sentence);
            if (s > bestScore) {
                bestScore = s;
                best = sentence;
            }
        }

        String summary = best.trim();
        if (!summary.matches(".*[.!?]$")) summary += ".";

        return "📝 TL;DR:\n  " + summary
                + (sentences.length > 2 ? "\n  (+" + (sentences.length - 1) + " more points)" : "");
    }

    private int score(String sentence) {
        String lower = sentence.toLowerCase();
        int score = 0;
        for (String word : IMPORTANT_WORDS) {
            if (lower.contains(word)) score += 2;
        }
        // Longer sentences carry more information
        score += sentence.split("\\s+").length / 5;
        return score;
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}

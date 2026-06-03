import java.util.*;

/**
 * Produces a thorough, structured summary suitable for academic
 * or formal documentation. Includes participant analysis,
 * topic frequency, and a chronological overview.
 */
public class AcademicSummarizer implements Summarizer {

    @Override
    public String summarize(List<String> messages) {
        if (messages == null || messages.isEmpty())
            return "Insufficient data for academic summary.";

        // --- Participant analysis ---
        Map<String, Integer> senderCount = new LinkedHashMap<>();
        int totalWords = 0;
        int questionCount = 0;

        // --- Topic frequency ---
        Map<String, Integer> topicHits = new LinkedHashMap<>();
        String[] topics = {"project", "exam", "deadline", "meeting", "task",
                           "assignment", "research", "report", "presentation",
                           "schedule", "urgent", "review", "submit", "complete"};
        for (String t : topics) topicHits.put(t, 0);

        for (String msg : messages) {
            // Extract sender
            String sender = "Unknown";
            if (msg.contains(":")) sender = msg.substring(0, msg.indexOf(":")).trim();

            senderCount.merge(sender, 1, Integer::sum);

            // Word count (rough)
            String body = msg.contains(":") ? msg.substring(msg.indexOf(":") + 1) : msg;
            totalWords += body.trim().split("\\s+").length;

            if (msg.contains("?")) questionCount++;

            String lower = msg.toLowerCase();
            for (String t : topics) {
                if (lower.contains(t)) topicHits.merge(t, 1, Integer::sum);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📚 ACADEMIC SUMMARY\n");
        sb.append("═══════════════════════════════════════\n\n");

        sb.append("1. CONVERSATION STATISTICS\n");
        sb.append("   Total messages  : ").append(messages.size()).append("\n");
        sb.append("   Approx. words   : ").append(totalWords).append("\n");
        sb.append("   Questions posed : ").append(questionCount).append("\n\n");

        sb.append("2. PARTICIPANT CONTRIBUTIONS\n");
        senderCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> sb.append("   ").append(e.getKey())
                        .append(" — ").append(e.getValue()).append(" message(s)\n"));

        sb.append("\n3. DOMINANT TOPICS (by frequency)\n");
        topicHits.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> sb.append("   [").append(e.getValue()).append("x] ")
                        .append(e.getKey().toUpperCase()).append("\n"));

        sb.append("\n4. CONTENT OVERVIEW\n");
        // Show first and last message snippets
        String first = truncate(messages.get(0), 80);
        String last  = truncate(messages.get(messages.size() - 1), 80);
        sb.append("   First message  : ").append(first).append("\n");
        sb.append("   Last message   : ").append(last).append("\n");

        sb.append("\n5. CONCLUSION\n");
        sb.append("   The conversation involved ").append(senderCount.size())
                .append(" participant(s) across ").append(messages.size())
                .append(" message(s).\n");

        long activeTopics = topicHits.values().stream().filter(v -> v > 0).count();
        if (activeTopics > 0) {
            sb.append("   Primary discourse themes: ");
            topicHits.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(3)
                    .forEach(e -> sb.append(e.getKey()).append(", "));
            // Remove trailing ", "
            if (sb.toString().endsWith(", "))
                sb.setLength(sb.length() - 2);
            sb.append(".\n");
        } else {
            sb.append("   No recurring academic/professional themes detected.\n");
        }

        return sb.toString().trim();
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}

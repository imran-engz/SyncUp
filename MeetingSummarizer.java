import java.util.*;

/**
 * Produces a meeting-oriented summary — extracts action items,
 * decisions made, deadlines, and attendees from the conversation.
 * Ideal for post-meeting recap in professional group chats.
 */
public class MeetingSummarizer implements Summarizer {

    // Patterns that signal a decision was made
    private static final List<String> DECISION_SIGNALS = Arrays.asList(
            "decided", "agreed", "confirmed", "approved", "rejected",
            "we will", "we'll", "let's", "lets", "going to", "plan to",
            "resolved", "settled on", "conclusion"
    );

    // Patterns that signal an action item / task
    private static final List<String> ACTION_SIGNALS = Arrays.asList(
            "will do", "i'll", "i will", "need to", "must", "should",
            "has to", "please", "kindly", "action:", "task:", "todo:",
            "submit", "send", "prepare", "review", "fix", "update",
            "complete", "finish", "handle", "arrange", "make sure"
    );

    // Patterns that signal a deadline
    private static final List<String> DEADLINE_SIGNALS = Arrays.asList(
            "by tomorrow", "by monday", "by tuesday", "by wednesday",
            "by thursday", "by friday", "by saturday", "by sunday",
            "by next week", "by end of day", "by eod", "by tonight",
            "deadline", "due date", "due on", "due by", "submit by",
            "no later than", "before"
    );

    @Override
    public String summarize(List<String> messages) {
        if (messages == null || messages.isEmpty())
            return "No messages to summarize.";

        Set<String> attendees  = new LinkedHashSet<>();
        List<String> decisions = new ArrayList<>();
        List<String> actions   = new ArrayList<>();
        List<String> deadlines = new ArrayList<>();

        for (String msg : messages) {
            // Extract sender/attendee
            if (msg.contains(":")) {
                attendees.add(msg.substring(0, msg.indexOf(":")).trim());
            }

            String lower = msg.toLowerCase();
            String body  = msg.contains(":") ? msg.substring(msg.indexOf(":") + 1).trim() : msg;
            String snip  = truncate(body, 90);

            for (String signal : DECISION_SIGNALS) {
                if (lower.contains(signal)) { decisions.add("  • " + snip); break; }
            }
            for (String signal : ACTION_SIGNALS) {
                if (lower.contains(signal)) { actions.add("  • " + snip); break; }
            }
            for (String signal : DEADLINE_SIGNALS) {
                if (lower.contains(signal)) { deadlines.add("  • " + snip); break; }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📅 MEETING SUMMARY\n");
        sb.append("═══════════════════════════════════════\n\n");

        sb.append("👥 ATTENDEES (").append(attendees.size()).append(")\n");
        attendees.forEach(a -> sb.append("   • ").append(a).append("\n"));

        sb.append("\n✅ DECISIONS / AGREEMENTS (").append(decisions.size()).append(")\n");
        if (decisions.isEmpty()) sb.append("  (none detected)\n");
        else decisions.stream().limit(5).forEach(sb::append);

        sb.append("\n📌 ACTION ITEMS (").append(actions.size()).append(")\n");
        if (actions.isEmpty()) sb.append("  (none detected)\n");
        else actions.stream().limit(6).forEach(d -> sb.append(d).append("\n"));

        sb.append("\n⏰ DEADLINES / DUE DATES (").append(deadlines.size()).append(")\n");
        if (deadlines.isEmpty()) sb.append("  (none detected)\n");
        else deadlines.stream().limit(4).forEach(d -> sb.append(d).append("\n"));

        sb.append("\n📊 STATS: ").append(messages.size())
                .append(" total message(s) reviewed.\n");

        return sb.toString().trim();
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}

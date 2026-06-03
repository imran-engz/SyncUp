import java.util.List;

/**
 * Produces a concise, keyword-driven summary of a conversation.
 * Best for quick overviews when the user wants the gist at a glance.
 */
public class BriefSummarizer implements Summarizer {

    @Override
    public String summarize(List<String> messages) {
        if (messages == null || messages.isEmpty())
            return "No messages to summarize.";

        boolean hasUrgent   = false;
        boolean hasDeadline = false;
        boolean hasExam     = false;
        boolean hasProject  = false;
        boolean hasMeeting  = false;
        boolean hasTask     = false;

        int questionCount = 0;
        String firstSender = "";

        for (String msg : messages) {
            String lower = msg.toLowerCase();
            if (lower.contains("urgent"))         hasUrgent   = true;
            if (lower.contains("deadline"))       hasDeadline = true;
            if (lower.contains("exam"))           hasExam     = true;
            if (lower.contains("project"))        hasProject  = true;
            if (lower.contains("meeting"))        hasMeeting  = true;
            if (lower.contains("task") || lower.contains("todo") || lower.contains("to-do"))
                                                  hasTask     = true;
            if (msg.contains("?"))                questionCount++;

            // Capture first sender
            if (firstSender.isEmpty() && msg.contains(":")) {
                firstSender = msg.substring(0, msg.indexOf(":")).trim();
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📋 BRIEF SUMMARY\n");
        sb.append("═══════════════════════════════\n");
        sb.append("Messages reviewed : ").append(messages.size()).append("\n");
        if (!firstSender.isEmpty())
            sb.append("Started by        : ").append(firstSender).append("\n");
        sb.append("Questions asked   : ").append(questionCount).append("\n\n");

        sb.append("Key Topics Detected:\n");
        boolean anyTopic = false;
        if (hasUrgent)   { sb.append("  🔴 URGENT content flagged\n");          anyTopic = true; }
        if (hasDeadline) { sb.append("  ⏰ Deadline mentioned\n");               anyTopic = true; }
        if (hasExam)     { sb.append("  📝 Exam discussed\n");                   anyTopic = true; }
        if (hasProject)  { sb.append("  💼 Project discussed\n");                anyTopic = true; }
        if (hasMeeting)  { sb.append("  📅 Meeting scheduled/discussed\n");      anyTopic = true; }
        if (hasTask)     { sb.append("  ✅ Tasks / to-dos mentioned\n");         anyTopic = true; }
        if (!anyTopic)   sb.append("  (No critical topics detected)\n");

        return sb.toString().trim();
    }
}

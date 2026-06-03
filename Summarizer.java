import java.util.List;

/**
 * Strategy interface for chat summarisation.
 * Different implementations produce different summary styles.
 * Implementations: BriefSummarizer, AcademicSummarizer, MeetingSummarizer
 */
public interface Summarizer {
    String summarize(List<String> messages);
}

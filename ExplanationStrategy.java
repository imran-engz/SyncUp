/**
 * Strategy interface for the "Explain Like I'm 5" (ELI5) feature.
 * Different implementations simplify text in different ways.
 * Implementations: SimpleExplanation, BulletPointExplanation, ShortSummaryExplanation
 */
public interface ExplanationStrategy {
    /**
     * Transforms the given text into a simplified form.
     * @param text the original message text
     * @return a simplified version
     */
    String explain(String text);
}

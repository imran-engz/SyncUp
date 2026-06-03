import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simplifies text by replacing complex/formal words with simple everyday equivalents.
 * Uses a large word-replacement dictionary.
 */
public class SimpleExplanation implements ExplanationStrategy {

    private static final Map<String, String> REPLACEMENTS = new LinkedHashMap<>();

    static {
        // Single-word replacements
        REPLACEMENTS.put("utilize",         "use");
        REPLACEMENTS.put("implementation",  "version");
        REPLACEMENTS.put("furthermore",     "also");
        REPLACEMENTS.put("subsequently",    "then");
        REPLACEMENTS.put("nevertheless",    "but");
        REPLACEMENTS.put("commence",        "start");
        REPLACEMENTS.put("terminate",       "end");
        REPLACEMENTS.put("endeavor",        "try");
        REPLACEMENTS.put("sufficient",      "enough");
        REPLACEMENTS.put("require",         "need");
        REPLACEMENTS.put("obtain",          "get");
        REPLACEMENTS.put("demonstrate",     "show");
        REPLACEMENTS.put("indicate",        "show");
        REPLACEMENTS.put("approximately",   "about");
        REPLACEMENTS.put("assistance",      "help");
        REPLACEMENTS.put("regarding",       "about");
        REPLACEMENTS.put("numerous",        "many");
        REPLACEMENTS.put("additional",      "more");
        REPLACEMENTS.put("initial",         "first");
        REPLACEMENTS.put("primary",         "main");
        REPLACEMENTS.put("facilitate",      "help");
        REPLACEMENTS.put("proliferate",     "spread");
        REPLACEMENTS.put("mitigate",        "reduce");
        REPLACEMENTS.put("aggregate",       "combine");
        REPLACEMENTS.put("prioritize",      "focus on");
        REPLACEMENTS.put("elucidate",       "explain");
        REPLACEMENTS.put("ascertain",       "find out");
        REPLACEMENTS.put("ameliorate",      "improve");
        REPLACEMENTS.put("expedite",        "speed up");
        REPLACEMENTS.put("consolidate",     "combine");
        REPLACEMENTS.put("consequently",    "so");
        REPLACEMENTS.put("therefore",       "so");
        REPLACEMENTS.put("however",         "but");
        REPLACEMENTS.put("notwithstanding", "despite");
        // Phrases (put before single words to match greedily)
        REPLACEMENTS.put("prior to",               "before");
        REPLACEMENTS.put("in order to",            "to");
        REPLACEMENTS.put("due to the fact that",   "because");
        REPLACEMENTS.put("at this point in time",  "now");
        REPLACEMENTS.put("in the event that",      "if");
        REPLACEMENTS.put("for the purpose of",     "to");
        REPLACEMENTS.put("in spite of",            "despite");
        REPLACEMENTS.put("with regard to",         "about");
        REPLACEMENTS.put("a large number of",      "many");
        REPLACEMENTS.put("in the near future",     "soon");
        REPLACEMENTS.put("on a regular basis",     "regularly");
        REPLACEMENTS.put("in light of the fact",   "because");
    }

    @Override
    public String explain(String text) {
        if (text == null || text.isEmpty()) return text;
        String result = text;
        // Apply phrase replacements first (they are longer and more specific)
        for (Map.Entry<String, String> entry : REPLACEMENTS.entrySet()) {
            result = result.replaceAll("(?i)" + escapeRegex(entry.getKey()), entry.getValue());
        }
        return "💬 Simple Version:\n" + result;
    }

    private String escapeRegex(String s) {
        // Escape special regex chars in replacement keys that have spaces/punctuation
        return s.replace(".", "\\.").replace("(", "\\(").replace(")", "\\)");
    }
}

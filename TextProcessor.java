import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Simple Natural Language Processing (NLP) helper.
 *
 * Pipeline: lower-case -> tokenize -> remove stop words -> map synonyms -> stem.
 */
public class TextProcessor {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "is", "are", "was", "were", "am", "be", "been",
            "do", "does", "did", "to", "of", "in", "on", "at", "for", "with",
            "and", "or", "it", "its", "this", "that", "these", "those",
            "i", "me", "my", "you", "your", "we", "our", "us",
            "can", "could", "would", "should", "will", "shall", "please",
            "tell", "about", "what", "who", "how", "why", "when", "where", "which",
            "there", "some", "any", "so", "if", "then", "than", "as", "by", "from",
            "just", "also", "very", "too", "s", "t",
            "explain", "define", "describe", "give", "show"));

    private static final Map<String, String> SYNONYMS = new HashMap<>();

    static {
        for (String w : new String[]{"hi", "hey", "hii", "hiya", "greetings", "hello"}) {
            SYNONYMS.put(w, "hello");
        }
        for (String w : new String[]{"bye", "goodbye", "cya", "farewell"}) {
            SYNONYMS.put(w, "bye");
        }
        for (String w : new String[]{"thanks", "thank", "thx", "thankyou"}) {
            SYNONYMS.put(w, "thank");
        }
        for (String w : new String[]{"funny", "joke", "jokes", "laugh"}) {
            SYNONYMS.put(w, "joke");
        }
    }

    private TextProcessor() {
    }

    /** Converts text into a list of cleaned, stemmed keywords. */
    public static List<String> tokenize(String text) {
        List<String> raw = new ArrayList<>();
        if (text == null) {
            return raw;
        }
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
        for (String word : cleaned.split("\\s+")) {
            if (!word.isEmpty()) {
                raw.add(word);
            }
        }

        List<String> kept = new ArrayList<>();
        for (String word : raw) {
            if (!STOP_WORDS.contains(word)) {
                kept.add(word);
            }
        }
        // Messages such as "how are you" contain only stop words; keep them as they are.
        if (kept.isEmpty()) {
            kept = raw;
        }

        List<String> result = new ArrayList<>();
        for (String word : kept) {
            result.add(stem(SYNONYMS.getOrDefault(word, word)));
        }
        return result;
    }

    /** A small suffix-stripping stemmer (e.g. "compiling" and "compiled" -> "compil"). */
    static String stem(String word) {
        String w = word;
        if (w.length() <= 3) {
            return w;
        }
        if (w.endsWith("sses")) {
            w = w.substring(0, w.length() - 2);
        } else if (w.endsWith("ies") && w.length() > 4) {
            w = w.substring(0, w.length() - 3) + "y";
        } else if (w.endsWith("ing") && w.length() > 5) {
            w = undouble(w.substring(0, w.length() - 3));
        } else if (w.endsWith("ed") && w.length() > 4) {
            w = undouble(w.substring(0, w.length() - 2));
        } else if (w.endsWith("s") && !w.endsWith("ss")) {
            w = w.substring(0, w.length() - 1);
        }
        if (w.length() > 3 && w.endsWith("e")) {
            w = w.substring(0, w.length() - 1);
        }
        return w;
    }

    /** "runn" -> "run", "programm" -> "program" (but keeps "ll", "ss", "zz"). */
    private static String undouble(String w) {
        int n = w.length();
        if (n >= 2 && w.charAt(n - 1) == w.charAt(n - 2) && "lsz".indexOf(w.charAt(n - 1)) < 0) {
            return w.substring(0, n - 1);
        }
        return w;
    }
}

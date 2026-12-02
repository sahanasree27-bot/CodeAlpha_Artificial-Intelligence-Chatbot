import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One topic the chatbot knows about: several example questions and one answer.
 */
public class FAQEntry {

    private final List<String> questions = new ArrayList<>();
    private final String answer;

    // Filled in by ChatbotEngine when the model is (re)built.
    Map<String, Double> weights = new HashMap<>();
    double norm = 0;

    public FAQEntry(String answer, List<String> questions) {
        this.answer = answer;
        this.questions.addAll(questions);
    }

    public List<String> getQuestions() {
        return questions;
    }

    public String getAnswer() {
        return answer;
    }
}

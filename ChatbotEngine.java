import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The "brain" of the chatbot.
 *
 * It is a retrieval-based bot: every stored question is converted to keywords (NLP),
 * weighted with TF-IDF, and the user's message is compared against all of them using
 * cosine similarity plus keyword coverage. The best matching topic's answer is returned.
 *
 * The bot can also be trained at run time with:   teach: question => answer
 */
public class ChatbotEngine {

    /** At or above this score the bot answers directly. */
    private static final double CONFIDENT = 0.50;
    /** Between MAYBE and CONFIDENT the bot asks "Did you mean ...?". */
    private static final double MAYBE = 0.25;

    private static final Pattern TEACH = Pattern.compile(
            "^teach\\s*:\\s*(.+?)\\s*=>\\s*(.+)$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern MY_NAME = Pattern.compile(
            "\\bmy name is\\s+([A-Za-z]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ASK_NAME = Pattern.compile(
            "^(what('s| is) my name|who am i)\\s*[?!.]*\\s*$", Pattern.CASE_INSENSITIVE);

    private final List<FAQEntry> entries = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();
    private double maxIdf = 1.0;
    private boolean dirty = true;
    private String userName = null;

    public ChatbotEngine() {
        loadKnowledge();
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    public String getWelcomeMessage() {
        return "Hello! I'm CodeBot, a Java FAQ assistant.\n"
                + "Ask me about Java, OOP, exceptions, collections, NLP and more.\n"
                + "Type 'help' to see what I can do.";
    }

    /** Returns the chatbot's reply to a user message. */
    public String reply(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "Please type a question and I'll do my best to answer it.";
        }
        String message = input.trim();

        // 1. Training command
        Matcher teach = TEACH.matcher(message);
        if (teach.matches()) {
            train(teach.group(1).trim(), teach.group(2).trim());
            return "Thanks! I learned a new answer. Try asking: \"" + teach.group(1).trim() + "\"";
        }

        // 2. Remember / recall the user's name
        Matcher nameMatcher = MY_NAME.matcher(message);
        if (nameMatcher.find()) {
            String n = nameMatcher.group(1);
            userName = n.substring(0, 1).toUpperCase() + n.substring(1).toLowerCase();
            return "Nice to meet you, " + userName + "! How can I help you today?";
        }
        if (ASK_NAME.matcher(message).matches()) {
            return userName == null
                    ? "I don't know your name yet. Tell me by typing: my name is <your name>"
                    : "Your name is " + userName + ".";
        }

        // 3. Find the best matching topic
        FAQEntry best = null;
        double bestScore = 0;
        List<String> queryTokens = TextProcessor.tokenize(message);
        for (FAQEntry entry : entriesWithModel()) {
            double score = score(queryTokens, entry);
            if (score > bestScore) {
                bestScore = score;
                best = entry;
            }
        }

        if (best != null && bestScore >= CONFIDENT) {
            return fillPlaceholders(best.getAnswer());
        }
        if (best != null && bestScore >= MAYBE) {
            return "I'm not completely sure. Did you mean: \"" + best.getQuestions().get(0) + "\"?";
        }
        return "Sorry, I don't know the answer to that yet.\n"
                + "Try asking about Java, OOP, exceptions or NLP, type 'help', "
                + "or teach me with:  teach: your question => the answer";
    }

    /** Adds a new question/answer pair to the chatbot's knowledge (in memory). */
    public void train(String question, String answer) {
        add(answer, question);
    }

    // ------------------------------------------------------------------
    // Matching
    // ------------------------------------------------------------------

    private List<FAQEntry> entriesWithModel() {
        if (dirty) {
            rebuildModel();
        }
        return entries;
    }

    /** Computes TF-IDF weights for every stored topic. */
    private void rebuildModel() {
        int n = entries.size();
        Map<String, Integer> docFreq = new HashMap<>();
        List<Map<String, Integer>> termFreqs = new ArrayList<>();

        for (FAQEntry entry : entries) {
            Map<String, Integer> tf = new HashMap<>();
            for (String q : entry.getQuestions()) {
                for (String token : TextProcessor.tokenize(q)) {
                    tf.merge(token, 1, Integer::sum);
                }
            }
            termFreqs.add(tf);
            for (String term : tf.keySet()) {
                docFreq.merge(term, 1, Integer::sum);
            }
        }

        idf.clear();
        for (Map.Entry<String, Integer> e : docFreq.entrySet()) {
            idf.put(e.getKey(), Math.log((n + 1.0) / (e.getValue() + 1.0)) + 1.0);
        }
        maxIdf = Math.log(n + 1.0) + 1.0;

        for (int i = 0; i < n; i++) {
            FAQEntry entry = entries.get(i);
            entry.weights = new HashMap<>();
            double sumSquares = 0;
            for (Map.Entry<String, Integer> t : termFreqs.get(i).entrySet()) {
                double w = (1.0 + Math.log(t.getValue())) * idf.get(t.getKey());
                entry.weights.put(t.getKey(), w);
                sumSquares += w * w;
            }
            entry.norm = Math.sqrt(sumSquares);
        }
        dirty = false;
    }

    /** Score = 40% cosine similarity + 60% weighted coverage of the user's keywords. */
    private double score(List<String> queryTokens, FAQEntry entry) {
        if (queryTokens.isEmpty() || entry.norm == 0) {
            return 0;
        }
        Map<String, Integer> queryTf = new HashMap<>();
        for (String token : queryTokens) {
            queryTf.merge(token, 1, Integer::sum);
        }

        double dot = 0;
        double queryNormSq = 0;
        double totalWeight = 0;
        double matchedWeight = 0;
        for (Map.Entry<String, Integer> q : queryTf.entrySet()) {
            double qw = (1.0 + Math.log(q.getValue())) * idf.getOrDefault(q.getKey(), maxIdf);
            queryNormSq += qw * qw;
            totalWeight += qw;
            Double ew = entry.weights.get(q.getKey());
            if (ew != null) {
                dot += qw * ew;
                matchedWeight += qw;
            }
        }
        double cosine = dot / (Math.sqrt(queryNormSq) * entry.norm);
        double coverage = matchedWeight / totalWeight;
        return 0.4 * cosine + 0.6 * coverage;
    }

    private String fillPlaceholders(String answer) {
        return answer
                .replace("{TIME}", LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a")))
                .replace("{DATE}", LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")))
                .replace("{NAME}", userName == null ? "" : ", " + userName);
    }

    // ------------------------------------------------------------------
    // Knowledge base (the "training data")
    // ------------------------------------------------------------------

    private void add(String answer, String... questions) {
        entries.add(new FAQEntry(answer, Arrays.asList(questions)));
        dirty = true;
    }

    private void loadKnowledge() {
        // ----- Small talk -----
        add("Hello{NAME}! I'm CodeBot, your Java FAQ assistant. Ask me about Java, OOP, "
                        + "exceptions or collections, or type 'help' to see what I can do.",
                "hello", "hi", "hey there", "good morning", "good afternoon", "good evening");

        add("I'm doing great, thanks for asking{NAME}! How can I help you with Java today?",
                "how are you", "how are you doing", "how is it going", "how do you do");

        add("I'm CodeBot, a Java-based chatbot built for the CodeAlpha internship. I use simple NLP "
                        + "(tokenizing, stop-word removal, stemming and TF-IDF similarity) to answer frequently asked questions.",
                "who are you", "what are you", "what is your name", "introduce yourself", "tell me about yourself");

        add("I was written in Java as part of the CodeAlpha Java Programming internship (Task 3: AI Chatbot).",
                "who made you", "who created you", "who built you", "who is your creator", "who developed you");

        add("I can answer questions about:\n"
                        + "- Java basics (JDK/JRE/JVM, data types, loops, main method, static)\n"
                        + "- OOP (class, object, inheritance, polymorphism, encapsulation, abstraction)\n"
                        + "- Exceptions, ArrayList, collections, threads, garbage collection\n"
                        + "- Swing GUI, NLP, chatbots, machine learning\n"
                        + "- Running Java in VS Code and uploading to GitHub\n"
                        + "I can also tell the time/date and a joke. Teach me new answers with:\n"
                        + "teach: your question => the answer",
                "help", "what can you do", "how can you help me", "commands", "show topics", "what can i ask you");

        add("You're welcome{NAME}! Ask me anything else about Java.",
                "thanks", "thank you", "thanks a lot", "thx");

        add("Goodbye{NAME}! Happy coding!",
                "bye", "goodbye", "see you later", "see you", "exit", "quit");

        add("The current time is {TIME}.",
                "what time is it", "current time", "tell me the time", "what is the time now");

        add("Today is {DATE}.",
                "what is the date today", "today's date", "what day is it today", "current date");

        add("Why do Java developers wear glasses? Because they don't C#!",
                "tell me a joke", "say something funny", "joke", "make me laugh");

        // ----- Java basics -----
        add("Java is a high-level, object-oriented, platform-independent programming language. "
                        + "Source code is compiled into bytecode that runs on the Java Virtual Machine (JVM), "
                        + "so the same program can run on Windows, Linux or macOS.",
                "what is java", "tell me about java", "explain java", "define java");

        add("JVM (Java Virtual Machine) runs compiled bytecode. JRE (Java Runtime Environment) = JVM + core "
                        + "libraries needed to run Java programs. JDK (Java Development Kit) = JRE + development tools "
                        + "such as the compiler (javac). You need the JDK to write and compile programs.",
                "what is jdk", "what is jre", "what is jvm", "difference between jdk jre and jvm");

        add("Save your code in a file named after the public class (for example Main.java). "
                        + "Compile it with:  javac Main.java   then run it with:  java Main",
                "how to compile a java program", "how do i run a java program", "how to run java code", "what is javac");

        add("public static void main(String[] args) is the entry point of a Java program. 'public' makes it "
                        + "visible to the JVM, 'static' lets the JVM call it without creating an object, 'void' means it "
                        + "returns nothing, and 'args' holds command-line arguments.",
                "what is the main method", "what is public static void main", "why is main static");

        add("Java has 8 primitive data types: byte, short, int, long, float, double, char and boolean. "
                        + "Everything else, such as String and arrays, is a reference type.",
                "what are data types in java", "what are primitive types", "list of java data types");

        add("Java provides for, while, do-while and the enhanced for-each loop. "
                        + "Example: for (int i = 0; i < 5; i++) { System.out.println(i); }",
                "what are loops in java", "how does a for loop work", "while loop vs for loop");

        add("String objects are immutable, so every change creates a new object. StringBuilder is mutable "
                        + "and faster when you modify text repeatedly, for example inside loops.",
                "string vs stringbuilder", "what is an immutable string", "difference between string and stringbuilder");

        add("The static keyword marks a member that belongs to the class itself rather than to any one object. "
                        + "It is shared by all instances and is accessed as ClassName.member.",
                "what is the static keyword", "what does static mean in java", "static method vs instance method");

        // ----- OOP -----
        add("Object-Oriented Programming (OOP) organises code around objects that combine data (fields) and "
                        + "behaviour (methods). Its four pillars are encapsulation, inheritance, polymorphism and abstraction.",
                "what is oop", "what is object oriented programming", "what are the four pillars of oop", "oop concepts");

        add("A class is a blueprint that defines fields and methods. An object is an instance of a class created "
                        + "with the new keyword, for example: Student s = new Student(\"Asha\", 90);",
                "what is a class", "what is an object", "difference between class and object");

        add("Encapsulation means keeping fields private and exposing them through public getters and setters, "
                        + "so an object controls how its data is read and changed.",
                "what is encapsulation", "what are getters and setters", "why use private fields");

        add("Inheritance lets a subclass reuse the fields and methods of a superclass using the extends keyword. "
                        + "Java supports single inheritance for classes.",
                "what is inheritance", "what does extends mean", "what is a subclass");

        add("Polymorphism means one interface, many forms. Method overloading (same name, different parameters) is "
                        + "compile-time polymorphism; method overriding (a subclass redefines a superclass method) is "
                        + "runtime polymorphism.",
                "what is polymorphism", "overloading vs overriding", "what is method overriding");

        add("Abstraction hides implementation details and shows only the essential features. In Java it is "
                        + "achieved with abstract classes and interfaces.",
                "what is abstraction", "what is an abstract class", "how is abstraction achieved");

        add("An interface defines a contract of methods that a class must implement, and a class can implement "
                        + "many interfaces. An abstract class can hold fields, constructors and both abstract and concrete "
                        + "methods, but a class can extend only one.",
                "interface vs abstract class", "what is an interface", "difference between interface and abstract class");

        // ----- Core library -----
        add("An exception is an event that disrupts normal program flow. Handle it with "
                        + "try { ... } catch (Exception e) { ... } finally { ... }. Use throw to raise one and throws to "
                        + "declare it. Checked exceptions must be handled or declared; unchecked ones (RuntimeException) need not be.",
                "what is an exception", "how to handle exceptions", "what is try catch", "exception handling in java");

        add("An array has a fixed size, while an ArrayList (java.util) is a resizable list that grows automatically "
                        + "and offers methods such as add(), get(), remove() and size(). Arrays can hold primitives directly; "
                        + "an ArrayList stores objects.",
                "what is an arraylist", "array vs arraylist", "difference between array and arraylist");

        add("The Java Collections Framework offers ready-made data structures: List (ArrayList, LinkedList), "
                        + "Set (HashSet, TreeSet) and Map (HashMap, TreeMap). Use a List for ordered items, a Set for unique "
                        + "items and a Map for key-value pairs.",
                "what is the collections framework", "list vs set vs map", "what is a hashmap");

        add("A thread is a lightweight path of execution. Java supports multithreading through the Thread class or "
                        + "the Runnable interface, letting a program do several tasks at the same time.",
                "what is a thread", "what is multithreading", "how to create a thread in java");

        add("Garbage collection is the JVM's automatic process of freeing memory used by objects that are no longer "
                        + "referenced, so you don't have to free memory manually.",
                "what is garbage collection", "how does java manage memory", "what is the garbage collector");

        add("Swing (javax.swing) is Java's built-in toolkit for desktop GUIs, with components such as JFrame, "
                        + "JButton, JTextField and JTextArea. JavaFX is a newer alternative. This chatbot's window is built with Swing.",
                "what is swing", "how to create a gui in java", "what is javafx", "what is jframe");

        // ----- AI / NLP -----
        add("Natural Language Processing (NLP) is a field of AI that helps computers understand human language. "
                        + "Common steps include tokenization, stop-word removal, stemming and similarity matching.",
                "what is nlp", "what is natural language processing", "what are nlp techniques");

        add("A chatbot is a program that holds a conversation with users. This one is retrieval-based: it cleans your "
                        + "message (lower-casing, tokenizing, removing stop words, stemming), finds the stored question most "
                        + "similar to it using TF-IDF cosine similarity, and returns that topic's answer.",
                "what is a chatbot", "how do chatbots work", "how does this chatbot work");

        add("Machine learning lets programs learn patterns from data instead of following only hand-written rules. "
                        + "This bot is rule and retrieval based, but you can teach it new answers with: "
                        + "teach: your question => your answer",
                "what is machine learning", "what is ai", "what is artificial intelligence");

        add("Type:  teach: your question => the answer   For example:  teach: what is javac => javac is the Java "
                        + "compiler.  I will remember it for this session.",
                "how do i teach you", "how can i train you", "can i teach you new things", "how to add a new question");

        // ----- Tools -----
        add("Install the JDK and the 'Extension Pack for Java' in VS Code, open ChatbotApp.java and click the Run "
                        + "button above main. Or use the terminal: javac *.java then java ChatbotApp",
                "how to run java in vs code", "how do i use vs code for java", "set up java in vs code");

        add("Create a repository on GitHub, click Add file > Upload files, drag in your source files and README.md, "
                        + "then click Commit changes.",
                "how to upload a project to github", "how do i create a github repository", "how to push code to github");
    }
}

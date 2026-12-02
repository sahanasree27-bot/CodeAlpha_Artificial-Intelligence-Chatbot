import java.awt.GraphicsEnvironment;
import java.util.Scanner;

import javax.swing.SwingUtilities;

/**
 * CodeAlpha - Java Programming Task 3: Artificial Intelligence Chatbot
 *
 * Run this class. It opens the chat window (GUI). If no display is available, or you
 * start it with the argument --console, it runs in the console instead.
 */
public class ChatbotApp {

    public static void main(String[] args) {
        ChatbotEngine engine = new ChatbotEngine();

        boolean console = GraphicsEnvironment.isHeadless()
                || (args.length > 0 && args[0].equalsIgnoreCase("--console"));

        if (console) {
            runConsole(engine);
        } else {
            SwingUtilities.invokeLater(() -> new ChatbotGUI(engine).setVisible(true));
        }
    }

    private static void runConsole(ChatbotEngine engine) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=====================================");
        System.out.println("      CODEBOT - JAVA FAQ CHATBOT     ");
        System.out.println("=====================================");
        System.out.println(engine.getWelcomeMessage());
        System.out.println("(type 'exit' to quit)\n");

        while (true) {
            System.out.print("You     > ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit") || input.equalsIgnoreCase("quit")) {
                System.out.println("CodeBot > " + engine.reply("bye"));
                break;
            }
            System.out.println("CodeBot > " + engine.reply(input) + "\n");
        }
        scanner.close();
    }
}

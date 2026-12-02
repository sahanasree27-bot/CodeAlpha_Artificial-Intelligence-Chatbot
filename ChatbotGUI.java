import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Swing window for the chatbot: chat history, a text box and Send / Clear buttons.
 */
@SuppressWarnings({"serial", "this-escape"})
public class ChatbotGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ChatbotEngine engine;
    private final JTextPane chatPane = new JTextPane();
    private final JTextField inputField = new JTextField();
    private final JButton sendButton = new JButton("Send");
    private final JButton clearButton = new JButton("Clear");
    private final transient StyledDocument doc = chatPane.getStyledDocument();

    private transient Style userNameStyle;
    private transient Style userTextStyle;
    private transient Style botNameStyle;
    private transient Style botTextStyle;

    public ChatbotGUI(ChatbotEngine engine) {
        super("CodeBot - Java FAQ Chatbot");
        this.engine = engine;
        buildStyles();
        buildLayout();
        appendMessage("CodeBot", engine.getWelcomeMessage(), false);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(560, 640);
        setMinimumSize(new Dimension(420, 400));
        setLocationRelativeTo(null);
        inputField.requestFocusInWindow();
    }

    private void buildStyles() {
        userNameStyle = chatPane.addStyle("userName", null);
        StyleConstants.setFontFamily(userNameStyle, "SansSerif");
        StyleConstants.setFontSize(userNameStyle, 11);
        StyleConstants.setBold(userNameStyle, true);
        StyleConstants.setForeground(userNameStyle, new Color(0x1565C0));

        userTextStyle = chatPane.addStyle("userText", null);
        StyleConstants.setFontFamily(userTextStyle, "SansSerif");
        StyleConstants.setFontSize(userTextStyle, 14);
        StyleConstants.setForeground(userTextStyle, new Color(0x212121));

        botNameStyle = chatPane.addStyle("botName", null);
        StyleConstants.setFontFamily(botNameStyle, "SansSerif");
        StyleConstants.setFontSize(botNameStyle, 11);
        StyleConstants.setBold(botNameStyle, true);
        StyleConstants.setForeground(botNameStyle, new Color(0x2E7D32));

        botTextStyle = chatPane.addStyle("botText", null);
        StyleConstants.setFontFamily(botTextStyle, "SansSerif");
        StyleConstants.setFontSize(botTextStyle, 14);
        StyleConstants.setForeground(botTextStyle, new Color(0x212121));
    }

    private void buildLayout() {
        JLabel title = new JLabel("CodeBot  -  ask me about Java, OOP and NLP");
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setForeground(Color.WHITE);
        title.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(0x1565C0));
        header.add(title, BorderLayout.CENTER);

        chatPane.setEditable(false);
        chatPane.setBackground(new Color(0xF5F7FA));
        chatPane.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(chatPane);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        inputField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xBDBDBD)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        inputField.addActionListener(e -> sendMessage());
        sendButton.addActionListener(e -> sendMessage());
        clearButton.addActionListener(e -> clearChat());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(sendButton);
        buttons.add(clearButton);

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        inputField.setText("");
        appendMessage("You", text, true);

        String reply = engine.reply(text);
        // Short delay so the answer feels like a conversation.
        Timer timer = new Timer(400, e -> appendMessage("CodeBot", reply, false));
        timer.setRepeats(false);
        timer.start();
    }

    private void clearChat() {
        chatPane.setText("");
        appendMessage("CodeBot", engine.getWelcomeMessage(), false);
        inputField.requestFocusInWindow();
    }

    private void appendMessage(String sender, String text, boolean fromUser) {
        try {
            int start = doc.getLength();
            doc.insertString(doc.getLength(), sender + "\n", fromUser ? userNameStyle : botNameStyle);
            doc.insertString(doc.getLength(), text + "\n\n", fromUser ? userTextStyle : botTextStyle);

            SimpleAttributeSet alignment = new SimpleAttributeSet();
            StyleConstants.setAlignment(alignment,
                    fromUser ? StyleConstants.ALIGN_RIGHT : StyleConstants.ALIGN_LEFT);
            doc.setParagraphAttributes(start, doc.getLength() - start, alignment, false);
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException ex) {
            // Cannot happen: we only insert at the end of the document.
        }
    }
}

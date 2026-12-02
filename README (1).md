# CodeAlpha_AIChatbot

Java Programming Internship – **Task 3: Artificial Intelligence Chatbot** (CodeAlpha)

**CodeBot** is a Java-based chatbot with a Swing GUI. It uses Natural Language Processing (NLP) techniques to understand questions and answers frequently asked questions about Java, OOP and NLP.

## Features
- **NLP pipeline:** lower-casing, tokenization, stop-word removal, synonym mapping and stemming
- **Retrieval-based answers:** TF-IDF weighting + cosine similarity + keyword coverage to find the best matching answer
- **FAQ knowledge base:** 37 built-in topics (Java basics, OOP, exceptions, collections, threads, Swing, NLP, VS Code, GitHub) plus small talk, time, date and jokes
- **Trainable:** teach it new answers while it runs with `teach: question => answer`
- **Remembers your name:** type `my name is Asha`
- **Handles unknown questions** politely and suggests "Did you mean...?" when it is unsure
- **GUI (Swing)** for real-time chat, with an automatic **console mode** fallback

## Project Structure
```
CodeAlpha_AIChatbot/
├── ChatbotApp.java      # Main class – starts the GUI (or console mode)
├── ChatbotGUI.java      # Swing chat window
├── ChatbotEngine.java   # Chatbot brain: knowledge base, matching, training
├── TextProcessor.java   # NLP helper: tokenize, stop words, stemming
├── FAQEntry.java        # One topic (example questions + answer)
└── README.md
```

## How to Run
Requires JDK 14+ (tested with JDK 21).

```bash
javac *.java
java ChatbotApp
```

In VS Code: open `ChatbotApp.java` and click **Run** above `main`.

To use the console instead of the GUI:
```bash
java ChatbotApp --console
```

## Example Questions
```
what is java
difference between JDK and JRE
what is polymorphism
how to handle exceptions
array vs arraylist
what is nlp
how do chatbots work
what time is it
tell me a joke
```

## Training the Bot
```
teach: what is javac => javac is the Java compiler.
what is javac
```
New answers are kept in memory for the current session.

## How It Works
1. The message is cleaned and split into keywords (stop words such as *the, is, what* are removed; words are stemmed so *compiling* and *compile* match).
2. Each stored question is converted to a TF-IDF keyword vector.
3. The message is compared with every topic using cosine similarity and keyword coverage.
4. A confident match returns its answer, a weak match asks "Did you mean...?", and no match shows a help message.

## Sample Conversation
```
You     > what is polymorphism
CodeBot > Polymorphism means one interface, many forms. Method overloading ...

You     > my name is Asha
CodeBot > Nice to meet you, Asha! How can I help you today?

You     > what is python
CodeBot > Sorry, I don't know the answer to that yet. ...
```

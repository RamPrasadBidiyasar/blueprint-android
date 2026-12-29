package com.blueprint.data;

import com.blueprint.model.Card;
import com.blueprint.model.Topic;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses a deck file. Format:
 * <pre>
 * @topic Title
 * @about One line description
 *
 * ID: unique-card-id
 * Q: The question on one line
 * A: One answer line (repeat A: for each line; **bold** is allowed)
 * </pre>
 * Cards are separated by blank lines. Bad input throws with the line number so a content mistake
 * fails the unit tests instead of showing up on a phone.
 */
public final class DeckParser {
    private DeckParser() {}

    public static Topic parse(String text, int topicIndex) {
        String title = null;
        String about = "";
        List<Card> cards = new ArrayList<>();

        String id = null;
        String question = null;
        List<String> answer = new ArrayList<>();
        int cardStart = 0;

        String[] lines = text.split("\r?\n", -1);
        for (int i = 0; i <= lines.length; i++) {
            String line = i < lines.length ? lines[i].trim() : "";
            int no = i + 1;
            if (line.isEmpty()) {
                if (id != null || question != null || !answer.isEmpty()) {
                    cards.add(finish(id, question, answer, topicIndex, cardStart));
                    id = null;
                    question = null;
                    answer = new ArrayList<>();
                }
            } else if (line.startsWith("@topic ")) {
                title = line.substring(7).trim();
            } else if (line.startsWith("@about ")) {
                about = line.substring(7).trim();
            } else if (line.startsWith("ID:")) {
                if (id != null) throw new IllegalArgumentException("line " + no + ": ID inside a card (missing blank line?)");
                id = line.substring(3).trim();
                cardStart = no;
            } else if (line.startsWith("Q:")) {
                if (question != null) throw new IllegalArgumentException("line " + no + ": second Q in one card");
                question = line.substring(2).trim();
            } else if (line.startsWith("A:")) {
                answer.add(line.substring(2).trim());
            } else {
                throw new IllegalArgumentException("line " + no + ": unrecognised line: " + line);
            }
        }
        if (title == null || title.isEmpty()) throw new IllegalArgumentException("missing @topic");
        return new Topic(topicIndex, title, about, cards);
    }

    private static Card finish(String id, String q, List<String> a, int topic, int line) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("card at line " + line + ": missing ID");
        if (q == null || q.isEmpty()) throw new IllegalArgumentException("card " + id + ": missing Q");
        if (a.isEmpty()) throw new IllegalArgumentException("card " + id + ": missing A");
        for (String s : a) {
            if (s.isEmpty()) throw new IllegalArgumentException("card " + id + ": empty A line");
        }
        return new Card(id, topic, q, a);
    }
}

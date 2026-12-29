package com.blueprint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.blueprint.data.DeckParser;
import com.blueprint.model.Card;
import com.blueprint.model.Topic;
import com.blueprint.util.Fmt;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class DecksTest {

    @Test
    public void parsesACard() {
        String text = "@topic Demo\n@about About demo\n\nID: one\nQ: What?\nA: **Bold** start\nA: second\n\nID: two\nQ: Again?\nA: yes\n";
        Topic t = DeckParser.parse(text, 3);
        assertEquals("Demo", t.title);
        assertEquals("About demo", t.about);
        assertEquals(2, t.cards.size());
        Card c = t.cards.get(0);
        assertEquals("one", c.id);
        assertEquals(3, c.topic);
        assertEquals("What?", c.question);
        assertEquals(Arrays.asList("**Bold** start", "second"), c.answer);
    }

    @Test
    public void rejectsBadCards() {
        expectFailure("@topic T\n\nID: x\nA: a\n");                 // no Q
        expectFailure("@topic T\n\nID: x\nQ: q\n");                 // no A
        expectFailure("@topic T\n\nQ: q\nA: a\n");                  // no ID
        expectFailure("@topic T\n\nID: x\nQ: q\nA: a\nID: y\n");    // missing blank line
        expectFailure("\nID: x\nQ: q\nA: a\n");                     // no topic
        expectFailure("@topic T\n\nwhat is this\n");                // junk line
    }

    private static void expectFailure(String text) {
        try {
            DeckParser.parse(text, 0);
            fail("expected a parse error for: " + text);
        } catch (IllegalArgumentException expected) {
            // good
        }
    }

    /** Every bundled deck must parse, and the whole set must be consistent. */
    @Test
    public void bundledDecksAreValid() throws Exception {
        File dir = new File("src/main/res/raw");
        File[] files = dir.listFiles();
        assertTrue("deck folder missing: " + dir.getAbsolutePath(), files != null && files.length > 0);
        Arrays.sort(files);

        Set<String> ids = new HashSet<>();
        int total = 0;
        int topicIndex = 0;
        for (File f : files) {
            if (!f.getName().endsWith(".txt")) continue;
            String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Topic t = DeckParser.parse(text, topicIndex++);
            assertTrue(f.getName() + " needs at least 6 cards, has " + t.cards.size(), t.cards.size() >= 6);
            assertTrue(f.getName() + " needs an @about line", !t.about.isEmpty());
            for (Card c : t.cards) {
                assertTrue("duplicate card id " + c.id, ids.add(c.id));
                assertTrue(c.id + ": id must be lowercase letters, digits and dashes", c.id.matches("[a-z0-9-]+"));
                assertTrue(c.id + ": question should be a question or prompt", c.question.length() >= 10);
                assertTrue(c.id + ": answer should be 2 to 5 lines, has " + c.answer.size(),
                        c.answer.size() >= 2 && c.answer.size() <= 5);
                int chars = 0;
                for (String line : c.answer) {
                    assertTrue(c.id + ": unbalanced ** in: " + line, (line.split("\\*\\*", -1).length - 1) % 2 == 0);
                    chars += line.length();
                }
                assertTrue(c.id + ": answer is too long (" + chars + " chars)", chars <= 600);
            }
            total += t.cards.size();
        }
        assertTrue("expected 12 topics", topicIndex == 12);
        assertTrue("expected at least 80 cards, found " + total, total >= 80);
    }

    @Test
    public void formatsClock() {
        assertEquals("7:30 PM", Fmt.clock(19 * 60 + 30));
        assertEquals("12:05 AM", Fmt.clock(5));
        assertEquals("12:00 PM", Fmt.clock(12 * 60));
        assertEquals("1 card", Fmt.plural(1, "card", "cards"));
        assertEquals("0 cards", Fmt.plural(0, "card", "cards"));
    }
}

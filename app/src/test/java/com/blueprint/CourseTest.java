package com.blueprint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.blueprint.data.Course;
import com.blueprint.data.CourseParser;
import com.blueprint.data.DeckParser;
import com.blueprint.data.LessonHtml;
import com.blueprint.model.Card;
import com.blueprint.model.Lesson;
import com.blueprint.model.Lesson.Block;
import com.blueprint.model.Lesson.Question;
import com.blueprint.model.Module;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class CourseTest {
    private static final String DEMO = "@module Demo\n@about About\n\n= one | First | 5\n~ Sum\ncards: a, b\n\n"
            + "? Hook\n\n## Head\n\nText **bold**\n\n- x\n- y\n\n| a | b |\n| 1 | 2 |\n\n@flow Title\nn 0 0 N\nstep n | Say\n@end\n\n"
            + "@try ring\n\nQ: Why?\n- no :: bad\n+ yes :: good\n";

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    static List<Module> modules() throws Exception {
        List<Module> out = new ArrayList<>();
        for (int i = 0; i < Course.MODULES; i++) {
            out.add(CourseParser.parse(read(new File(String.format("src/main/assets/course/m%02d.txt", i + 1))), i));
        }
        return out;
    }

    static Map<String, Card> cards() throws Exception {
        Map<String, Card> out = new HashMap<>();
        for (File f : new File("src/main/res/raw").listFiles()) {
            for (Card c : DeckParser.parse(read(f), 0).cards) out.put(c.id, c);
        }
        return out;
    }

    @Test
    public void parsesALesson() {
        Module m = CourseParser.parse(DEMO, 1);
        assertEquals("Demo", m.title);
        Lesson l = m.lessons.get(0);
        assertEquals("2.1", l.number());
        assertEquals("Sum", l.summary);
        assertEquals(Arrays.asList("a", "b"), l.cardIds);
        List<Block.Kind> kinds = new ArrayList<>();
        for (Block b : l.blocks) kinds.add(b.kind);
        assertEquals(Arrays.asList(Block.Kind.HOOK, Block.Kind.HEADING, Block.Kind.TEXT, Block.Kind.BULLETS,
                Block.Kind.TABLE, Block.Kind.FLOW, Block.Kind.TRY), kinds);
        Question q = l.questions.get(0);
        assertEquals(1, q.correct);
        assertEquals("good", q.why.get(1));
    }

    @Test
    public void rejectsBadLessons() {
        expectFailure(DEMO.replace("@end\n", ""));
        expectFailure(DEMO.replace("+ yes", "- yes"));
        expectFailure(DEMO.replace("yes :: good", "yes"));
        expectFailure(DEMO.replace("~ Sum\n", ""));
        expectFailure(DEMO.replace("@flow", "@flwo"));
    }

    private static void expectFailure(String text) {
        try {
            CourseParser.parse(text, 0);
            fail("expected a parse error for: " + text);
        } catch (IllegalArgumentException expected) {
            // good
        }
    }

    @Test
    public void pageEscapesTextAndAppliesMarks() {
        Lesson l = CourseParser.parse(DEMO.replace("Text **bold**", "a < b **bold** `x>y`"), 0).lessons.get(0);
        String page = LessonHtml.lesson(l, Collections.<Card>emptyList(), false, false);
        assertTrue(page.contains("a &lt; b <b>bold</b> <code>x&gt;y</code>"));
    }

    /** Every lesson is complete, and every interview question is attached to exactly one lesson. */
    @Test
    public void bundledCourseIsValid() throws Exception {
        Map<String, Card> cards = cards();
        Set<String> unused = new HashSet<>(cards.keySet());
        Set<String> ids = new HashSet<>();
        String simulators = read(new File("src/main/assets/reader/try.js"));
        for (Module m : modules()) {
            assertTrue(m.title + ": needs an @about line", !m.about.isEmpty());
            for (Lesson l : m.lessons) {
                assertTrue("duplicate lesson id " + l.id, ids.add(l.id));
                assertTrue(l.id + ": id must be lowercase letters, digits and dashes", l.id.matches("[a-z0-9-]+"));
                assertEquals(l.id + ": should open with a problem", Block.Kind.HOOK, l.blocks.get(0).kind);
                assertTrue(l.id + ": needs at least two check questions", l.questions.size() >= 2);
                boolean figure = false;
                boolean say = false;
                for (Block b : l.blocks) {
                    figure |= b.kind.ordinal() >= Block.Kind.FLOW.ordinal();
                    say |= b.kind == Block.Kind.SAY;
                    if (b.kind == Block.Kind.TRY) assertTrue(l.id + ": no simulator " + b.arg, simulators.contains("function " + b.arg + "("));
                    if (b.kind == Block.Kind.TABLE) checkTable(l, b);
                    for (String s : b.lines) assertTrue(l.id + ": unbalanced ** in: " + s, s.split("\\*\\*", -1).length % 2 == 1);
                }
                assertTrue(l.id + ": needs a figure", figure);
                assertTrue(l.id + ": needs a line to say in the interview", say);
                for (String c : l.cardIds) assertTrue(l.id + ": unknown or reused card " + c, unused.remove(c));
            }
        }
        assertEquals("interview questions not linked to a lesson", Collections.emptySet(), unused);
    }

    private static void checkTable(Lesson l, Block b) {
        int columns = b.lines.get(0).replaceFirst("\\|$", "").split("\\|").length;
        for (String row : b.lines) {
            assertEquals(l.id + ": uneven table row: " + row, columns, row.replaceFirst("\\|$", "").split("\\|").length);
        }
    }
}

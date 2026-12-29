package com.blueprint.data;

import com.blueprint.model.Card;
import com.blueprint.model.Lesson;
import com.blueprint.model.Lesson.Block;
import com.blueprint.model.Lesson.Question;
import java.util.List;

/** Turns a lesson, or a quick check, into the page shown by the reader. Figures are drawn by reader.js. */
public final class LessonHtml {
    private LessonHtml() {}

    public static String lesson(Lesson l, List<Card> cards, boolean done, boolean dark) {
        StringBuilder b = open(dark);
        b.append("<header><p class=\"cap\">Lesson ").append(l.number()).append(" · ").append(l.minutes).append(" min</p><h1>")
                .append(inline(l.title)).append("</h1></header>");
        for (Block block : l.blocks) block(b, block);
        if (!l.questions.isEmpty()) {
            b.append("<h2>Quick check</h2><p class=\"hint\">Pick an answer. A wrong one brings this lesson back tomorrow.</p>");
            for (Question q : l.questions) question(b, q, l, false);
        }
        if (!cards.isEmpty()) {
            b.append("<h2>How they ask it</h2><p class=\"hint\">Answer out loud first, then tap to compare.</p>");
            for (Card c : cards) {
                b.append("<details><summary>").append(inline(c.question)).append("</summary><div>");
                for (String a : c.answer) b.append("<p>").append(inline(a)).append("</p>");
                b.append("</div></details>");
            }
        }
        b.append("<button class=\"go\" id=\"done\">").append(done ? "Done again" : "Mark as done").append("</button>");
        if (done) b.append("<button class=\"quiet\" id=\"undo\">Mark as not read</button>");
        return close(b);
    }

    /** One question from each lesson; {@code turn} rotates which of its questions is asked. */
    public static String quickCheck(List<Lesson> lessons, long turn, boolean dark) {
        StringBuilder b = open(dark);
        b.append("<header><p class=\"cap\">").append(lessons.size()).append(lessons.size() == 1 ? " question" : " questions")
                .append("</p><h1>Quick check</h1></header>")
                .append("<p class=\"hint\">From lessons you have read. What you miss comes back tomorrow.</p>");
        for (Lesson l : lessons) question(b, l.questions.get((int) (turn % l.questions.size())), l, true);
        b.append("<button class=\"go\" id=\"done\">Finish</button>");
        return close(b);
    }

    private static StringBuilder open(boolean dark) {
        return new StringBuilder("<!DOCTYPE html><html lang=\"en\"" + (dark ? " class=\"dark\"" : "") + "><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<link rel=\"stylesheet\" href=\"reader/reader.css\"></head><body><main>");
    }

    private static String close(StringBuilder b) {
        return b.append("</main><script src=\"reader/reader.js\"></script><script src=\"reader/try.js\"></script>"
                + "<script>Reader.start()</script></body></html>").toString();
    }

    private static void block(StringBuilder b, Block k) {
        switch (k.kind) {
            case HOOK: b.append("<p class=\"hook\">").append(inline(k.lines.get(0))).append("</p>"); break;
            case HEADING: b.append("<h2>").append(inline(k.lines.get(0))).append("</h2>"); break;
            case TEXT: b.append("<p>").append(inline(k.lines.get(0))).append("</p>"); break;
            case BULLETS: list(b, "ul", k.lines); break;
            case STEPS: list(b, "ol", k.lines); break;
            case SAY: note(b, "say", "Say it in the interview", k.lines); break;
            case WATCH: note(b, "watch", "Watch out", k.lines); break;
            case TABLE: table(b, k.lines); break;
            case CODE:
                b.append("<pre>");
                for (String s : k.lines) b.append(escape(s)).append('\n');
                b.append("</pre>");
                break;
            case TRY:
                b.append("<figure class=\"try\" data-try=\"").append(escape(k.arg)).append("\"></figure>");
                break;
            default:
                b.append("<figure data-fig=\"").append(k.kind.name().toLowerCase(java.util.Locale.ROOT)).append("\"><figcaption>")
                        .append(inline(k.arg)).append("</figcaption><script type=\"text/plain\">");
                for (String s : k.lines) b.append(s.replace("</", "< /")).append('\n');
                b.append("</script></figure>");
        }
    }

    private static void list(StringBuilder b, String tag, List<String> items) {
        b.append('<').append(tag).append('>');
        for (String s : items) b.append("<li>").append(inline(s)).append("</li>");
        b.append("</").append(tag).append('>');
    }

    private static void note(StringBuilder b, String cls, String label, List<String> lines) {
        b.append("<aside class=\"").append(cls).append("\"><p class=\"cap\">").append(label).append("</p>");
        for (String s : lines) b.append("<p>").append(inline(s)).append("</p>");
        b.append("</aside>");
    }

    private static void table(StringBuilder b, List<String> rows) {
        b.append("<table>");
        for (int i = 0; i < rows.size(); i++) {
            String cell = i == 0 ? "th" : "td";
            b.append("<tr>");
            for (String c : rows.get(i).replaceFirst("\\|$", "").split("\\|")) {
                b.append('<').append(cell).append('>').append(inline(c.trim())).append("</").append(cell).append('>');
            }
            b.append("</tr>");
        }
        b.append("</table>");
    }

    private static void question(StringBuilder b, Question q, Lesson l, boolean link) {
        b.append("<section class=\"q\" data-lesson=\"").append(escape(l.id)).append("\">");
        if (link) b.append("<p class=\"cap\">").append(l.number()).append(" · ").append(inline(l.title)).append("</p>");
        b.append("<p class=\"ask\">").append(inline(q.text)).append("</p>");
        for (int i = 0; i < q.options.size(); i++) {
            b.append("<button class=\"opt\"").append(i == q.correct ? " data-right" : "").append("><span>")
                    .append(inline(q.options.get(i))).append("</span><small>").append(inline(q.why.get(i))).append("</small></button>");
        }
        if (link) b.append("<button class=\"quiet reread\" hidden>Read this lesson again</button>");
        b.append("</section>");
    }

    /** Escapes text and applies **bold** and `code`. */
    static String inline(String s) {
        return escape(s).replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>").replaceAll("`(.+?)`", "<code>$1</code>");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}

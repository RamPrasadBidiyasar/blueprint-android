package com.blueprint;

import com.blueprint.data.CourseParser;
import com.blueprint.data.LessonHtml;
import com.blueprint.model.Card;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Writes every lesson as a page for a desktop browser. Run through tools/preview.sh. */
public final class PagesPreview {
    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        Map<String, Card> cards = CourseTest.cards();
        StringBuilder index = new StringBuilder("[");
        for (int i = 0; i < 12; i++) {
            File f = new File(String.format("src/main/assets/course/m%02d.txt", i + 1));
            if (!f.exists()) continue;
            Module m = CourseParser.parse(CourseTest.read(f), i);
            for (Lesson l : m.lessons) {
                List<Card> own = new ArrayList<>();
                for (String id : l.cardIds) if (cards.containsKey(id)) own.add(cards.get(id));
                Files.write(new File(out, l.id + ".html").toPath(), LessonHtml.lesson(l, own, false, args.length > 1).getBytes(StandardCharsets.UTF_8));
                index.append(index.length() > 1 ? "," : "").append('"').append(l.id).append('"');
            }
        }
        Files.write(new File(out, "index.json").toPath(), index.append("]").toString().getBytes(StandardCharsets.UTF_8));
    }
}

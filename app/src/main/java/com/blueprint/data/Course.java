package com.blueprint.data;

import android.content.Context;
import com.blueprint.model.Lesson;
import com.blueprint.model.Module;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The whole syllabus, parsed once from assets/course. */
public final class Course {
    private Course() {}

    public static final int MODULES = 12;

    private static List<Module> modules;
    private static List<Lesson> lessons;

    public static synchronized void load(Context c) {
        if (modules != null) return;
        List<Module> m = new ArrayList<>();
        List<Lesson> all = new ArrayList<>();
        for (int i = 0; i < MODULES; i++) {
            Module module = CourseParser.parse(read(c, String.format(java.util.Locale.ROOT, "course/m%02d.txt", i + 1)), i);
            m.add(module);
            all.addAll(module.lessons);
        }
        lessons = Collections.unmodifiableList(all);
        modules = Collections.unmodifiableList(m);
    }

    public static List<Module> modules(Context c) {
        load(c);
        return modules;
    }

    /** Every lesson in learning order. */
    public static List<Lesson> lessons(Context c) {
        load(c);
        return lessons;
    }

    public static Lesson lesson(Context c, String id) {
        for (Lesson l : lessons(c)) if (l.id.equals(id)) return l;
        return null;
    }

    private static String read(Context c, String path) {
        try (InputStream in = c.getAssets().open(path)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}

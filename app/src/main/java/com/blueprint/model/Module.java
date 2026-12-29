package com.blueprint.model;

import java.util.Collections;
import java.util.List;

/** One topic of the syllabus: a run of lessons in learning order. */
public final class Module {
    public final int index;
    public final String title;
    public final String about;
    public final List<Lesson> lessons;

    public Module(int index, String title, String about, List<Lesson> lessons) {
        this.index = index;
        this.title = title;
        this.about = about;
        this.lessons = Collections.unmodifiableList(lessons);
    }
}

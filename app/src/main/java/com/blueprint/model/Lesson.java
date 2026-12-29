package com.blueprint.model;

import java.util.Collections;
import java.util.List;

/** A five-minute read: content blocks, a short check, and the interview questions it answers. */
public final class Lesson {
    public final String id;
    public final int module;
    public final int index;
    public final String title;
    public final int minutes;
    public final String summary;
    public final List<Block> blocks;
    public final List<Question> questions;
    public final List<String> cardIds;

    public Lesson(String id, int module, int index, String title, int minutes, String summary,
                  List<Block> blocks, List<Question> questions, List<String> cardIds) {
        this.id = id;
        this.module = module;
        this.index = index;
        this.title = title;
        this.minutes = minutes;
        this.summary = summary;
        this.blocks = Collections.unmodifiableList(blocks);
        this.questions = Collections.unmodifiableList(questions);
        this.cardIds = Collections.unmodifiableList(cardIds);
    }

    /** "2.3": third lesson of the second topic. */
    public String number() {
        return (module + 1) + "." + (index + 1);
    }

    /** One piece of lesson content. {@code arg} is the figure title or the simulator name. */
    public static final class Block {
        public enum Kind { HOOK, HEADING, TEXT, BULLETS, STEPS, TABLE, CODE, SAY, WATCH, FLOW, SEQ, CELLS, BARS, TRY }

        public final Kind kind;
        public final String arg;
        public final List<String> lines;

        public Block(Kind kind, String arg, List<String> lines) {
            this.kind = kind;
            this.arg = arg;
            this.lines = Collections.unmodifiableList(lines);
        }
    }

    /** A multiple-choice check. {@code why} explains each option, in the same order. */
    public static final class Question {
        public final String text;
        public final List<String> options;
        public final List<String> why;
        public final int correct;

        public Question(String text, List<String> options, List<String> why, int correct) {
            this.text = text;
            this.options = Collections.unmodifiableList(options);
            this.why = Collections.unmodifiableList(why);
            this.correct = correct;
        }
    }
}

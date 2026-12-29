package com.blueprint.data;

import com.blueprint.model.Lesson;
import com.blueprint.model.Lesson.Block;
import com.blueprint.model.Lesson.Question;
import com.blueprint.model.Module;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Parses one topic file of the course. Format:
 * <pre>
 * @module Title
 * @about One line description
 *
 * = lesson-id | Lesson title | minutes
 * ~ One line summary for the syllabus
 * cards: card-id, card-id
 *
 * ? The opening problem
 * ## Heading
 * Paragraph with **bold** and `code`
 * - bullet            1. numbered step
 * | table | row |     (first row is the header)
 * > What to say in the interview
 * ! What to watch out for
 * ``` code lines ```
 * @flow Title ... @end   (also @seq, @cells, @bars; the syntax is in assets/reader/reader.js)
 * @try name              (a simulator in assets/reader/try.js)
 *
 * Q: Check question
 * + right option :: why
 * - wrong option :: why
 * </pre>
 * Blocks are separated by blank lines. Bad input throws with the line number so a content mistake
 * fails the unit tests instead of showing up on a phone.
 */
public final class CourseParser {
    private final String[] lines;
    private final int moduleIndex;
    private int at;

    private String moduleTitle;
    private String moduleAbout = "";
    private final List<Lesson> lessons = new ArrayList<>();

    // the lesson being read
    private String[] head;
    private String summary;
    private List<Block> blocks;
    private List<Question> questions;
    private List<String> cards;

    private CourseParser(String text, int moduleIndex) {
        this.lines = text.split("\r?\n", -1);
        this.moduleIndex = moduleIndex;
    }

    public static Module parse(String text, int moduleIndex) {
        return new CourseParser(text, moduleIndex).run();
    }

    private Module run() {
        while (at < lines.length) {
            String line = lines[at].trim();
            if (line.isEmpty()) at++;
            else if (line.startsWith("@module ")) moduleTitle = rest(8);
            else if (line.startsWith("@about ")) moduleAbout = rest(7);
            else if (line.startsWith("= ")) startLesson();
            else if (head == null) throw bad("content before the first lesson");
            else readBlock(line);
        }
        finishLesson();
        if (moduleTitle == null) throw new IllegalArgumentException("missing @module");
        return new Module(moduleIndex, moduleTitle, moduleAbout, lessons);
    }

    private String rest(int skip) {
        return lines[at++].trim().substring(skip).trim();
    }

    private void startLesson() {
        finishLesson();
        String[] parts = lines[at].trim().substring(2).split("\\|");
        if (parts.length != 3) throw bad("expected '= id | title | minutes'");
        head = parts;
        summary = "";
        blocks = new ArrayList<>();
        questions = new ArrayList<>();
        cards = Collections.emptyList();
        at++;
    }

    private void finishLesson() {
        if (head == null) return;
        String id = head[0].trim();
        if (summary.isEmpty()) throw new IllegalArgumentException("lesson " + id + ": missing ~ summary");
        lessons.add(new Lesson(id, moduleIndex, lessons.size(), head[1].trim(),
                Integer.parseInt(head[2].trim()), summary, blocks, questions, cards));
        head = null;
    }

    private void readBlock(String line) {
        if (line.startsWith("~ ")) summary = rest(2);
        else if (line.startsWith("cards:")) cards = Arrays.asList(rest(6).split("\\s*,\\s*"));
        else if (line.startsWith("Q: ")) readQuestion();
        else if (line.startsWith("@try ")) blocks.add(new Block(Block.Kind.TRY, rest(5), Collections.<String>emptyList()));
        else if (line.startsWith("@")) readFigure(line);
        else if (line.equals("```")) readCode();
        else if (line.startsWith("## ")) blocks.add(one(Block.Kind.HEADING, rest(3)));
        else if (line.startsWith("? ")) blocks.add(one(Block.Kind.HOOK, rest(2)));
        else if (line.startsWith("> ")) blocks.add(new Block(Block.Kind.SAY, null, run("> ")));
        else if (line.startsWith("! ")) blocks.add(new Block(Block.Kind.WATCH, null, run("! ")));
        else if (line.startsWith("- ")) blocks.add(new Block(Block.Kind.BULLETS, null, run("- ")));
        else if (line.startsWith("| ")) blocks.add(new Block(Block.Kind.TABLE, null, run("| ")));
        else if (line.matches("\\d+\\. .*")) blocks.add(new Block(Block.Kind.STEPS, null, numbered()));
        else blocks.add(one(Block.Kind.TEXT, rest(0)));
    }

    private static Block one(Block.Kind kind, String text) {
        return new Block(kind, null, Collections.singletonList(text));
    }

    /** Consecutive lines that share a prefix, with the prefix removed. */
    private List<String> run(String prefix) {
        List<String> out = new ArrayList<>();
        while (at < lines.length && lines[at].trim().startsWith(prefix)) out.add(rest(prefix.length()));
        return out;
    }

    private List<String> numbered() {
        List<String> out = new ArrayList<>();
        while (at < lines.length && lines[at].trim().matches("\\d+\\. .*")) {
            out.add(lines[at++].trim().replaceFirst("\\d+\\. ", ""));
        }
        return out;
    }

    private void readFigure(String line) {
        int space = line.indexOf(' ');
        if (space < 0) throw bad("figure without a title");
        Block.Kind kind;
        switch (line.substring(1, space)) {
            case "flow": kind = Block.Kind.FLOW; break;
            case "seq": kind = Block.Kind.SEQ; break;
            case "cells": kind = Block.Kind.CELLS; break;
            case "bars": kind = Block.Kind.BARS; break;
            default: throw bad("unknown figure: " + line);
        }
        int start = at++;
        List<String> body = new ArrayList<>();
        while (at < lines.length && !lines[at].trim().equals("@end")) {
            if (lines[at].startsWith("= ")) break;
            if (!lines[at].trim().isEmpty()) body.add(lines[at].trim());
            at++;
        }
        if (at >= lines.length || !lines[at].trim().equals("@end")) {
            throw new IllegalArgumentException("line " + (start + 1) + ": figure without @end");
        }
        at++;
        blocks.add(new Block(kind, line.substring(space + 1).trim(), body));
    }

    private void readCode() {
        int start = at++;
        List<String> body = new ArrayList<>();
        while (at < lines.length && !lines[at].trim().equals("```")) body.add(lines[at++]);
        if (at >= lines.length) throw new IllegalArgumentException("line " + (start + 1) + ": code block without an end");
        at++;
        blocks.add(new Block(Block.Kind.CODE, null, body));
    }

    private void readQuestion() {
        String text = rest(3);
        List<String> options = new ArrayList<>();
        List<String> why = new ArrayList<>();
        int correct = -1;
        while (at < lines.length && lines[at].trim().matches("[+-] .*")) {
            String line = lines[at].trim();
            String[] parts = line.substring(2).split(" :: ");
            if (parts.length != 2) throw bad("expected 'option :: why'");
            if (line.charAt(0) == '+') {
                if (correct >= 0) throw bad("second right option");
                correct = options.size();
            }
            options.add(parts[0].trim());
            why.add(parts[1].trim());
            at++;
        }
        if (correct < 0 || options.size() < 2) throw bad("question needs one right and one wrong option");
        questions.add(new Question(text, options, why, correct));
    }

    private IllegalArgumentException bad(String message) {
        return new IllegalArgumentException("line " + (at + 1) + ": " + message);
    }
}

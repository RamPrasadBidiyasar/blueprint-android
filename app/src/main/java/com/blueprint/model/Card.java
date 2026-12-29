package com.blueprint.model;

import java.util.Collections;
import java.util.List;

/** One flashcard: a question and an answer made of a few short lines. */
public final class Card {
    public final String id;
    public final int topic;
    public final String question;
    public final List<String> answer;

    public Card(String id, int topic, String question, List<String> answer) {
        this.id = id;
        this.topic = topic;
        this.question = question;
        this.answer = Collections.unmodifiableList(answer);
    }
}

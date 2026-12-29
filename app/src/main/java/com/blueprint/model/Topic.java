package com.blueprint.model;

import java.util.Collections;
import java.util.List;

/** A deck of cards on one subject. */
public final class Topic {
    public final int index;
    public final String title;
    public final String about;
    public final List<Card> cards;

    public Topic(int index, String title, String about, List<Card> cards) {
        this.index = index;
        this.title = title;
        this.about = about;
        this.cards = Collections.unmodifiableList(cards);
    }
}

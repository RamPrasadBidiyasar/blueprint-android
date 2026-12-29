package com.blueprint.data;

import android.content.Context;
import com.blueprint.R;
import com.blueprint.model.Card;
import com.blueprint.model.Topic;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All bundled decks, parsed once. */
public final class Library {
    private Library() {}

    private static final int[] DECKS = {
            R.raw.t01_fundamentals, R.raw.t02_caching, R.raw.t03_databases, R.raw.t04_consistency,
            R.raw.t05_messaging, R.raw.t06_apis, R.raw.t07_traffic, R.raw.t08_patterns,
            R.raw.t09_operations, R.raw.t10_security, R.raw.t11_jvm, R.raw.t12_classics,
    };

    private static List<Topic> topics;
    private static List<Card> cards;
    private static Map<String, Card> byId;

    public static synchronized void load(Context context) {
        if (topics != null) return;
        List<Topic> t = new ArrayList<>();
        List<Card> all = new ArrayList<>();
        Map<String, Card> map = new HashMap<>();
        for (int i = 0; i < DECKS.length; i++) {
            Topic topic = DeckParser.parse(read(context, DECKS[i]), i);
            t.add(topic);
            for (Card c : topic.cards) {
                all.add(c);
                map.put(c.id, c);
            }
        }
        topics = Collections.unmodifiableList(t);
        cards = Collections.unmodifiableList(all);
        byId = map;
    }

    public static List<Topic> topics(Context c) {
        load(c);
        return topics;
    }

    public static List<Card> cards(Context c) {
        load(c);
        return cards;
    }

    public static Card card(Context c, String id) {
        load(c);
        return byId.get(id);
    }

    private static String read(Context context, int res) {
        try (InputStream in = context.getResources().openRawResource(res);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read deck " + res, e);
        }
    }
}

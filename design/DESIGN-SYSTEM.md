# Blueprint design system

> Version 2 (the course) keeps the colors, type and spacing below. The flashcard parts (review screen,
> rating buttons, library, week bars) are gone. Lessons and diagrams: see `COURSE-DESIGN.md`.
>
> Since 2.1 the reading font is Roboto (Android's own), not Hanken Grotesk: it is the face people
> already read on their phone. Fraunces is kept for screen titles and big numbers only.

## Dark palette

Warm charcoal, not pure black, with softened text so it does not glare. Set in `UI.paint()`, and
repeated in `reader.css` (`:root.dark`) and `values-night/colors.xml`. Keep the three in step.

| Token | Light | Dark |
|---|---|---|
| ground | `#FAF9F6` | `#171614` |
| surface | `#FFFFFF` | `#201F1C` |
| ink | `#17171A` | `#ECE8DF` |
| body | `#33333A` | `#D0CBC1` |
| muted | `#5E5E66` | `#A39D92` |
| good | `#1E7B4F` | `#74C99D` |
| bad | `#BE1E2D` | `#F28B86` |
| info | `#3B4FD8` | `#9DAAFF` |

Light, editorial and quiet. Built on the **Tech Ship It** design system (warm paper, near-black
ink, hairline rules, one green and one red), adapted from print to a phone.

The visual version is the design canvas: https://claude.ai/artifact/6KBAyKsMmtPePB6UHdRwaQ
(Home, Review question, Review answer, Library, Topic, Settings, Foundations). It is private until
you share it from its Share menu. `app/.../ui/UI.java` mirrors the values below.

This replaces the first dark-and-blue design, which looked generic.

## Principles

1. **Paper and ink.** Warm off-white ground, near-black ink. Ink is the action colour; there is no
   brand blue.
2. **Rules, not shadows.** Structure comes from a heavy 2dp rule above each section, hairlines
   between rows, and one double rule under the screen title. No shadows, gradients or glows.
3. **Serif for ideas, sans for reading, mono for labels.** Numerals, titles and questions are
   serif. Answers and interface text are sans. Labels, counts and intervals are tracked
   uppercase mono.
4. **Colour carries meaning, never decoration.** Green is learned, red is a weakness or forgotten,
   indigo appears once (Easy). Colour always travels with a word or a number.
5. **Recall, not reading.** The answer stays hidden until asked for. One thing per screen.

## Colour

| Token | Hex | Use |
|---|---|---|
| `paper` | `#FAF9F6` | Screen ground. Never pure white |
| `surface` | `#FFFFFF` | Stat tiles and rating buttons only |
| `sunken` | `#EFEDE7` | Tracks, quiet fills |
| `ink` | `#17171A` | Titles, numerals, primary button, heavy rules |
| `text` | `#33333A` | Answer and body text |
| `muted` | `#5E5E66` | Labels, captions, secondary numbers (5.4:1 on paper) |
| `rule` | `#D8D4CB` | Hairlines and tile borders |
| `rule-faint` | `#E4E1DA` | Progress track |
| `good` | `#1E7B4F` | Learned, Good rating, today's bar (5.0:1 on paper) |
| `bad` | `#BE1E2D` | Again rating, destructive action (5.9:1) |
| `info` | `#3B4FD8` | Easy rating only (6.1:1) |
| `neutral` | `#7A766D` | Learning-state marker (a mark, not text) |

Rating labels: Again `bad`, Hard `#4A4A52`, Good `good`, Easy `info`.
Card-state markers (10dp squares): new = muted outline, learning = `neutral`, review = `good`,
mastered = `ink`.

## Type

The app bundles the same faces as the canvas (SIL Open Font License, copies in `app/licenses/`).

| Role | Face | Android resource | Size |
|---|---|---|---|
| Hero numeral | Fraunces | `font/fraunces` | 120 |
| Question | Fraunces | `font/fraunces` | 36 (review), 26 (shown again above the answer) |
| Screen title | Fraunces | `font/fraunces` | 36; topic title 56 |
| Stat value | Fraunces | `font/fraunces` | 40 |
| Answer, body | Roboto | system `sans-serif` | 16, line spacing +3dp |
| Row title | Roboto 700 | system `sans-serif` | 16 |
| Label | JetBrains Mono 600 | `font/jetbrains_mono` | 12, tracking 0.12, uppercase |
| Interval, count | JetBrains Mono 600 | `font/jetbrains_mono` | 12 |

JetBrains Mono is a variable font; each weight is a `res/font` family pinned to
one `wght` value. If a face fails to load, the app falls back to the system serif, sans and mono.

## Space and shape

- 4dp grid. Side padding 24dp. Gap between tiles 12dp.
- Corners 3dp on every button, tile and chip. Markers are square.
- Primary button 56dp tall, rating button 68dp, list row 56 to 68dp, touch target at least 44dp.
- Rules: heavy 2dp ink, hairline 1dp `rule`, title underline is two 1dp ink lines 2dp apart.
- A 6dp square in front of a mono label marks a section: ink by default, green for the answer.

## Components

- **Primary button**: ink fill, paper text, 17 bold. Optional trailing mono count on the right.
- **Secondary button**: 1dp ink outline, ink text.
- **Rating button**: white, hairline, label 15 bold in its colour, interval in mono below.
- **Stat tile**: white, hairline, mono label, serif 40 value.
- **Section**: heavy rule, then a square marker and mono label, then hairline rows.
- **Row**: number or marker, title, mono subtitle, right-aligned value.
- **Tab**: mono uppercase text, active has a 2dp ink underline.
- **Switch**: ink track when on, hairline-coloured track when off.
- **Week bars**: ink bars on an ink baseline, today in green, mono weekday letters.

## Voice

Short, plain, sentence case. "14 cards", "Nothing due. Come back tomorrow.", "Show answer". No
exclamation marks, no emoji, no marketing adjectives.

## Icon

Three offset cards in ink, the front one filled with two lines of text and a small green square,
on paper. Adaptive icon background `#FAF9F6`.

## Accessibility

Text pairs on paper meet 4.5:1. Rating colours are always paired with a word and an interval. Every
icon button has a content description. Layouts use sp text and wrap.

# Blueprint

A system design course for backend interviews. A third pocket app beside
[Steady](../steady-android) (DSA tracker) and [WakeUp](../wakeup-android) (alarm).

12 topics, 66 short lessons of 5 to 8 minutes. Each lesson starts with a real problem, explains it with
diagrams you step through, says what to say in the interview, and ends with two questions. Reading a
lesson marks it as done. Missed questions come back the next day. Plain Android framework Java, built
with Maven, no AndroidX, works offline.

Version 1 was a flashcard app. It was replaced because cards test what you know but do not teach it.
A copy is in `archive/flashcards-v1.tar.gz`.

## Screenshots

| Home | Topic | Lesson | Quick check | Dark |
| --- | --- | --- | --- | --- |
| <img src="docs/screenshots/home.webp" width="170" alt="Lessons read, next lesson and syllabus"> | <img src="docs/screenshots/topic.webp" width="170" alt="Lessons of the caching topic"> | <img src="docs/screenshots/lesson.webp" width="170" alt="A lesson with a step-through diagram"> | <img src="docs/screenshots/check.webp" width="170" alt="Questions from lessons already read"> | <img src="docs/screenshots/lesson-dark.webp" width="170" alt="The same lesson in the dark theme"> |

The progress shown is sample data.

## Folder

```
research/RESEARCH.md      problem, existing tools, decisions, sources
research/TOPICS.md        the interview questions (cards) of each topic
design/COURSE-DESIGN.md    why version 2 is a course, the options, the syllabus
design/DESIGN-SYSTEM.md   colors, type, spacing, motion, components, voice
                          the design canvas (six screens + foundations):
                          https://claude.ai/artifact/6KBAyKsMmtPePB6UHdRwaQ  (private until shared)
app/                      the Android project
```

## Build

```bash
cd app
./build-apk.sh                # tests, then dist/Blueprint.apk (about 520 KB)
./build-apk.sh --install      # also installs on a phone with USB debugging
./build-apk.sh --skip-tests
```

Needs JDK 11+, Maven and the Android SDK (platform 30, build-tools 30.0.3), same as the other apps.
The signing key is created on first build in `~/.config/blueprint`. Back it up: an update can only
replace an installed copy if it is signed with the same key.

## Content research

`research/reports/Backend interview flashcard content.md` is the research behind the cards: what senior
backend interviews ask, which cards were stale (Kafka rebalance, OAuth, ZGC, virtual-thread pinning,
quorums), and what was added (Kafka durability, Cassandra, Redis, ad-tech pacing). It says plainly where
there was no real interview-frequency data. Notes are in `research/research_notes/`.

## Fonts

Lessons and lists use the phone's own font, Roboto. Fraunces and JetBrains Mono are bundled in `app/src/main/res/font`
(downloaded from the Google Fonts repository; SIL Open Font License, copies in `app/licenses/`).
If a font fails to load, the app falls back to system fonts.

## Screens

| Screen | What it does |
|---|---|
| Home | Lessons read, today's goal, finish date, one next step, the syllabus |
| Topic | Its lessons with check marks and reading time |
| Lesson | The page itself. Opens again where you stopped |
| Quick check | Up to 5 questions from lessons you have read |
| Settings | Lessons a day (1, 2, 3), theme (Auto, Light, Dark), reminder, export, reset |

## How it decides what comes next

- The next lesson is the one you were reading, or else the first unread one. Any lesson can be opened in any order.
- A finished lesson comes back as a question after 1, 3, 8, 21 and 60 days. A wrong answer sets it back to tomorrow.
- The streak counts days with a lesson or a quick check.

## Writing a lesson

Lessons are text files in `app/src/main/assets/course/`, one for each topic. The format (diagrams,
tables, questions) is described in `data/CourseParser.java`. To look at them in a browser:

```bash
cd app && tools/preview.sh    # writes target/preview
python3 -m http.server 8123   # then open http://localhost:8123/target/preview/sweep.html
```

`sweep.html` walks through every step of every diagram at phone width and lists overlaps and cut-off text.

## Code map

```
assets/course/   the 12 topic files          assets/reader/   page style, diagrams, simulators
res/raw/         150 interview questions, shown under "How they ask it"
data/            CourseParser, Course, LessonHtml, Store
sched/           LessonState, Plan, Streak   pure Java, unit tested
alarm/           daily reminder
ui/              screens and widgets
```

Tests: `CourseTest` (every lesson file), `PlanTest` (what comes next, quick check, streak), `DecksTest`.

## Status

All unit tests pass. Home, topic, lesson, finish, quick check and settings were checked on an
Android 14 emulator, also with large text. Not yet tried on a real phone.

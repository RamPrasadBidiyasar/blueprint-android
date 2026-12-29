# Blueprint 2: from flashcards to a guided course

Date: 2026-12-19. Replaces the spaced-repetition flashcards (backup: `archive/flashcards-v1.tar.gz`).

## Why
The owner used version 1 for two or three days and stopped. It asked questions about things it had never
taught, in a shuffled order, with no end in sight. The goal is clear system design concepts for interviews,
in an app that is easy to come back to.

## Approaches considered
1. Keep the flashcards and add explanations: least work, still a quiz app.
2. A book in the app: good depth, but passive, with no reason to return.
3. **Guided course (chosen):** short lessons on a visible path, with a tick for each one read.
   The owner asked for the syllabus, topics, done marks, progress and visual explanations, and left the choice to us.

## How it works
- 12 topics in learning order, 66 lessons of about 5 minutes. Any lesson can be opened at any time.
- A lesson: a real problem, the idea, a diagram you tap through, how it breaks, what to say in the interview,
  a two-question check, then the matching interview questions (the old 150 cards) to tap open.
- Some lessons have a "try it" simulator.
- "Mark as done" ticks the lesson. The check never blocks it.
- Home shows progress, one next step, and the syllabus.
- Adaptive part: each lesson has a strength. A wrong answer, or no answer, brings its questions back the next day.
  Right answers push them out to 3, 8, 21 and 60 days. They appear as one optional "Quick check" of up to 5 questions.
- A daily goal of 1, 2 or 3 lessons, a streak, and an expected finish date.

## Not doing
Points, leagues, confetti, accounts, network access, or a rating the reader has to choose.

## Look
Unchanged: DESIGN-SYSTEM.md (paper, ink, hairlines). In diagrams ink = normal, blue = the step you are on,
green = good, red = failing.

## Parts
- `assets/course/mNN.txt`: lessons in a small text format, parsed by `CourseParser`. See its Javadoc.
- `LessonHtml` turns a lesson into a page; `assets/reader/` (CSS and JS) draws diagrams, simulators and checks.
- `res/raw/tNN_*.txt`: the interview questions, linked to lessons by id. A test checks that each is used exactly once.

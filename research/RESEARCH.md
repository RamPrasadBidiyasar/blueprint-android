# Blueprint: research

Blueprint is a third pocket app next to Steady (DSA tracker) and WakeUp (alarm). Steady covers
coding-problem prep; Blueprint covers the other half of a backend interview: **system design
and distributed-systems knowledge**, learned as short flashcards on a spaced-repetition schedule.

## 1. The problem

- System design knowledge is wide and shallow-to-deep: dozens of concepts (caching, sharding,
  quorum, idempotency...) that you read once, understand, and forget within weeks.
- Reading long articles is easy to start and hard to retain. Recall practice is what fixes it.
- Existing tools are general (Anki, RemNote) or are long-form courses. None ship a curated,
  backend-focused deck that you can open and use in 3 minutes.

## 2. What already exists

| Tool | Strength | Gap for this use |
|---|---|---|
| Anki | Most capable scheduler (SM-2, and FSRS since 23.10) | You must write or import decks; heavy setup; dated UI |
| RemNote | Notes and flashcards together | Account, sync, subscription tiers |
| Quizlet | Easy deck sharing | Basic scheduling |
| Leitner-box apps | Simple, predictable | Fixed boxes, little backend content |
| Long-form courses/GitHub lists (e.g. awesome-system-design-resources) | Good topic coverage | Reading, not recall |

Search findings were mostly SEO comparison blogs, so treat rankings as loose. The solid facts:
Anki ships two schedulers (SM-2 and FSRS); FSRS is more accurate but needs review history and
tuning; Leitner is simple but coarse.

## 3. What the topic lists agree on

Backend checklists we found agree on a common core. Blueprint's decks are built from it:

scalability, latency vs throughput, CAP/PACELC, ACID and transactions, consistent hashing,
rate limiting (token bucket, leaky bucket, sliding window; distributed limiting needs shared
state), caching strategies (cache-aside, write-through, write-behind), load balancing, API
design, message queues and Kafka (replay, duplicate protection, dead-letter queues, Kafka vs
RabbitMQ), consistency patterns (sagas, outbox + CDC, idempotency) and "where is eventual
consistency acceptable" (feed yes, wallet balance no).

Interviewers care about **trade-offs**, not product names. So each card asks "why / when / what
breaks", not "what is X".

Sources:
- [awesome-system-design-resources](https://www.Github.com/ashishps1/awesome-system-design-resources)
- [System Design Interview Framework & Cheat Sheet](https://neelmishra.github.io/blog/hld/case-studies/interview-framework.html)
- [Backend Interview Questions for 2026](https://taggd.in/blogs/backend-interview-questions/)
- [Infrastructure Design notes](https://programmerraja.is-a.dev/notes/Learning/Interview-Prep/Infrastructure-Design)
- Spaced repetition overviews: [Leitner vs Anki](https://leitnerbox.pages.dev/blog/leitner-vs-anki/),
  [best spaced repetition apps](https://www.mindomax.com/best-spaced-repetition-apps-2026-anki-alternatives)

These are community posts, not authoritative standards. The cards were written from well-known
distributed-systems fundamentals and cross-checked against these checklists for coverage.

## 4. Who it is for

One user (you): a Java backend engineer working on ad-tech and IPTV services (Kafka-style
pipelines, Aerospike, caches, load tests), preparing for interviews and wanting a daily
5-10 minute habit. That shapes the content: a **Classic designs** deck includes an ad-serving /
bidding design, and a **JVM and concurrency** deck covers what Java interviews ask.

## 5. Decisions

| Decision | Choice | Why |
|---|---|---|
| Platform | Android, plain framework Java, Maven, no AndroidX | Same toolchain as Steady and WakeUp; builds with `./build-apk.sh` |
| Scheduler | SM-2 variant with 4 ratings (Again, Hard, Good, Easy) | Simple, deterministic, unit-testable. FSRS considered and deferred: needs tuning and data |
| Content | Bundled plain-text decks in `res/raw` | Offline, no account, parsed by pure Java so tests can validate every card |
| Storage | `SharedPreferences` | A few hundred small records; no database needed |
| Reminders | One daily notification at a chosen time | Habit is the product; same pattern as Steady |
| Look | Light, editorial: warm paper, near-black ink, one green and one red, serif numerals (the "Tech Ship It" design system). Replaces a first dark-and-blue draft that looked generic | Premium and calm, and clearly different from the dark Steady and WakeUp |
| Not doing | Accounts, sync, ads, AI-generated cards, custom deck editor | Out of scope for v1 |

## 6. Success measures

- Open app to first card in under 2 taps.
- A daily session of 10 cards takes about 3 minutes.
- Every card has one clear question and an answer of at most ~5 short lines.
- Content tests pass: no empty fields, unique card ids, every topic has at least 6 cards.

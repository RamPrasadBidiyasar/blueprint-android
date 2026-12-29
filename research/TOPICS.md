# Blueprint topics

> In version 2 these questions appear at the end of the matching lesson, under "How they ask it".

12 topics, 12 to 13 cards each, 150 cards (84 original, plus 66 added and 14 corrected after the interview-content research in `research/reports`). Each card is one question with 2 to 5 short answer lines. The
decks live in `app/src/main/res/raw/` and are checked by `DecksTest` (unique ids, answer length,
balanced bold markers, at least 6 cards per topic).

| # | Topic | Why it is here | Cards cover |
|---|---|---|---|
| 01 | Fundamentals | Every design answer starts here | latency vs throughput, scaling, availability nines, back-of-envelope numbers, stateless services, single points of failure, answer framework |
| 02 | Caching | Most common first optimisation | cache-aside, write-through/behind/around, stampede, LRU vs LFU, invalidation, hot keys, cache layers |
| 03 | Databases | Where the data lives | SQL vs NoSQL, indexes, LSM vs B-tree, replication, sharding, consistent hashing, isolation levels |
| 04 | Consistency | The theory interviewers probe | CAP, PACELC, eventual vs strong, quorums, consensus, clocks, split-brain and fencing |
| 05 | Messaging and Kafka | Core to the user's day job | Kafka model, delivery semantics, partition keys, consumer lag, DLQ and retries, Kafka vs RabbitMQ, rebalances |
| 06 | APIs and Reliability | Making calls safe | idempotency keys, pagination, retries and backoff, timeouts, circuit breakers, REST vs gRPC vs GraphQL, API evolution |
| 07 | Traffic Control | Protecting services | token bucket, sliding window, distributed limiting, LB algorithms, L4 vs L7, backpressure, health checks |
| 08 | Service Patterns | Microservice trade-offs | saga, outbox, CQRS, event sourcing, why not 2PC, service boundaries, gateway and BFF |
| 09 | Observability and Ops | Running it in production | golden signals, SLO and error budget, logs/metrics/traces, alerting, deploy strategies, safe migrations, incidents |
| 10 | Security and Auth | Expected at senior level | authn vs authz, JWT, OAuth flows, mTLS, secrets, injection and SSRF, password storage |
| 11 | JVM and Concurrency | Java-specific rounds | thread pool sizing, connection pools, GC, memory leaks, volatile/synchronized/atomics, virtual threads, deadlocks |
| 12 | Classic Designs | Putting it together | URL shortener, news feed, chat, ad serving, header bidding, notifications, OTT video streaming |

## Card style

- Question is one sentence and has a concrete answer ("how do you...", "what goes wrong...").
- Answer lines start with the key idea in **bold**, then the reason or the trade-off.
- No product trivia. Where a tool is named (Redis, Aerospike, Kafka) it is an example, not the point.

## Adding cards

Append to the right file in `app/src/main/res/raw/`, leave a blank line between cards, give each a
new unique `ID:` (lowercase letters, digits, dashes) and run `./build-apk.sh`. The tests fail with
the card id if something is wrong. Never rename an existing `ID:`, since progress is saved by id.

## Not in v1

Ideas that came up and were left out: custom decks and a card editor, search, tags for
difficulty, a "weak cards" view, FSRS scheduling, cloud sync, light theme.

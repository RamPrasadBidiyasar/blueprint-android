# Blueprint Android: audit of the 12 backend interview flashcard decks (84 cards)

Source-trust legend used in this file:
- [F] = page fetched and read in this session; claim confirmed there.
- [U] = URL cited as the authoritative location, but the page was NOT readable in this session (kafka.apache.org docs returned only a redirect shell; some others not fetched). Treat as "believed correct, verify before shipping".
Today = 2026-11-01. All 84 cards are 2 to 3 answer lines and 270 to 480 characters per card (decks are ~3 KB each), so nothing breaches the 600-char / 5-line limit. The length concern is not size but vagueness in a few cards.

## Q1. Which cards are inaccurate or misleading, and what is the correct statement?

### Takeaway
The decks are mostly sound; no card is flatly wrong. Eight cards need a correction because they are oversimplified or version-stale: `cache-aside`, `eviction`, `quorum`, `rebalance`, `kafka-vs-rabbitmq`, `password-storage`, `oauth-flows`, `virtual-threads`/`gc-basics`, `header-bidding`, `volatile-sync-atomic`. The JDK 24 pinning claim in `virtual-threads` is correct. The biggest systematic gap is that the decks never mention Cassandra/ScyllaDB, Redis specifics, Aerospike or MongoDB, which are the user's actual stack.

### Cited Findings (corrections and verifications)
- `virtual-threads`: claim "pinning in synchronized addressed in JDK 24" is CORRECT. JEP 491 (JDK 24) lets virtual threads acquire, hold and release monitors independently of the carrier, so they unmount inside synchronized. Residual pinning still exists with native frames (native/FFM calling back into Java and blocking), blocking in class loading, class initialization, and waiting on another thread's class init. The card should add that residual list and that JDK 21 LTS users are still affected. — [JEP 491](https://openjdk.org/jeps/491) [F]
- `gc-basics`: version-sensitive and incomplete. Generational ZGC became the default in JDK 23 (JEP 474); non-generational ZGC was removed in JDK 24 (JEP 490). So on JDK 23+ "ZGC" means generational ZGC, which cuts the throughput/memory cost of the old single-generation mode; the card's "some throughput cost" is dated. — [JEP 474](https://openjdk.org/jeps/474) [F], [JEP 490](https://openjdk.org/jeps/490) [F]. Generational Shenandoah (JEP 521, believed product in JDK 25): [JEP 521](https://openjdk.org/jeps/521) [U].
- `rebalance` (Kafka): outdated and one line is garbled. Kafka 4.0 (2025-03-18) made KIP-848 (new consumer group protocol) GA, enabled server-side, opt-in on clients via `group.protocol=consumer`; 4.0 is also the first release without ZooKeeper (KRaft only). The card describes only the classic client-coordinated protocol. Its third line ("commit offsets only after processing so work ... is not lost or repeated needlessly") is wrong in its second half: commit-after-processing prevents loss but permits repeats; the fix for repeats is to commit/flush inside the partition-revoked callback. — [Kafka 4.0.0 announcement](https://kafka.apache.org/blog/2025/03/18/apache-kafka-4.0.0-release-announcement/) [F]
- `kafka-model` and `kafka-vs-rabbitmq`: KIP-932 share groups ("Queues for Kafka") were early access in 4.0, so "one consumer per partition" and "Kafka cannot do queue semantics" are no longer universal statements. Re-check share-group status in your target release. — [Kafka 4.0 announcement](https://kafka.apache.org/blog/2025/03/18/apache-kafka-4.0.0-release-announcement/) [F]. RabbitMQ also now has replayable Streams, so "RabbitMQ: lower volumes, no replay" is oversimplified — [RabbitMQ Streams](https://www.rabbitmq.com/docs/streams) [U].
- `cache-aside`: "a cache outage means slower, not down" is misleading. A failed or cold cache sends the full read load to the database and can brown it out ("addicted to its cache", modal behaviour). Request coalescing and a local fallback cache mitigate it. — [Amazon Builders' Library: Caching challenges and strategies](https://builder.aws.com/content/3K9TeXp6strMiJ4vhakpRD7BQWO/caching-challenges-and-strategies) [F]
- `eviction`: LFU "slow to adapt when popularity shifts" is true of textbook LFU, not Redis. Redis LFU uses a Morris counter that decays (`lfu-decay-time`, default 1 minute) and saturates around 1M hits; Redis LRU/LFU are sampled approximations (`maxmemory-samples`), not exact. Redis 8.6 added LRM (least recently modified). `noeviction` returns errors on writes at the limit. — [Redis key eviction](https://redis.io/docs/latest/develop/reference/eviction/) [F]
- `quorum`: "If R + W > N reads see the newest value" is an oversimplification. Cassandra docs state W + R > RF means reads "should" see acknowledged writes; DDIA lists edge cases where stale reads still occur (sloppy quorums, concurrent writes resolved by LWW, partially failed writes, clock skew), and quorum reads are not linearizable. Also Cassandra writes always go to all replicas; CL only sets how many acks to wait for, and hints are a best-effort fallback (ANY), not a general sloppy quorum. — [Cassandra Dynamo docs](https://cassandra.apache.org/doc/latest/cassandra/architecture/dynamo.html) [F]; DDIA ch.5 "Limitations of Quorum Consistency" [U, book].
- `isolation-levels`: right for PostgreSQL but the card omits that definitions differ by engine. PostgreSQL Repeatable Read prevents phantom reads (the SQL standard allows them) yet still allows serialization anomalies such as write skew; Read Uncommitted behaves as Read Committed; only Serializable (SSI) aborts write-skew cases. Lost update: Read Committed permits it; PG Repeatable Read aborts with a serialization failure. — [PostgreSQL docs: Transaction Isolation](https://www.postgresql.org/docs/current/transaction-iso.html) [F]
- `oauth-flows`: "PKCE for browser and mobile" is stale. RFC 9700 (OAuth Security BCP): public clients MUST use PKCE, and it is RECOMMENDED for confidential clients too; implicit grant SHOULD NOT be used; resource-owner password grant MUST NOT be used. — [RFC 9700](https://datatracker.ietf.org/doc/html/rfc9700) [F]
- `password-storage`: ranking is off. OWASP order is Argon2id (min 19 MiB, t=2, p=1), then scrypt (N=2^17, r=8, p=1), bcrypt only for legacy (work factor >=10, 72-byte password limit), PBKDF2-HMAC-SHA256 600,000 iterations if FIPS is required. A pepper held outside the DB is an optional extra layer. — [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) [F]
- `connection-pool`: directionally right. HikariCP's guidance is ~(core_count x 2) + effective_spindle_count as a starting point, "a small pool saturated with threads waiting", to be load-tested; add the deadlock-avoidance minimum Tn x (Cm - 1) + 1 when a thread holds several connections. — [HikariCP: About Pool Sizing](https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing) [F]
- `retries-backoff`, `circuit-breaker`: correct but omit the key production lesson: retry at ONE layer only (3 retries x 5 layers = 243x load), use a retry token bucket, and note that circuit breakers add hard-to-test modal behaviour. — [Amazon Builders' Library: Timeouts, retries and backoff with jitter](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter) [F]; [Google SRE book: Cascading failures](https://sre.google/sre-book/addressing-cascading-failures/) [F]
- `timeouts-deadlines`, `backpressure`, `health-checks`: verified against SRE book (deadline propagation, 503 load shedding, LIFO/CoDel, queue short relative to thread pool, process health vs service health checks distinct). — [SRE book](https://sre.google/sre-book/addressing-cascading-failures/) [F]
- `index-btree`: leftmost-prefix rule is classic; PostgreSQL 18 (2025-09-25) added skip scan so multicolumn B-tree indexes can sometimes be used when leading equality columns are missing. Say "leftmost prefix is the rule of thumb; PG 18 skip scan relaxes it when the leading column has few distinct values." — [PostgreSQL 18 release notes](https://www.postgresql.org/docs/release/18/) [F via search summary]
- `consistent-hashing`: "moves about 1/N keys" is correct, but real systems differ: Redis Cluster uses 16384 fixed hash slots (CRC16 mod 16384), Cassandra/Scylla use token rings with vnodes, and ScyllaDB moved to tablets (per-table ranges with an indirection table; production-ready from 2024.2) for faster, load-aware scaling. — [Redis cluster spec](https://redis.io/docs/latest/operate/oss_and_stack/reference/cluster-spec/) [U]; [ScyllaDB tablets](https://www.scylladb.com/2024/12/03/enterprise-tablets/) [search snippet only; vendor claim on speedups]
- `header-bidding`: conflates two things. Header bidding is client-side (Prebid.js in the browser, page-level timeout); server-to-server RTB uses OpenRTB with the `tmax` field. "First or second price" is dated: the industry has largely moved to first-price auctions (with bid shading). — [Prebid docs](https://docs.prebid.org/) [U]; [IAB OpenRTB spec](https://github.com/InteractiveAdvertisingBureau/openrtb2.x) [U]
- `volatile-sync-atomic`: "volatile guarantees visibility and ordering of one variable" understates it: a volatile write happens-before every subsequent read of that variable, which also publishes all earlier writes by that thread (safe-publication idiom). — [JLS 17.4.5](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.4.5) [U]
- Kafka facts that appear correct but could not be re-verified here: partition count can be increased, never decreased; idempotent producer + transactions give exactly-once within Kafka only; `enable.idempotence` default true since 3.0 (KIP-679). — [Kafka docs: delivery semantics](https://kafka.apache.org/documentation/#semantics) [U]
- `availability-nines`, `back-of-envelope`: arithmetic checked. 99.9% = 8.76 h/yr (43.8 min/month); 99.99% = 52.6 min/yr (4.38 min/month); two 99.9% in series = 99.8%. A day is 86,400 s, so "about 100,000" is fine as a rounding but say 86,400 (~10^5). 1M/day ~ 11.6/s. (own arithmetic)

### Inferences: full per-card verdicts (K = keep, T = tighten wording, C = correct inaccuracy, R = replace/rework)

T01 Fundamentals
- latency-throughput: T. Good. Add one-line Little's Law link (see proposed card) and the fan-out tail effect.
- scale-up-out: K.
- availability-nines: K. Verified arithmetic.
- back-of-envelope: T. Say 86,400 s/day; "SSD ~100 us" fine for NVMe/SATA ballpark.
- stateless-services: T. Easy/definitional; add "signed tokens trade away revocation" and make the question "what breaks".
- spof: K. Good, includes hidden SPOFs (cert, secret, region).
- interview-framework: K. Not technical but useful opener; keep as card 1 or 2.

T02 Caching
- cache-aside: C. Fix outage claim (DB overload); name the stale-fill race (reader fetches old value, writer deletes key, reader then caches old value).
- write-patterns: K. Add that write-behind is rarely native to Redis; durability depends on AOF/replication.
- cache-stampede: K. Good. Add soft/hard TTL (Amazon) and negative caching.
- eviction: C. See Redis decay/approximation note.
- invalidation: K. "Delete over update" is right.
- hot-key: K. Add Redis-specific context: a hot key lives on one slot, so adding cluster nodes does not help.
- cache-layers: T. Mostly a recall list; reframe around "where do you cache and who invalidates".

T03 Databases
- sql-vs-nosql: R. Vague and fashion-level. Rework to "model for the query" using Cassandra/Scylla/Mongo/Aerospike contrasts.
- index-btree: T. Add covering/index-only scan and PG 18 skip-scan caveat.
- lsm-vs-btree: K. Add bloom filters and write/read/space amplification vocabulary.
- replication: T. Add failover data loss and monotonic reads.
- sharding: K.
- consistent-hashing: T. Add real implementations (slots, vnodes, tablets).
- isolation-levels: C. Engine-specific definitions; add what PG/MySQL do.

T04 Consistency
- cap-theorem: T. Define C as linearizability and A as every non-failing node answers; mention "CP/AP labels are misleading" (Kleppmann) [U: https://martin.kleppmann.com/2015/05/11/please-stop-calling-databases-cp-or-ap.html].
- pacelc: K. Low interview frequency; keep but rank late.
- eventual-vs-strong: K. Good trade-off card.
- quorum: C. See above.
- consensus: K. Add that Kafka 4.0 KRaft is Raft-based.
- clocks: T. Tie to Cassandra/Scylla last-write-wins cell timestamps.
- split-brain: K. Strong card (fencing tokens).

T05 Messaging and Kafka
- kafka-model: T. Add replication/ISR line or move to new card; note share groups.
- delivery-semantics: T. Add read_committed, and that EOS covers consume-transform-produce only.
- partition-key: K.
- consumer-lag: K. Good "diagnose" framing.
- dlq-retry: T. Mention non-blocking retry topics break per-key ordering.
- kafka-vs-rabbitmq: C. Version-sensitive.
- rebalance: C/R. Rewrite around KIP-848 vs classic, and fix commit line.

T06 APIs and Reliability
- idempotency: T. Add concurrent in-flight duplicate and payload-mismatch handling.
- pagination: T. Cursor sort key must be unique (add id tie-breaker).
- retries-backoff: T. Add single-layer rule and retry budget.
- timeouts-deadlines: T. Pick timeouts from downstream latency percentiles (p99/p99.9) not just user patience.
- circuit-breaker: K.
- rest-grpc-graphql: K. Mostly comparison trivia; low rank.
- api-evolution: K. Add Protobuf/Avro field rules.

T07 Traffic Control
- token-bucket: K.
- sliding-window: K.
- distributed-rate-limit: T. INCR then EXPIRE as two commands is non-atomic (crash leaves a key with no TTL); use one Lua script or SET NX EX. Say Redis Cluster slot/hot-key limit.
- lb-algorithms: K.
- l4-vs-l7: T. Add gRPC/HTTP2 long-lived connections break L4 balancing.
- backpressure: K. Cite SRE.
- health-checks: K. Cite SRE.

T08 Service Patterns
- saga: T. Add: compensations must be idempotent and retried, not assumed to succeed.
- outbox: K. Best card in the deck.
- cqrs: K.
- event-sourcing: K.
- two-phase-commit: T. Nuance: 2PC is blocking, not unusable (Spanner, XA exist).
- service-boundaries: K.
- gateway-bff: T. Easy; low interview value.

T09 Observability and Ops
- golden-signals: K.
- sli-slo-sla: K.
- logs-metrics-traces: T. Add cardinality as the metrics cost driver.
- alerting: K.
- deploy-strategies: K.
- safe-migrations: T. Add `lock_timeout`, `CREATE INDEX CONCURRENTLY`, NOT VALID constraints (Postgres).
- incident-basics: K.

T10 Security and Auth
- authn-authz: T. Add BOLA/IDOR as the specific failure.
- jwt: K. Add RFC 8725 JWT BCP [U: https://datatracker.ietf.org/doc/html/rfc8725].
- oauth-flows: C.
- mtls: K.
- secrets: T. Generic; add short-lived dynamic credentials.
- injection: K.
- password-storage: C.

T11 JVM and Concurrency
- thread-pool-sizing: K. Formula is Goetz (JCIP); add "with virtual threads, IO pools become unnecessary".
- connection-pool: T. Give the Hikari formula.
- gc-basics: C. Generational ZGC default (23), removal (24).
- memory-leaks: T. Add `-XX:+HeapDumpOnOutOfMemoryError`; direct/off-heap and metaspace leaks.
- volatile-sync-atomic: C.
- virtual-threads: T. Facts right; add residual pinning, "do not pool virtual threads", ThreadLocal cost.
- deadlock: K. Rote (Coffman conditions) but short.

T12 Classic Designs
- url-shortener: T. Counter approach needs distributed ID allocation (ranges/Snowflake) and sequential IDs are enumerable.
- news-feed: K.
- chat-system: K.
- ad-serving: T. Good, on-stack. Add frequency capping and pacing as the hard parts.
- header-bidding: C.
- notification-system: K.
- video-streaming: T. Add DRM and server-side ad insertion for IPTV/ads context.

### Gaps
- Kafka docs (kafka.apache.org/documentation, /40/, /42/) returned only redirect shells, so exact producer defaults and "partitions cannot be reduced" are [U].
- No fetch of Aerospike, MongoDB, RabbitMQ, JLS or Spring docs; claims touching them are marked [U].

## Q2. Which cards are too long or too vague for a flashcard?

### Takeaway
Length is fine across all 84 cards (all under ~480 chars, 3 answer lines). Vagueness is the issue in about eight cards that are recall lists or definitional rather than trade-off questions.

### Cited Findings
- Character counts per deck file are 2.6 to 3.3 KB for 7 cards each (about 380 to 470 chars per card including Q). — own measurement with `wc -c`.

### Inferences
- Vague / trivia, rework or demote: `sql-vs-nosql` (fashion-level, no stack specificity), `cache-layers` (enumeration), `stateless-services` (definition), `gateway-bff` (definition), `rest-grpc-graphql` (three-way textbook comparison), `deadlock` (Coffman recall), `pacelc` (rarely asked verbatim), `interview-framework` (not a technical fact, but fine as a process card).
- Cards with a "list" question that should become "why/what breaks": `kafka-model` ("Explain"), `golden-signals` ("What are..."), `logs-metrics-traces`.
- Candidates for "what breaks" framing: `stateless-services` -> "What breaks when a service keeps state in memory?"; `cache-layers` -> "Which cache layer failure surprises you most, and why?"; `gateway-bff` -> "Why does business logic in the gateway hurt?"; `rest-grpc-graphql` -> "Why does gRPC need L7 or client-side load balancing?".

### Gaps
- No usage/answer-correctness data from the app, so "too vague" is judgement.

## Q3. Most important missing concepts per topic, with ready-to-paste cards

### Takeaway
Ranking is by my estimate of how often a senior Java backend interview asks it (judgement, not measured). The largest holes: Kafka durability config (acks, ISR), the Cassandra/ScyllaDB and Redis internals the user actually runs, ad-tech pacing/frequency capping, and stack-specific JVM items (virtual-thread residual pinning, container memory, Spring `@Transactional`).

### Cited Findings (sources for the cards below)
- Kafka durability and EOS settings: [Kafka docs](https://kafka.apache.org/documentation/) [U]. KIP-848 GA, KIP-932 early access in 4.0: [4.0 announcement](https://kafka.apache.org/blog/2025/03/18/apache-kafka-4.0.0-release-announcement/) [F].
- Cassandra consistency levels, LOCAL_QUORUM, hints, read repair, anti-entropy: [Cassandra docs](https://cassandra.apache.org/doc/latest/cassandra/architecture/dynamo.html) [F]. Tombstones/compaction: [Cassandra docs](https://cassandra.apache.org/doc/latest/cassandra/managing/operating/compaction/overview.html) [U].
- Redis eviction/LFU: [Redis docs](https://redis.io/docs/latest/develop/reference/eviction/) [F]; cluster slots: [spec](https://redis.io/docs/latest/operate/oss_and_stack/reference/cluster-spec/) [U].
- Caching failure modes, retries: Amazon Builders' Library links in Q1 [F]. Cascading failure/load shedding: SRE book link in Q1 [F].
- PostgreSQL isolation and PG 18 skip scan: links in Q1 [F]. MVCC/vacuum: [PostgreSQL docs: Routine Vacuuming](https://www.postgresql.org/docs/current/routine-vacuuming.html) [U].
- Virtual threads/pinning: [JEP 491](https://openjdk.org/jeps/491) [F]. Little's Law: [Little 1961 / DDIA ch.1 response time discussion] [U, book]. Fencing and locks: [Kleppmann, How to do distributed locking](https://martin.kleppmann.com/2016/02/08/how-to-do-distributed-locking.html) [U]. OWASP API Security Top 10 (BOLA): [OWASP API Top 10](https://owasp.org/API-Security/editions/2023/en/0x11-t10/) [U].

### Inferences: proposed cards (ranked within topic, most-asked first)

#### T01 Fundamentals
```
ID: littles-law
Q: What is Little's Law and how do you use it to size a service?
A: **L = λ x W**: requests in flight equals arrival rate times average time in system.
A: 200 req/s at 50 ms means about 10 concurrent requests; use it to size thread pools, connection pools and queues.
A: If W doubles at the same arrival rate, in-flight work doubles, which is how a slow dependency exhausts your pool.

ID: tail-latency-fanout
Q: Why does fan-out make p99 latency worse for the caller?
A: If one call is slow 1% of the time, a request that fans out to 100 calls hits at least one slow call about **63%** of the time (1 - 0.99^100).
A: So the caller's p50 behaves like the callees' p99.
A: Mitigate with fewer hops, hedged requests, timeouts and returning partial results.

ID: utilization-queueing
Q: Why does latency explode as a server approaches 100% utilization?
A: Queueing delay grows non-linearly: a server at 90% busy waits far longer than at 70%, even with steady arrivals.
A: Burstiness makes it worse because queues build up during spikes and drain slowly.
A: Plan for headroom (target 50 to 70% at peak) and autoscale on saturation, not just CPU.

ID: rpo-rto
Q: What are RPO and RTO and how do they drive a replication design?
A: **RPO** is how much data you can lose (time of writes). **RTO** is how long recovery may take.
A: RPO near zero needs synchronous replication or quorum writes; RTO near zero needs hot standby and automatic failover.
A: Cost rises steeply as either approaches zero, so ask the business for real numbers.

ID: blast-radius
Q: How do cells and bulkheads limit blast radius?
A: Split users or tenants into independent **cells**, each with its own stack and data, so a bad deploy or poison request hits one cell only.
A: Bulkheads do the same inside a service: separate pools per dependency or tenant.
A: Trade-off: more capacity overhead and a routing layer that must itself be highly available.
```

#### T02 Caching
```
ID: stale-fill-race
Q: How can cache-aside serve stale data forever even if you delete on write?
A: Reader misses and reads old value from DB; writer updates DB and deletes the key; the reader then writes the **old value** into the cache.
A: Mitigate with short TTLs as backstop, versioned values (only set if newer), or delayed second delete.
A: TTL is the safety net that bounds how long the bad value lives.

ID: negative-caching
Q: Why cache "not found" and error results, and what is the risk?
A: Repeated lookups for missing keys (or a failing dependency) hit the DB every time and can overload it.
A: Cache misses with a **short TTL**, separate from positive entries.
A: Risk: a record created right after is invisible until the TTL ends, so keep it short or invalidate on create.

ID: local-vs-distributed-cache
Q: In-process cache vs Redis: when do you pick each?
A: **In-process:** nanosecond reads, no network, but per-instance copies diverge and each new instance starts cold.
A: **Redis/Memcached:** shared, survives deploys, but adds a network hop and its own failure mode.
A: Common answer: both, a small short-TTL local cache in front of the shared one, with request coalescing on miss.

ID: redis-noeviction
Q: What happens when Redis hits maxmemory with the noeviction policy?
A: Writes that add data return an error; reads still work.
A: For a cache use an allkeys policy (allkeys-lru or allkeys-lfu); volatile-* policies only evict keys with a TTL and behave like noeviction if none have one.
A: Leave RAM free for replication and AOF buffers, which are not counted against maxmemory.

ID: redis-big-keys
Q: Why are big keys and slow commands dangerous in Redis?
A: Commands run on a single thread, so one huge key or O(N) command (KEYS, big SMEMBERS, large DEL) blocks every client.
A: Use SCAN instead of KEYS, UNLINK for async delete, and split large collections.
A: In Redis Cluster a big or hot key also pins load to one slot, so adding nodes does not help.

ID: cache-ttl-jitter-early-refresh
Q: How do soft and hard TTLs reduce stampedes and protect the DB during an outage?
A: **Soft TTL** triggers a background refresh while the value is still served; **hard TTL** is the last point stale data may be served.
A: During dependency failure, keep serving stale up to the hard TTL.
A: Add random jitter so keys loaded together do not expire together.
```

#### T03 Databases
```
ID: cassandra-data-modeling
Q: How do you model data in Cassandra or ScyllaDB, and why is it query-first?
A: Design one table per query: the **partition key** picks the node, **clustering columns** sort rows inside the partition.
A: No joins and no ad-hoc filters, so denormalise and duplicate data per access pattern.
A: Keep partitions bounded (time-bucket them), because huge or hot partitions cause latency spikes and uneven load.

ID: tombstones
Q: What is a tombstone in Cassandra/ScyllaDB and why do deletes and TTLs hurt reads?
A: Deletes (and expired TTLs) write a **tombstone** marker; the data is purged only after compaction and `gc_grace_seconds`.
A: Reads must scan past tombstones, so queue-like tables with many deletes get slow and can hit tombstone thresholds.
A: Avoid delete-heavy patterns; use time-window compaction and bucketed partitions for TTL data.

ID: mvcc-vacuum
Q: How does PostgreSQL MVCC work and why is VACUUM needed?
A: Updates create a new row version; readers see a snapshot, so readers do not block writers.
A: Old versions (dead tuples) pile up and must be reclaimed by **VACUUM**, otherwise tables and indexes bloat.
A: Long-running transactions hold back cleanup, which is a common cause of bloat.

ID: explain-analyze
Q: A query is slow. How do you find out why?
A: Run **EXPLAIN (ANALYZE, BUFFERS)** and compare estimated vs actual row counts; big gaps mean stale statistics.
A: Look for sequential scans on big tables, wrong join order, sorts spilling to disk, and N+1 patterns from the app.
A: Fix with the right index, a rewritten query, or fresh statistics, then re-measure.

ID: hot-partition
Q: What is a hot partition and how do you avoid it in a wide-column or key-value store?
A: One partition key gets disproportionate traffic or data (a big customer, "today" as key), so one node/shard saturates while others idle.
A: Add a salt or bucket to the key, split by time window, or cache the hot item.
A: Check the partition key distribution before launch, not after the first incident.

ID: covering-index
Q: What is a covering index and when is it worth it?
A: An index that contains every column a query needs, so the DB answers from the index without touching the table (index-only scan).
A: It cuts random I/O for hot read paths but makes the index bigger and writes slower.
A: In PostgreSQL index-only scans also need a recently vacuumed visibility map.
```

#### T04 Consistency
```
ID: linearizable-vs-serializable
Q: What is the difference between linearizability and serializability?
A: **Linearizability:** recency guarantee for a single object; once a write completes every read sees it.
A: **Serializability:** isolation for multi-object transactions; outcome equals some serial order, but not necessarily the real-time order.
A: Strict serializability gives both; CAP's "C" means linearizability.

ID: session-guarantees
Q: Which session guarantees fix the weirdness of eventual consistency for one user?
A: **Read-your-writes:** you see your own updates. **Monotonic reads:** you never see time go backwards between requests.
A: **Consistent prefix:** you see writes in causal order.
A: Implement by pinning a user to a replica or leader, or passing a version/timestamp token with reads.

ID: lww-timestamps
Q: How do Cassandra and ScyllaDB resolve conflicting writes, and what can go wrong?
A: Each cell carries a write timestamp and **last-write-wins** picks the highest one.
A: Clock skew or client-supplied timestamps can make an older write win, silently dropping newer data.
A: Avoid concurrent updates to the same cell, use LWT (compare-and-set) when you need a real condition, and keep clocks synced.

ID: tunable-consistency
Q: What do ONE, QUORUM and LOCAL_QUORUM mean in Cassandra/ScyllaDB and when do you pick each?
A: Writes always go to all replicas; the level sets how many acknowledgements the coordinator waits for.
A: **QUORUM** is a majority of all replicas; **LOCAL_QUORUM** is a majority in the local datacenter (avoids cross-DC latency); **ONE** is fastest but weakest.
A: With RF=3, QUORUM reads + QUORUM writes overlap on at least one replica; repair still needed for convergence.

ID: distributed-lock-fencing
Q: Why is a distributed lock with only a TTL unsafe for correctness?
A: A lock holder can pause (GC, network) past the TTL, another client takes the lock, and the first one resumes and writes anyway.
A: Use a **fencing token** checked by the resource, or avoid locks with a conditional write / compare-and-set.
A: Locks via Redis are fine for efficiency (avoid duplicate work), not for correctness.

ID: mongo-write-concern
Q: What do MongoDB write concern and read concern control?
A: **w:majority** acknowledges a write once a majority of replica-set members have it, so it survives a failover; **w:1** can be rolled back.
A: **readConcern majority** reads only majority-committed data; combine with causal consistency sessions for read-your-writes.
A: Stronger settings add latency and reduce availability when members are down.
```

#### T05 Messaging and Kafka
```
ID: kafka-durability-acks
Q: Which settings make a Kafka write durable, and what do they cost?
A: **acks=all** plus **min.insync.replicas=2** with replication factor 3: a write is acknowledged only after at least 2 in-sync replicas have it.
A: Never enable unclean leader election if you cannot lose acknowledged data.
A: Cost: higher latency, and writes fail (NotEnoughReplicas) when too few replicas are in sync.

ID: kafka-isr
Q: What is the ISR and what happens when a broker falls behind?
A: The **in-sync replicas** are followers caught up with the leader within the lag limit.
A: A slow follower is dropped from the ISR; if ISR drops below min.insync.replicas, acks=all producers fail instead of risking data loss.
A: Watch under-replicated partitions as the key broker health metric.

ID: idempotent-producer
Q: What does the idempotent producer prevent?
A: Retries after a timeout can write the same record twice; with idempotence the broker uses producer id + sequence numbers to drop duplicates per partition.
A: It also preserves ordering across retries; it needs acks=all and is on by default in modern clients.
A: It covers one producer session and one partition, not duplicates produced by your own app logic.

ID: kafka-transactions
Q: How does Kafka exactly-once work for consume-transform-produce, and what are its limits?
A: The producer writes output records and the consumer offsets in **one transaction** (`sendOffsetsToTransaction`).
A: Downstream consumers use **isolation.level=read_committed** to skip aborted data.
A: It covers Kafka-to-Kafka only; a DB or HTTP side effect still needs idempotency.

ID: kip-848
Q: What changed in the Kafka consumer rebalance protocol with KIP-848?
A: Coordination moved to the broker; there is no global "stop the world" sync barrier, and only affected partitions move.
A: GA in Kafka 4.0; clients opt in with `group.protocol=consumer`; classic protocol still exists.
A: Check your client and broker versions before relying on it.

ID: compaction-vs-retention
Q: Log compaction vs time/size retention in Kafka: when is each right?
A: **Retention** deletes old segments by age or size; fits event streams.
A: **Compaction** keeps the latest record per key; fits changelog/state topics (a table as a log).
A: A null value (tombstone) deletes a key after compaction; compaction is not instant and does not give point-in-time history.

ID: schema-compat
Q: How do you evolve a message schema safely on Kafka?
A: Use a schema registry with Avro/Protobuf and enforce a compatibility mode (backward, forward or full).
A: Backward: new consumers read old data; add optional fields with defaults, never repurpose or reuse a field number.
A: Producers and consumers upgrade at different times, so the compatibility mode decides the safe upgrade order.
```

#### T06 APIs and Reliability
```
ID: http-method-idempotency
Q: Which HTTP methods are idempotent and why does that matter for retries?
A: **GET, PUT, DELETE, HEAD** are idempotent by definition; **POST** and usually **PATCH** are not.
A: A client can safely retry idempotent methods after a timeout; POST needs an idempotency key.
A: Idempotent means same end state, not same response (a second DELETE may return 404).

ID: optimistic-concurrency-etag
Q: How do you prevent lost updates in a REST API?
A: Return an **ETag** or version; clients send `If-Match`, and the server answers 412 if it changed.
A: Same idea in a DB: `UPDATE ... WHERE id=? AND version=?` and check the affected row count.
A: Cheaper than locks and fine when conflicts are rare.

ID: idempotency-in-flight
Q: How should an idempotency-key endpoint treat a duplicate that arrives while the first is still running?
A: Record the key as **in progress** atomically (unique constraint); a second request waits or gets 409.
A: Store the response when finished and replay it for later duplicates.
A: Reject the same key with a different payload (422); expire keys after a window.

ID: retry-single-layer
Q: Why retry at only one layer of a call chain?
A: Retries multiply across layers: 3 retries at each of 5 layers is up to **243x** load on the failing dependency.
A: Retry at the edge or one chosen layer, and cap with a retry budget (token bucket).
A: Retries are selfish: they spend capacity to help one request while others suffer.

ID: long-running-operations
Q: How do you design an API for an operation that takes minutes?
A: Return **202 Accepted** with an operation id and a status URL; the client polls, or you push a webhook/event.
A: Make the operation idempotent and store progress so it survives restarts.
A: Provide cancel and result-expiry semantics.

ID: webhook-delivery
Q: How do you deliver webhooks reliably and securely?
A: At-least-once delivery with retries and backoff, so receivers must be idempotent (event id).
A: Sign payloads with an HMAC and a timestamp so receivers can verify the sender and reject replays.
A: Give receivers a dead-letter view and replay tool for failed deliveries.
```

#### T07 Traffic Control
```
ID: grpc-lb
Q: Why does an L4 load balancer balance gRPC badly?
A: gRPC uses long-lived HTTP/2 connections with many multiplexed requests, so L4 balancing spreads **connections**, not requests.
A: One client can pin all its traffic to one backend.
A: Use an L7 proxy that balances per request, or client-side load balancing with service discovery.

ID: adaptive-concurrency
Q: What is adaptive concurrency limiting and why beat a fixed rate limit?
A: Instead of a fixed requests-per-second cap, the limiter watches latency and adjusts the allowed in-flight requests (AIMD style, like TCP).
A: It adapts when a dependency slows down, protecting the service without a hand-tuned number.
A: Pair with load shedding so rejected requests fail fast.

ID: load-shedding-priority
Q: How do you decide what to drop when overloaded?
A: Shed by **priority**: keep critical traffic (checkout, playback) and drop batch or prefetch first.
A: Reject early, before expensive work, with 503 and Retry-After.
A: Practice the degraded path regularly; code paths never used often fail when needed.

ID: outlier-ejection
Q: How do load balancers handle a backend that is slow but passes health checks?
A: Passive **outlier detection** ejects a host after consecutive errors or high latency, then re-admits it after a cooldown.
A: Use slow-start so a new or recovered instance ramps up traffic gradually.
A: Cap the ejected percentage so a global issue does not eject the whole fleet.

ID: rate-limit-headers
Q: What should a rate-limited API tell its clients?
A: Return **429** with `Retry-After`, plus limit/remaining/reset headers so clients can self-throttle.
A: Limit per key (user, tenant, IP) with different tiers; global limits protect the service, per-tenant limits protect neighbours.
A: Clients should treat 429 as a signal to back off with jitter.
```

#### T08 Service Patterns
```
ID: dual-write
Q: Why is writing to the DB and then publishing to Kafka (dual write) broken?
A: There is no atomic transaction across both: a crash between them leaves the DB updated with no event, or an event with a rolled-back write.
A: Reordering just flips which failure you get.
A: Fix with the transactional outbox or CDC; consumers stay idempotent.

ID: inbox-idempotent-consumer
Q: How does a consumer dedupe messages delivered at-least-once?
A: Store processed message ids in a table (**inbox**) in the same DB transaction as the business change, with a unique constraint.
A: A duplicate violates the constraint and is skipped.
A: Or make the operation naturally idempotent (upsert, set-to-value rather than increment).

ID: cdc-vs-polling
Q: Outbox relay: polling vs change data capture?
A: **Polling** the outbox table is simple but adds latency and DB load, and needs ordering and cleanup care.
A: **CDC** (for example Debezium reading the WAL/binlog) is low latency and keeps order per row, but adds an operational component.
A: Both give at-least-once delivery.

ID: saga-compensation-failure
Q: What if a saga's compensating step fails?
A: Compensations must be **idempotent and retried** until they succeed; they cannot be assumed to work first time.
A: Some steps cannot be undone (email sent), so order the saga with non-reversible steps last.
A: Persist saga state so a restart continues, and alert on stuck sagas.

ID: strangler-fig
Q: How do you migrate a monolith to services without a big-bang rewrite?
A: **Strangler fig:** put a routing layer in front, move one capability at a time to a new service, and shift traffic gradually.
A: Keep data in sync during the move (CDC or dual reads) and verify with shadow traffic.
A: Retire the old code path only after metrics confirm parity.

ID: api-composition
Q: How do you query data owned by several services without a shared database?
A: **API composition:** a gateway/BFF calls each service and joins in memory; simple, but latency is the slowest call and failures multiply.
A: **CQRS read model:** subscribe to events and maintain a denormalised view; fast reads, eventual consistency.
A: Choose by freshness need and read volume.
```

#### T09 Observability and Ops
```
ID: burn-rate-alerts
Q: What is a burn-rate alert?
A: Burn rate is how fast you consume the error budget relative to the SLO window: 1 means exactly on budget, 14 means budget gone in about 2 days of a 30-day window.
A: Page on a high burn over short and long windows together (for example 1h and 5m); ticket on slow burn.
A: This catches fast outages quickly and slow leaks without noisy flapping.

ID: metric-cardinality
Q: Why can a high-cardinality label take down your metrics system?
A: Every unique label combination (user id, request id, URL with ids) creates a new time series; memory and cost explode.
A: Use bounded labels (route template, status class) and put per-request detail in traces or logs.
A: Histograms need buckets chosen for your SLO latency thresholds.

ID: cascading-failure
Q: How does a cascading (metastable) failure start and how do you stop it?
A: A trigger (cache outage, spike) raises latency; retries and queues add load, which keeps the system overloaded even after the trigger is gone.
A: Break the loop: shed load, cap retries, shrink queues, add circuit breakers and graceful degradation.
A: Test with load tests that include failure injection.

ID: load-test-capacity
Q: How do you find the capacity limit of a service before production does?
A: Load test against realistic data and traffic mix, ramping until latency or errors cross the SLO; the knee is your limit.
A: Watch saturation of the first bottleneck (CPU, DB connections, GC, downstream).
A: Keep headroom for a node loss and traffic peaks; repeat after big changes.

ID: kafka-consumer-monitoring
Q: Which signals tell you a Kafka pipeline is unhealthy?
A: **Consumer lag** (and its growth rate), under-replicated partitions, request latency, and rebalance frequency.
A: On the app side: processing time per record, error/DLQ rate, and GC pause time.
A: Alert on lag growth relative to your freshness SLO rather than raw lag.
```

#### T10 Security and Auth
```
ID: bola-idor
Q: What is BOLA/IDOR and how do you prevent it?
A: A user changes an object id in the request (`/orders/123`) and reads someone else's data because only authentication was checked.
A: Enforce **object-level authorization** on every request (owner/tenant check in the query), not just role checks.
A: It is the number one risk in the OWASP API Security Top 10.

ID: jwt-vs-opaque
Q: JWT vs opaque tokens with introspection: how do you choose?
A: **JWT:** verified locally with the public key (JWKS), no network call; revocation waits for expiry.
A: **Opaque:** the server checks a store each time; instant revocation, extra latency and a dependency.
A: Many systems use short-lived JWTs plus revocable refresh tokens.

ID: csrf-cors
Q: What is the difference between CSRF and CORS?
A: **CSRF** tricks a browser into sending authenticated requests with cookies; defend with SameSite cookies and CSRF tokens.
A: **CORS** is the browser policy for which origins may read cross-origin responses; it does not protect the server from being called.
A: Bearer tokens in headers are not auto-sent, so CSRF mostly applies to cookie sessions.

ID: token-storage
Q: Where should a browser app store tokens?
A: Prefer **HttpOnly, Secure, SameSite** cookies, which scripts cannot read, so XSS cannot steal them.
A: localStorage is readable by any injected script.
A: Use short-lived access tokens and rotate refresh tokens.

ID: supply-chain
Q: How do you reduce risk from vulnerable dependencies (Log4Shell-style)?
A: Keep an **SBOM**, run dependency scanning in CI, and pin and update versions regularly.
A: Know which services use a library so a CVE can be triaged quickly.
A: Reduce attack surface: minimal images, no unnecessary network egress.
```

#### T11 JVM and Concurrency
```
ID: generational-zgc
Q: What changed for ZGC in JDK 23 and 24?
A: **JDK 23 (JEP 474):** generational mode became the default for ZGC. **JDK 24 (JEP 490):** the non-generational mode was removed.
A: Generations make ZGC cheaper because most objects die young and are collected without scanning the whole heap.
A: Choose G1 for balanced throughput; ZGC when pause time at large heaps is the top concern.

ID: vt-residual-pinning
Q: After JDK 24, when can a virtual thread still pin its carrier?
A: **JEP 491** fixed pinning in synchronized blocks, so monitors no longer pin.
A: Pinning remains when blocking inside a native frame, class loading, or class initialization.
A: On JDK 21 LTS the old synchronized pinning still applies, so prefer ReentrantLock there; watch the `jdk.VirtualThreadPinned` event.

ID: container-memory
Q: Why does a JVM in a container get OOM-killed even though heap is below limit?
A: The JVM uses memory beyond the heap: metaspace, thread stacks, direct buffers, code cache, GC structures.
A: Size heap as a percentage (`-XX:MaxRAMPercentage`, often 50 to 75%), not a fixed -Xmx near the container limit.
A: Check with Native Memory Tracking.

ID: concurrenthashmap
Q: How does ConcurrentHashMap stay safe under concurrency, and what is it not safe for?
A: Reads are lock-free; writes use CAS and fine-grained locking per bin.
A: Individual operations are atomic; check-then-act sequences are not, so use computeIfAbsent, merge or compute.
A: Keep compute functions short and do not modify the map inside them.

ID: transactional-proxy
Q: Why might Spring's @Transactional not take effect?
A: It works through a proxy, so a call from another method in the same class (self-invocation) bypasses it.
A: It applies to public methods called through the bean, and rolls back only on unchecked exceptions by default.
A: A long transaction holds a DB connection, so never call slow remote services inside it.

ID: kafkaconsumer-thread-safety
Q: Is KafkaConsumer thread-safe, and how do you process messages in parallel?
A: No: use one consumer per thread, except `wakeup()`, which may be called from another thread.
A: For parallelism, hand records to a worker pool but commit offsets only after processing completes.
A: Keep polling within `max.poll.interval.ms` or the consumer is kicked out of the group.

ID: completablefuture-pool
Q: What goes wrong with CompletableFuture default executors?
A: Async stages use the shared ForkJoin common pool (about cores-1 threads); blocking calls there starve every other user of the pool.
A: Pass your own bounded executor for IO and add timeouts (`orTimeout`).
A: Handle exceptions explicitly or failures can vanish.
```

#### T12 Classic Designs
```
ID: frequency-capping
Q: How would you implement per-user frequency capping for ads at high QPS?
A: Keep a counter per (user, campaign) with TTL in a low-latency store such as Aerospike or Redis; check it before returning candidates.
A: Update asynchronously from impression events, accepting slight over-delivery.
A: Partition by user id so one user's counters live on one node.

ID: budget-pacing
Q: How does budget pacing work in an ad server?
A: Spread a campaign's daily budget across the day so it does not exhaust in the first hour.
A: Each server tracks local spend and syncs with a central counter periodically, throttling a campaign when its target rate is exceeded.
A: Perfect accuracy is impossible at scale; accept small overspend and reconcile in billing.

ID: impression-dedup
Q: How do you count impressions and clicks accurately for billing?
A: Log events to Kafka with a unique event id; dedupe in a stream processor (keyed state with TTL) or at the sink with idempotent upserts.
A: Filter bot/duplicate clicks and reconcile with a batch job.
A: Keep the real-time counter approximate and the billing ledger authoritative.

ID: concurrent-stream-limit
Q: How would you enforce a limit of N concurrent streams per account in an IPTV/OTT service?
A: Playback sessions register in a fast store (Redis/Aerospike) keyed by account with a heartbeat and TTL.
A: Start-play checks the count atomically (Lua or conditional write); expired sessions free their slot.
A: Decide what happens if the store is down (fail open for UX or closed for licensing).

ID: snowflake-ids
Q: How do you generate unique IDs across many servers?
A: **Snowflake-style:** timestamp bits + worker id + sequence in a 64-bit number; roughly time-ordered, no coordination per ID.
A: Clock going backwards is the risk: refuse to issue IDs until the clock catches up.
A: UUIDv4 is simpler but random, so it hurts B-tree index locality; UUIDv7 is time-ordered.

ID: top-k
Q: How do you compute top-K trending items at scale?
A: Count per key in a stream processor over time windows, keep local top-K per partition, then merge.
A: For huge key spaces use approximate structures such as **count-min sketch** plus a heap.
A: Accept small error in exchange for bounded memory.
```

### Gaps
- No Aerospike-specific cards because no Aerospike documentation was consulted; suggest a separate pass (strong consistency mode, namespace/set model, secondary indexes, XDR).
- Proposed-card claims marked [U] in sources are from standard documentation I did not fetch (Kafka producer settings, Mongo concerns, Debezium, SameSite, Spring proxy behaviour); verify before release. In `top-k`, `snowflake-ids`, `cascading-failure` the claims are general engineering knowledge without a fetched source.
- Interview frequency ranking is judgement, not data.

## Q4. Ordering, difficulty and "why / what breaks" framing

### Takeaway
Within each deck the order is already roughly basic to advanced, but difficulty is flat (all medium, all textbook). Adding failure-mode cards and the Kafka/Cassandra/Redis specifics would lift the decks to senior level.

### Cited Findings
- Failure-mode-first framing is what the Amazon Builders' Library and Google SRE book use (retries, cache outage, cascading failure), so questions phrased as "what breaks" map to authoritative sources. — [Amazon retries](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter) [F]; [SRE cascading failures](https://sre.google/sre-book/addressing-cascading-failures/) [F]

### Inferences
- Suggested order tweaks: T01 move `interview-framework` last as is, put `availability-nines`/`back-of-envelope` first; T03 put `isolation-levels` before `replication`; T04 put `cap-theorem` -> `quorum` -> `eventual-vs-strong` -> `consensus` -> `clocks` -> `split-brain` -> `pacelc` (PACELC late); T05 put `kafka-model` -> `partition-key` -> `delivery-semantics` -> `rebalance` -> `consumer-lag` -> `dlq-retry` -> `kafka-vs-rabbitmq`; T11 put `generational-zgc`/`vt-residual-pinning` next to `gc-basics`/`virtual-threads`.
- Re-phrase as "what breaks": `stateless-services`, `cache-layers`, `gateway-bff`, `connection-pool` ("what happens when you raise the pool to 200?"), `eventual-vs-strong`, `kafka-vs-rabbitmq` ("what would make you regret choosing Kafka?").
- Add a difficulty tag or a second deck tier ("senior") for the proposed cards on tombstones, KIP-848, fencing, metastable failure and residual pinning.
- Highest-priority to ship first (impact on the user's stack): `kafka-durability-acks`, `kafka-isr`, `kafka-transactions`, `kip-848`, `cassandra-data-modeling`, `tombstones`, `tunable-consistency`, `lww-timestamps`, `redis-noeviction`, `redis-big-keys`, `frequency-capping`, `budget-pacing`, `vt-residual-pinning`, `generational-zgc`.

### Gaps
- Without learner performance data from the app, difficulty ordering is a judgement; consider tracking per-card miss rate.

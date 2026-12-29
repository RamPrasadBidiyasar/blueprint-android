# Senior backend interview: messaging/Kafka, API reliability, traffic control, microservice patterns, observability

Method note: primary sources (Kafka KIPs, Confluent docs, AWS Builders' Library, Stripe, Google SRE, microservices.io, Fowler, Brandur) were fetched. Apache's own documentation page (kafka.apache.org/documentation) only returned a redirect stub, so Kafka design claims come from Confluent docs and KIPs instead. "Interview frequency" evidence is weak: only community prep guides surfaced (golinuxcloud, DEV Community, datavidhya, hyring — all low-authority listicles). Frequency ranking below is therefore Inference, not measured data.

## 1. Kafka depth (exactly-once, ordering, acks/ISR, rebalancing, lag, retention/compaction)

### Takeaway
Kafka questions at senior level are about precise guarantees and their limits: acks=all only protects you together with min.insync.replicas, idempotence is per-partition/per-producer-session, EOS holds only inside Kafka (read-process-write), ordering is per partition, and rebalance protocol evolution (eager -> cooperative -> KIP-848) is the favoured depth probe.

### Cited Findings
**Replication / durability**
- ISR is a dynamic set of replicas caught up with the leader; a follower that fails, stalls or lags (replica.lag.time.max.ms) is dropped. A message is "committed" once all in-sync replicas have it. — [Confluent replication docs](https://docs.confluent.io/kafka/design/replication.html)
- acks=0: no wait; acks=1: leader local write only; acks=all: acked after the full current ISR has written. min.insync.replicas is a topic-level setting. — [Confluent replication docs](https://docs.confluent.io/kafka/design/replication.html)
- Unclean leader election: if all ISR replicas are gone, choose between waiting for an ISR replica (consistency, less availability) or electing an out-of-sync replica (availability, may lose committed messages). Default favours consistency since 0.11.0.0. — [Confluent replication docs](https://docs.confluent.io/kafka/design/replication.html)
- Committed messages are not lost as long as at least one replica broker of the partition stays alive (the guarantee is conditional). — [Confluent delivery semantics](https://docs.confluent.io/kafka/design/delivery-semantics.html)
- Producer defaults changed in 3.0 per KIP-679: enable.idempotence false->true, acks 1->all. Producers on 3.0+ against brokers <2.8 need IDEMPOTENT_WRITE ACL or idempotence off; topics with message format <V2 need upgrade or idempotence off. Note: KIP page itself says "planned"; I did not verify the 3.0 release notes. — [KIP-679](https://cwiki.apache.org/confluence/display/KAFKA/KIP-679%3A+Producer+will+enable+the+strongest+delivery+guarantee+by+default)

**Exactly-once / idempotence / transactions**
- Default delivery is at-least-once. At-most-once = disable retries and commit offsets before processing. — [Confluent delivery semantics](https://docs.confluent.io/kafka/design/delivery-semantics.html)
- Idempotent producer: broker-assigned producer ID + sequence numbers dedupe retried batches (since 0.11). Consumer isolation.level default is read_uncommitted; read_committed hides aborted/open transactions. — [Confluent delivery semantics](https://docs.confluent.io/kafka/design/delivery-semantics.html)
- Idempotence = exactly-once per partition (no dup, no loss, in order); does not extend across partitions alone. Sequence state is persisted in the replicated log so a new leader can still dedupe. — [Confluent EOS blog](https://www.confluent.io/blog/exactly-once-semantics-are-possible-heres-how-apache-kafka-does-it/)
- Transactions: atomic multi-partition writes; consumer offsets committed in same transaction as output gives end-to-end EOS for consume-transform-produce; transactional.id persists producer identity across restarts (zombie fencing); transaction log is an internal Kafka topic managed by a transaction coordinator. — [Confluent EOS blog](https://www.confluent.io/blog/exactly-once-semantics-are-possible-heres-how-apache-kafka-does-it/)
- Limits stated by Confluent: EOS is end-to-end only if app state is consistent with committed offsets; in Kafka Streams side effects (RPC, external stores) are not covered; non-deterministic ops guarantee only "a legal output"; larger transactions raise latency for read_committed consumers (commit.interval.ms trade-off). 2017 numbers: ~3% throughput drop vs acks=all single in-flight, ~20% vs default at-most-once; Streams EOS 15-30% drop (dated). — [Confluent EOS blog](https://www.confluent.io/blog/exactly-once-semantics-are-possible-heres-how-apache-kafka-does-it/)
- Systems claiming exactly-once may ignore external producer/consumer failures. — [Confluent delivery semantics](https://docs.confluent.io/kafka/design/delivery-semantics.html)

**Rebalancing**
- Eager: all partitions revoked before rejoin (stop-the-world). Cooperative incremental (KIP-429): two rounds; only partitions that must move are revoked; needs a sticky assignor, otherwise degrades to eager-like behaviour. Pain is worst for stateful consumers (Streams). — [KIP-429](https://cwiki.apache.org/confluence/display/KAFKA/KIP-429%3A+Kafka+Consumer+Incremental+Rebalance+Protocol)
- Static membership (KIP-345) targets rolling bounces/scale-out to avoid rebalances. — [KIP-429](https://cwiki.apache.org/confluence/display/KAFKA/KIP-429%3A+Kafka+Consumer+Incremental+Rebalance+Protocol)
- KIP-848 (next-gen protocol): server-side coordination via heartbeats, declarative assignment, each member reconciles independently (revoke -> ack -> assign), no group-wide JoinGroup/SyncGroup barrier; server assignors range and uniform; GA server-side in Kafka 4.0; client-side assignor APIs not implemented; off-by-default behind a flag at time of KIP text (verify current default for your client/broker version). — [KIP-848](https://cwiki.apache.org/confluence/display/KAFKA/KIP-848%3A+The+Next+Generation+of+the+Consumer+Rebalance+Protocol)
- Community: guides claim cooperative-sticky "is the default"; treat with caution (the default assignor list is client-version dependent; I did not verify). — [DEV guide](https://dev.to/gowthampotureddi/apache-kafka-interview-questions-for-data-engineers-topics-partitions-consumer-groups--2n3f) (weak, community)

**Compaction / retention**
- Compaction preserves order and offsets; a reader from offset 0 sees at least the last value per key. Tombstone = key + null value; kept for delete.retention.ms (default 24h); a consumer slower than that may miss deletes. Active segment never compacted. Multiple records per key may coexist (non-deterministic timing); max.compaction.lag.ms is not a hard deadline; compacted topics need keys; min.cleanable.dirty.ratio gates compaction. — [Confluent log compaction](https://docs.confluent.io/kafka/design/log_compaction.html)

**Ordering / lag (community only)**
- Prep guides stress "ordering only within a partition; same key -> same partition", and define lag as log-end offset minus committed offset (JMX/Burrow). — [DataVidhya/golinuxcloud/DEV results via search](https://www.golinuxcloud.com/kafka-interview-questions/) (weak, community)

### Inferences (interview Qs and probes — from the cited facts plus general knowledge; not frequency-measured)
Likely recurring questions and the strong-answer points:
1. "Make Kafka never lose data?" -> acks=all + replication.factor>=3 + min.insync.replicas=2 + unclean.leader.election=false + idempotent producer + manual commit after processing. Trap: "acks=all alone is enough" (with ISR shrunk to 1, acks=all equals acks=1, which is why min.insync.replicas exists). Trap: min.insync.replicas=RF makes one broker loss halt writes (NotEnoughReplicas); trade-off is availability vs durability.
2. "Is Kafka exactly-once?" -> Only for Kafka-to-Kafka read-process-write via transactions + read_committed; side effects (DB, HTTP) need idempotent consumers/outbox/dedupe keys. Trap: saying "EOS = idempotent producer"; idempotence does not cover producer restart (new PID) unless transactional.id, nor multi-partition atomicity.
3. "How to keep ordering?" -> per-partition only; key by entity; idempotence keeps order with retries (max.in.flight<=5 under idempotence); trap: increasing partitions changes key->partition mapping; retries without idempotence reorder; consumer-side parallel processing (thread pool) breaks order; hot-key skew.
4. "Consumer lag growing — debug?" -> separate produce rate vs consume rate; slow processing vs max.poll.interval.ms rebalance loops; partitions < consumers (idle consumers); skewed partition; GC; downstream slowness; remedy: scale partitions/consumers, batch, async with per-key ordering, DLQ for poison messages. Alert on lag trend/time-lag, not absolute count.
5. "Rebalance storms?" -> causes: slow poll loop, session.timeout/heartbeat, deploys; mitigations: cooperative-sticky, static membership (group.instance.id), tuning max.poll.records/interval, KIP-848 where available. Senior probe: explain eager vs cooperative vs KIP-848 and why the group barrier is the problem.
6. "Offset commit strategies / at-least-once vs at-most-once"; commit-after-process, idempotent handler; poison pill/DLQ/retry topics (non-blocking retries break ordering).
7. "Compaction vs delete retention; use cases (changelog, CDC state, latest-value table)"; traps: compaction is not immediate, not "one record per key", tombstones expire, can't compact keyless.
8. "Partition count choice?" -> throughput target / per-partition throughput, consumer parallelism ceiling, cannot decrease, key remapping, broker file handles/recovery time (general knowledge, unsourced).
9. "Kafka vs RabbitMQ/SQS": log vs queue, replay, ordering, consumer groups (general; unsourced).
10. Ad-tech/IPTV angle: dedupe of impression/beacon events, late events, exactly-once billing counts — prefer idempotent keys + dedupe window over relying on EOS.

Commonly oversimplified/wrong claims: "Kafka guarantees exactly-once" (conditional); "acks=all means all replicas" (means all in-sync replicas); "ordering is guaranteed in a topic"; "more partitions always = more throughput"; "cooperative rebalancing removes rebalances" (it reduces revocation); "compaction keeps exactly one record per key".

### Gaps
- Apache Kafka official docs page not retrievable (redirect stub); high watermark / leader epoch / ISR shrink details and exact current config defaults (min.insync.replicas default 1, max.in.flight limit 5 with idempotence, KIP-848 default-on status for Kafka 4.x) were not verified from a primary source.
- KRaft vs ZooKeeper, tiered storage, KIP-890 (transactions v2) not researched.
- No quantitative interview-frequency data found; only community listicles.

## 2. API design and reliability (idempotency, retries, timeouts, circuit breakers, pagination)

### Takeaway
Seniors are expected to treat retries as dangerous by default: bounded, jittered, single-layer, budgeted, and only on idempotent operations, with timeouts chosen from downstream latency percentiles and propagated deadlines. Idempotency keys must be designed as a persisted state machine, not just a cache.

### Cited Findings
- Timeouts on every remote call (connect + request); pick a downstream percentile (example p99.9) matching an acceptable false-timeout rate; connection setup counted against timeout caused false timeouts after deploys. — [AWS Builders' Library](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter)
- Retry amplification: 5 layers x 3 retries -> ~243x load on a failing DB; retry at a single layer. Exponential backoff plus jitter to desynchronize; token-bucket retry budget (in AWS SDK since 2016); retry side-effecting calls only if idempotent (e.g., EC2 RunInstances client token); "retries are selfish". — [AWS Builders' Library](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter)
- Circuit breakers: AWS cautions they add modal behaviour that is hard to test and can slow recovery; prefers local retry limits/budgets. — [AWS Builders' Library](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter) (contrast: many interview guides present them as a default)
- Google SRE: randomized exponential backoff always; per-request retry limit and server-wide retry budget (example 60/min); 3 retries x 4 layers = 64 attempts at DB; do not retry permanent errors; propagate deadlines (remaining time) down the call tree and cancel doomed work. — [Google SRE cascading failures](https://sre.google/sre-book/addressing-cascading-failures/)
- Idempotency-key design (Brandur/Stripe style): persist key with request method/path/params; atomic phases split at each external mutation; recovery-point label updated in same transaction; reject key reuse with different params; store final response and replay it; unique on (user, key); locked_at for in-flight with 409 on concurrent/in-progress; keys expire (~24-72h) via reaper. — [Brandur](https://brandur.org/idempotency-keys)

### Inferences
Recurring questions and strong points:
- "Design idempotent payment/create-order API": client-generated key header, store-then-process in same DB txn as business write, unique constraint, replay stored response, TTL, same key+different body -> error, concurrency lock. Trap: Redis SETNX dedupe without atomic link to the DB write (crash between side effect and key store). Follow-up: idempotency of the downstream call (pass derived key).
- "Which HTTP methods are idempotent?" GET/PUT/DELETE yes, POST no (unless key), PATCH depends. Trap: DELETE second call returns 404 vs 204 — idempotent in effect, not response.
- "Retry strategy": exponential backoff + full jitter + cap + budget + retry only on 5xx/timeouts/429 with Retry-After; not 4xx; single layer. Trap: retrying timeouts of non-idempotent calls.
- "Timeouts vs deadlines; what if downstream is slow?": timeout < caller's timeout; deadline propagation; bulkheads/thread-pool isolation; hedged requests (unsourced).
- "Circuit breaker states closed/open/half-open": know the AWS counterpoint (modal behaviour) and when useful (fast-fail to a failing dependency, with fallback); trap: breaker threshold on low traffic, shared breaker across endpoints.
- "Pagination": offset vs cursor/keyset; offset is O(n) skip and unstable under inserts, cursor stable and fast but no random page jump; opaque cursors, composite sort key tiebreaker, total counts are expensive. (General knowledge; no primary source fetched.)
- Also commonly asked: API versioning, 429/Retry-After, PUT vs PATCH, ETag/If-Match optimistic concurrency, error model (RFC 9457) — not researched.

### Gaps
- No primary source fetched for pagination (keyset vs offset), API versioning, RFC 9110 idempotent-methods text, or Stripe's idempotency doc; pagination points above are unsourced general knowledge.
- No data on how often these questions appear.

## 3. Traffic control (rate limiting, load balancing, backpressure)

### Takeaway
The standard rate-limiter answer is token bucket per key in Redis (atomic via Lua), fail-open by default, with explicit 429 behaviour; the senior differentiator is layering (request-rate, concurrency, load shedding) and discussing failure modes.

### Cited Findings
- Stripe's four limiters: request rate limiter (most important, start here, allows bursts), concurrent-requests limiter (protects CPU-heavy endpoints), fleet-usage load shedder (reserve capacity for critical endpoints, 503 for non-critical), worker-utilization load shedder (last defense, sheds lowest priority first, gradually to avoid oscillation). — [Stripe](https://stripe.com/blog/rate-limiters)
- Stripe uses token bucket per user backed by Redis; recommends failing open on bugs/Redis outage, actionable errors (429 vs 503), kill switches/feature flags, metrics/alerts, dark-launching limiters before enforcing. — [Stripe](https://stripe.com/blog/rate-limiters)
- Community: Redis Lua makes read-decide-write atomic; token bucket permits bursts; sliding-window log is exact but memory-heavy, sliding-window counter is O(1) but approximate; use Redis server clock to avoid app-node clock skew; fail-open vs fail-closed is the probed decision; middle ground is bounded local in-memory limiter behind a breaker. — [search-result aggregate of sluice-limiter/PyPI, Limitron blog](https://pypi.org/project/sluice-limiter/) (weak: library docs/blogs)
- Google SRE: load shedding (503 on in-flight/CPU/queue thresholds, LIFO/CoDel), graceful degradation, keep queues short (~50% of thread pool for steady traffic), exercise degraded modes regularly. — [Google SRE](https://sre.google/sre-book/addressing-cascading-failures/)

### Inferences
Recurring questions: "Design a rate limiter" (algorithms: fixed window [boundary 2x burst], sliding log, sliding counter, token bucket, leaky bucket); "distributed limiting" (central Redis vs local with periodic sync vs sharded by key; Lua/atomicity; hot keys; latency of extra hop; clock skew); "fail-open vs closed" (default fail-open for availability, fail-closed for abuse/cost-critical or security endpoints like login); "rate-limit key choice" (API key/user/IP/tenant; NAT issues); response headers (429, Retry-After, X-RateLimit-*). Backpressure: bounded queues, reactive streams demand signalling, reject early vs buffer, Kafka consumer pause()/max.poll.records, load shedding vs rate limiting (per-client fairness vs protecting the server). Load balancing: L4 vs L7, round-robin vs least-connections vs consistent hashing, health checks, connection draining, power-of-two-choices (unsourced). Trap: rate limiting ≠ load shedding; per-instance limiters multiplied by instance count; retries from clients defeat limiters without backoff.

### Gaps
- No primary sources on load-balancing algorithms, backpressure (Reactive Streams), or Redis Lua script details; Cloudflare/Figma sliding-window write-ups not fetched.

## 4. Microservice patterns (saga, outbox, CQRS, event sourcing)

### Takeaway
Interviewers want you to know these patterns' failure modes (no isolation in sagas, duplicate publication from outbox, eventual consistency in CQRS) and when NOT to use them.

### Cited Findings
- Saga: sequence of local transactions across services without 2PC; choreography (events trigger next step, no controller) vs orchestration (orchestrator commands participants); compensating transactions must be designed explicitly (no automatic rollback); lacks ACID isolation so anomalies need countermeasures; also needs atomic DB-update + publish (outbox/event sourcing) and a way to tell client the outcome. — [microservices.io saga](https://microservices.io/patterns/data/saga.html)
- Outbox: write message to outbox table in same local txn as business data; separate relay publishes (polling publisher or transaction-log tailing/CDC); messages sent iff txn commits, in order; relay may publish duplicates (crash after publish before marking) so consumers must be idempotent; drawback: developers can forget to write the event. — [microservices.io outbox](https://microservices.io/patterns/data/transactional-outbox.html)
- CQRS (Fowler): "for most systems CQRS adds risky complexity"; apply per bounded context only; avoid when read/write models overlap or when a reporting DB solves the query load; implies eventual consistency; worth it for complex domains or very different read/write scale. — [Fowler](https://martinfowler.com/bliki/CQRS.html)

### Inferences
- Likely questions: "Order/payment/inventory saga — design it; what if compensation fails?" (retry compensation idempotently, make steps retryable, pivot transaction, manual/DLQ escalation); choreography vs orchestration trade-off (coupling/cyclic dependencies vs central SPOF/complexity); "dual-write problem" -> outbox + CDC (Debezium) vs polling; outbox ordering per aggregate and Kafka partition key = aggregate id; inbox/idempotent consumer table; "2PC vs saga"; "event sourcing: replay, snapshots, schema/upcasting, GDPR deletion, rebuild projections, eventual consistency read-your-writes issue"; "event sourcing is not event-driven messaging and CQRS does not require ES". Trap: claiming saga gives atomicity/isolation; claiming outbox gives exactly-once end-to-end (it gives at-least-once + idempotent consumer = effectively-once).
- Event sourcing and CDC/Debezium points are unsourced general knowledge.

### Gaps
- Event sourcing page (microservices.io / Fowler) not fetched; no sourced data on snapshots, upcasting, GDPR crypto-shredding, Debezium specifics, or semantic-lock/commutative-update countermeasure details.

## 5. Observability and operations (SLOs, alerting, deployments, incidents)

### Takeaway
Senior answer: SLO-driven alerting with multi-window multi-burn-rate rules rather than raw thresholds or `for:` durations, and deployment safety via canary/rollback with error-budget policy.

### Cited Findings
- Alert quality attributes: precision, recall, detection time, reset time. — [Google SRE Workbook](https://sre.google/workbook/alerting-on-slos/)
- Short-window thresholds have poor precision (0.1% errors for 10 min burns only ~0.02% of a monthly budget); long windows have poor reset time (36h alert lingers); `for:` clauses hurt recall and detection and are recommended against; single burn-rate misses fast burns. — [Google SRE Workbook](https://sre.google/workbook/alerting-on-slos/)
- Recommended for 99.9% SLO: page at burn 14.4 (1h long / 5m short, 2% budget), page at burn 6 (6h/30m, 5%), ticket at burn 1 (3d/6h, 10%); short window = 1/12 of long; fire only when both exceed. Caveat: low-traffic services need synthetic traffic/aggregation; very high SLOs need canarying. — [Google SRE Workbook](https://sre.google/workbook/alerting-on-slos/)
- Graceful degradation/load shedding must be exercised regularly because rarely used modes break silently. — [Google SRE](https://sre.google/sre-book/addressing-cascading-failures/)

### Inferences
Likely questions: SLI vs SLO vs SLA; error budgets and what to do when exhausted (freeze features); "what do you alert on" (symptoms/user impact over causes; golden signals; RED/USE); p99 vs average; deployment strategies (rolling, blue/green, canary, feature flags, DB migration expand/contract, rollback criteria); incident handling (mitigate first, comms, blameless postmortem, action items); Kafka-specific: alert on consumer time-lag trends, under-replicated partitions, ISR shrink. Trap: alerting on CPU; averaging latencies; rollbacks that are incompatible with schema changes. Deployment and incident topics here are unsourced general knowledge.

### Gaps
- Not fetched: SRE book chapters on SLOs/postmortems/incident management, DORA metrics, canary-analysis sources; no sourced content for deployment strategies or incident command.

## Cross-cutting: source quality
- Strong/primary: KIP-429, KIP-679, KIP-848, Confluent design docs, AWS Builders' Library, Stripe, Google SRE, microservices.io, Fowler, Brandur.
- Weak/community: golinuxcloud, DEV Community, datavidhya, hyring, wecreateproblems, PyPI/Medium/levelup rate-limiter write-ups; these were only seen as search snippets, not read.
- Not found: Hello Interview, ByteByteGo, interviewing.io, System Design Primer pages (not fetched due to call budget).

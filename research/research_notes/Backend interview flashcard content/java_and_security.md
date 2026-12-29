# Senior Java Backend Interviews: JVM/Concurrency, Spring/Reactive, and Security/Auth (Java 17-25, as of late 2026)

Method note: primary sources (OpenJDK JEPs, Oracle docs, Spring docs, RFC 9700, OWASP cheat sheets) were fetched and are cited. Interview-frequency claims are NOT backed by hard data: the only frequency evidence found is prep-site content (weak, see Gaps). Items marked [GK] are my general knowledge, not verified in this session; verify before putting on a flashcard. Frequency rankings are my judgement, not measured.

## 1. What are the 10-15 most frequent JVM/concurrency questions, and what do strong answers contain?

### Takeaway
Prep guides agree that senior rounds center on concurrency (locks, deadlocks, ThreadLocal, async), the Java Memory Model (volatile is not atomic), JVM internals/GC tuning/leak diagnosis, and, since 2024, virtual threads. Below is a judgement-ranked list with strong-answer points, traps and follow-ups, grounded in primary docs where possible.

### Cited Findings (supporting facts)
- Prep-site claims of what is asked: senior (5+ yr) interviews cover lock strategies, deadlocks, ThreadLocal, async flows; virtual threads described as asked "in every senior-level interview" by one author; volatile does not give atomicity; JVM internals, GC tuning, profiling, leak diagnosis expected; virtual threads not faster for CPU-bound is a common follow-up — [web search digest of 2025-26 prep guides](https://www.techinterview.org/post/3233460836/java-interview-questions-advanced/), [hackajob guide](https://hackajob.com/talent/technical-assessment/java-technical-interview-preparation-guide). WEAK: vendor/prep content, anecdotal.
- Virtual threads (JEP 444, final in JDK 21): provide scale (throughput), not speed; do not pool them; limit concurrency with semaphores; avoid ThreadLocal caching of expensive objects; help with thousands+ of mostly-waiting tasks; CPU-bound work gains nothing beyond core count; scheduler is a FIFO work-stealing ForkJoinPool, parallelism defaults to available processors (`jdk.virtualThreadScheduler.parallelism`, `maxPoolSize`) — [JEP 444](https://openjdk.org/jeps/444).
- Oracle guide: virtual threads improve throughput not latency; write blocking synchronous style; `Executors.newVirtualThreadPerTaskExecutor()`; rule of thumb ~10,000+ concurrent virtual threads before benefit; convert tasks not threads; `Semaphore(10)` replaces `newFixedThreadPool(10)`; connection pools already act as semaphores; `ThreadLocal<SimpleDateFormat>` is an anti-pattern; pinning when in `synchronized` or native/foreign call; JFR `jdk.VirtualThreadPinned` on by default with 20 ms threshold — [Oracle Java 21 virtual threads](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html).
- JEP 491 (JDK 24): virtual threads can unmount while blocked in `synchronized`, on monitor acquisition and in `Object.wait()`; resume possibly on a different carrier; `jdk.tracePinnedThreads` removed; JFR `VirtualThreadPinned` stays for remaining cases; remaining pinning: blocking during class loading/symbolic resolution, in class initializers, waiting for another thread's class init, and native code that calls back into Java and blocks — [JEP 491](https://openjdk.org/jeps/491).
- Structured concurrency: JEP 505 (fifth preview, JDK 25), still preview (`--enable-preview`); `StructuredTaskScope` created via static `open(...)`, not constructors; `Joiner` policies (`anySuccessfulResultOrThrow`, `allSuccessfulOrThrow`, `awaitAll`, `allUntil`); `fork` returns `Subtask` not `Future`; JEP 525 listed as sixth preview — [JEP 505](https://openjdk.org/jeps/505).
- Scoped Values finalized in JDK 25 (JEP 506): immutable, bound for a `run`/`call`, inherited by `StructuredTaskScope` children without copying; ThreadLocal not deprecated — [JEP 506](https://openjdk.org/jeps/506).
- ConcurrentHashMap (Javadoc): `get` does not block; update happens-before a later retrieval of that key; no null keys/values (NPE); `size()`/`isEmpty()` are estimates under concurrent update (not for program control); `mappingCount()` returns long; iterators weakly consistent, no ConcurrentModificationException; `computeIfAbsent` function must be short, must not modify the map, invoked at most once, other updates may block meanwhile; resize at ~0.75 load factor; many identical hashCodes degrade performance, Comparable keys help tie-breaking — [CHM Javadoc 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html).
- ConcurrentHashMap implementation (JDK 8+): CAS into empty bin, `synchronized` on bin head node otherwise, per-bin locking, treeification of long bins. NOT on the Javadoc page [GK; confirm in JDK source `ConcurrentHashMap.java`].
- G1 tuning: use defaults; set `-Xmx` and optionally `-XX:MaxGCPauseMillis`; do not fix young gen size (`-Xmn`, `NewRatio`) because it "practically disables pause-time control"; humongous objects need contiguous regions, can trigger Full GC, fix via `-XX:G1HeapRegionSize` or bigger heap; evacuation failure precedes Full GC, remedies: lower old-gen allocation rate, bigger heap, more `ConcGCThreads`; IHOP is adaptive (`-XX:-G1UseAdaptiveIHOP -XX:InitiatingHeapOccupancyPercent`, `G1ReservePercent`); mixed GC knobs `G1MixedGCCountTarget`, `G1MixedGCLiveThresholdPercent`, `G1HeapWastePercent`; logging `-Xlog:gc*=debug` — [Oracle G1 tuning guide (JDK 21)](https://docs.oracle.com/en/java/javase/21/gctuning/garbage-first-garbage-collector-tuning.html).
- Generational ZGC: JEP 439 delivered JDK 21 (opt-in `-XX:+UseZGC -XX:+ZGenerational`) — [JEP 439](https://openjdk.org/jeps/439); JEP 474 (JDK 23) made generational the default, deprecated non-generational and the `ZGenerational` flag — [JEP 474](https://openjdk.org/jeps/474); JEP 490 (JDK 24) removed non-generational mode, `ZGenerational` obsolete (warns, will eventually cause startup failure) — [JEP 490](https://openjdk.org/jeps/490). So on JDK 24/25 `-XX:+UseZGC` alone = generational.

### Ranked question list (ranking = my judgement; items marked [GK] need doc verification)
1. **Explain volatile, happens-before, and the Java Memory Model.** Strong: volatile gives visibility + ordering (a write happens-before subsequent reads), not atomicity (`count++` is read-modify-write; use `AtomicInteger`/`LongAdder`/lock). Mention other HB edges: monitor unlock->lock, `Thread.start/join`, final-field freeze, concurrent collection put->get (CHM doc above). Traps: "volatile makes it thread-safe"; double-checked locking requires volatile [GK]. Follow-ups: safe publication, why `LongAdder` beats `AtomicLong` under contention [GK].
2. **synchronized vs ReentrantLock (and ReadWriteLock/StampedLock).** Strong: Lock adds tryLock, timed/interruptible lock, fairness, multiple Conditions; always unlock in finally; `synchronized` is simpler, auto-released. Senior twist: virtual-thread pinning — pre-JDK 24 prefer ReentrantLock around blocking I/O; JDK 24+ synchronized no longer pins on monitors (JEP 491). Trap: saying "always replace synchronized with ReentrantLock" is now outdated. Follow-ups: StampedLock optimistic read not reentrant [GK].
3. **Thread pools / ExecutorService sizing and rejection.** Strong: `ThreadPoolExecutor` core/max/queue semantics (threads beyond core are created only after the queue is full [GK]); unbounded queue makes max meaningless; rejection policies; CPU-bound ~ cores (+1), I/O-bound ~ cores x (1 + wait/compute) or measured with Little's Law [GK]; separate pools per dependency (bulkhead); name threads; shut down gracefully. Traps: `Executors.newFixedThreadPool` has unbounded LinkedBlockingQueue; `newCachedThreadPool` unbounded threads [GK]. 2024+ follow-up: with virtual threads you cap concurrency with Semaphore not pool size (JEP 444).
4. **Virtual threads (Java 21+).** Strong: M:N scheduling onto a ForkJoinPool carrier set; scale not speed; one per task, never pool; semaphores to bound; ThreadLocal caution; pinning history (21-23 synchronized/native pinned; 24+ only class-init/native-callback cases); not for CPU-bound; observability via JFR; reactive vs virtual threads trade-off. Traps: "virtual threads are faster"; "use a virtual-thread pool"; DB connection pool still the bottleneck. Sources: JEP 444, JEP 491, Oracle guide above.
5. **CompletableFuture.** Strong: `supplyAsync` without executor uses ForkJoinPool.commonPool (pass your own executor for blocking work) [GK]; `thenApply` vs `thenCompose` (flatMap) vs `thenCombine`; `allOf` returns Void so collect results manually; exception handling `exceptionally`/`handle`/`whenComplete` and `CompletionException` wrapping; no built-in cancellation propagation/timeout before `orTimeout`/`completeOnTimeout` (Java 9) [GK]. Follow-up: compare with structured concurrency (JEP 505 preview) for fan-out with cancellation of siblings.
6. **ConcurrentHashMap internals.** Strong: see CHM bullets above; Java 7 segments -> Java 8 per-bin CAS/synchronized [GK]; no null; size estimate; `computeIfAbsent` recursion/long-function trap; `compute`/`merge` atomic per key but a compound check-then-put with separate `get`/`put` is not atomic. Follow-up: why `HashMap` in concurrent resize can lose data/loop [GK].
7. **Deadlock, livelock, starvation: detect and prevent.** Strong: lock ordering, tryLock with timeout, minimize lock scope, thread dump (`jstack`/`jcmd Thread.print`) shows "Found one Java-level deadlock" [GK]. Often asked as "debug this code".
8. **GC choice and tuning: G1 vs ZGC vs Parallel/Shenandoah.** Strong: G1 default (JDK 9+) region-based, pause-target driven; start with defaults + heap size + pause goal, never pin young size (Oracle guide); diagnose with GC logs `-Xlog:gc*`; humongous allocation, evacuation failure; ZGC for very low pause/large heaps, generational is only mode in 24+ (JEPs 474/490); latency vs throughput vs footprint trade-off. Trap: "tune with -Xmn/-XX:NewRatio" for G1; citing `-XX:+ZGenerational` as required on JDK 23+. Follow-up: what changed in GC pause when moving to generational ZGC (JEP 474 says some workloads may regress slightly).
9. **Memory leaks: how to find and common causes.** Strong: symptom (old gen grows after full GC, OOM), heap dump (`jcmd GC.heap_dump`, `-XX:+HeapDumpOnOutOfMemoryError`), analyze with MAT/JFR leak profiler and dominator tree [GK]; usual causes: static collections, unbounded caches, ThreadLocal in pooled threads without `remove()` (JEP 506 context), listeners not deregistered, unclosed resources, classloader leaks. Distinguish heap vs metaspace vs native/direct memory [GK].
10. **ThreadLocal pitfalls and ScopedValue.** Strong: leaks in thread pools, inheritance cost with many virtual threads, ScopedValue final in JDK 25: immutable, bounded lifetime, inherited by structured-concurrency children (JEP 506). Also MDC/context propagation across async boundaries [GK].
11. **Atomic classes/CAS, ABA, LongAdder.** [GK] Mostly follow-up to #1.
12. **Producer-consumer / BlockingQueue / Semaphore / CountDownLatch / CyclicBarrier / Phaser.** [GK] Classic live-coding; implement with BlockingQueue or wait/notify.
13. **Immutability, safe publication, final fields, `Thread.interrupt` handling.** [GK]
14. **Structured concurrency and Java 25 status.** Newer; asked by candidates claiming 21+ currency. Strong: it is still preview in 25 (JEP 505, sixth preview JEP 525 exists); `Joiner` replaces ShutdownOnFailure/ShutdownOnSuccess subclasses (this subclass replacement is [GK]; JEP 505 text describes Joiner/open only).
15. **JVM memory areas, JIT, class loading, escape analysis** [GK]. Frequent in generic "JVM internals" rounds; tiered compilation, code cache, metaspace vs PermGen.

### Inferences
- Because JEP 491 removed the main `synchronized` pinning reason, any answer that says "virtual threads + synchronized = bad" must be qualified by JDK version; interviewers on 21 LTS shops still expect the old guidance, on 25 LTS shops the new.
- Virtual threads change the thread-pool-sizing question: the senior answer is "bound by downstream resources (DB pool, rate limits) with a Semaphore" rather than "tune pool size".

### Gaps
- No quantitative frequency data (e.g., Glassdoor counts) retrieved; ranking is judgemental. interviewing.io and Glassdoor not fetched.
- CHM internals (CAS/synchronized/treeification), ThreadPoolExecutor semantics, CompletableFuture common-pool default, and deadlock tooling flagged [GK] were not verified against sources in this session.
- JEP 525 (sixth preview of structured concurrency) was only seen as a link on JEP 505; not fetched, and whether it finalizes in JDK 26/27 is unchecked.

## 2. What Spring/WebFlux/reactive questions come up (blocking in event loop, backpressure, thread model)?

### Takeaway
The recurring cluster is: "why WebFlux scales with few threads", "what breaks if you block the event loop and how to offload", "what is backpressure and what are the overflow strategies", and in 2024+ "WebFlux vs MVC + virtual threads". Spring's own docs steer teams with blocking dependencies to MVC.

### Cited Findings
- MVC assumes blocking and absorbs it with a large thread pool; WebFlux assumes no blocking and uses a small fixed pool of event-loop workers; vanilla WebFlux server ~ one server thread plus workers about equal to CPU cores; WebClient runs on event-loop threads (`reactor-http-nio-*`), shared with Reactor Netty server by default — [Spring Framework WebFlux overview](https://docs.spring.io/spring-framework/reference/web/webflux/new-framework.html).
- "Mixing blocking I/O and non-blocking I/O in the same context will cause runtime issues"; `publishOn` moves work to another scheduler, but offloading blocking calls means "not making the most of" the stack — same page.
- Backpressure: lets a subscriber control the rate; "If a publisher cannot slow down, it has to decide whether to buffer, drop, or fail"; all Reactor operators support non-blocking backpressure — same page.
- Reactive "generally do[es] not make applications run faster"; benefit is scaling with fixed threads and less memory, visible under latency; with JPA/JDBC "Spring MVC is the best choice"; steep learning curve; don't map Servlet filters or manipulate the Servlet API in WebFlux; operator pipeline code is not invoked concurrently so no need to guard mutable state in it — same page.
- Spring Boot `spring.threads.virtual.enabled=true` (requires Java 21+): auto-configured `AsyncTaskExecutor` becomes virtual-thread `SimpleAsyncTaskExecutor`; scheduler becomes `SimpleAsyncTaskScheduler`, which ignores pooling properties; otherwise `ThreadPoolTaskExecutor` with 8 core threads — [Spring Boot reference, task execution](https://docs.spring.io/spring-boot/reference/features/task-execution-and-scheduling.html). (Page fetched was the current/4.x docs version; confirm against Boot 3.5 docs.)
- Tomcat/Jetty request handling on virtual threads when the property is set (since Boot 3.2): not on the fetched page [GK; verify in Boot web-server docs].
- Reactor code pattern for blocking JDBC: `Mono.fromCallable(...).publishOn(Schedulers.boundedElastic())` (illustrative) — same Spring page context; `boundedElastic` naming is [GK] (docs page mentions "parallel" and "elastic" scheduler roles).

### Likely questions with strong-answer points (my synthesis; judgement-ranked)
1. Why does WebFlux need few threads / how is it different from MVC? Event loop + non-blocking I/O + callbacks; not faster, more scalable per thread (Spring doc).
2. What happens if you call blocking code (JDBC, `Thread.sleep`, `.block()`) on an event-loop thread? Starves all requests on that loop; Reactor can throw "block()/blockFirst()/blockLast() are blocking, which is not supported in thread reactor-http-nio" [GK]; fix with `publishOn/subscribeOn(boundedElastic)` or choose MVC/virtual threads; BlockHound for detection [GK].
3. `subscribeOn` vs `publishOn` [GK; classic]: subscribeOn affects where subscription/source runs, publishOn switches downstream.
4. What is backpressure; strategies? `onBackpressureBuffer/Drop/Latest/Error`, `limitRate`, request(n) [GK names]; trap: "WebFlux automatically has backpressure over HTTP" — backpressure semantic applies within Reactive Streams; over network it relies on TCP flow control [GK].
5. `Mono`/`Flux` are lazy: nothing happens until subscribe; `flatMap` concurrency/ordering vs `concatMap` [GK].
6. WebFlux vs MVC with virtual threads in 2026: pick MVC+virtual threads for blocking-heavy CRUD; WebFlux for streaming, backpressure, very high fan-out; consider team learning curve (Spring doc) [inference].
7. Context propagation (MDC, SecurityContext, tracing) in reactive: Reactor Context vs ThreadLocal [GK].

### Inferences
- Interviewers increasingly ask "would you still choose WebFlux today?"; the safest senior answer cites Spring's own guidance (blocking deps -> MVC) and virtual threads as the alternative, while noting streaming/backpressure as WebFlux's remaining niche.
- Vert.x (user's stack) shares the same rule (never block the event loop; use `executeBlocking`/worker verticles) [GK; not researched here].

### Gaps
- Did not fetch Reactor reference (backpressure operators, `boundedElastic`, BlockHound) or Boot 3.5 web-server docs; those items are [GK].
- No Vert.x docs fetched.

## 3. What security questions do backend candidates get, and what are common wrong answers (JWT revocation, token storage, OAuth flow choice)?

### Takeaway
Expect: choose the correct OAuth2 flow (authorization code + PKCE; implicit and ROPC are out), JWT validation and revocation trade-offs, where to store tokens, password hashing (Argon2id/bcrypt params), mTLS/secrets, OWASP top issues (injection, broken access control, etc.). Common wrong answers: implicit flow for SPAs, "JWT is encrypted", "JWTs can't be revoked so don't use them" without discussing short TTL + refresh rotation/denylist, "just SHA-256 the password".

### Cited Findings
- OAuth security BCP (RFC 9700): implicit grant SHOULD NOT be used; use authorization code (or `code id_token`); public clients MUST use PKCE, confidential clients SHOULD (nonce alternative for OIDC confidential clients); use `S256`; AS MUST support PKCE and reject verifier when no challenge was sent (downgrade protection); redirect URIs MUST be exact-string matched (loopback port exception for native apps); no `http` redirect except loopback; ROPC "MUST NOT be used"; refresh tokens for public clients MUST be sender-constrained or rotated; SHOULD use sender-constrained access tokens (mTLS RFC 8705 or DPoP RFC 9449) — [RFC 9700](https://datatracker.ietf.org/doc/html/rfc9700) (first 100k of 154k characters read).
- OWASP OAuth2 cheat sheet: authorization code + PKCE for all client types; implicit deprecated; no ROPC; PKCE protects authorization codes only, access/refresh tokens need sender-constraining; rotation invalidates the old refresh token to detect replay; resource servers must check audience on every request and restrict by scope; prefer asymmetric client auth (mTLS, `private_key_jwt`) — [OWASP OAuth2 cheat sheet](https://cheatsheetseries.owasp.org/cheatsheets/OAuth2_Cheat_Sheet.html). Page lacked BFF, revocation and SPA storage guidance.
- Password storage: Argon2id preferred, min 19 MiB memory, 2 iterations, parallelism 1 (alternatives 46 MiB/1 iter, 12 MiB/3 iter); scrypt N=2^17, r=8, p=1; bcrypt legacy only, work factor >= 10; PBKDF2-HMAC-SHA256 600,000 iterations (SHA512 220,000; use PBKDF2 only for FIPS); bcrypt 72-byte input limit (enforce max length; pre-hashing is risky: null-byte truncation, password shucking); pepper is a secret kept in vault/HSM, defense in depth, rotating it forces password resets — [OWASP Password Storage cheat sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).
- OWASP Top 10 has a 2025 edition (site redirects to /2025/en); category list not retrieved — [OWASP Top 10](https://top10.owasp.org/).
- JWT cheat sheet fetch returned 404 at the URL tried; JWT-specific claims below are [GK].

### Likely questions with strong-answer points and traps (judgement-ranked; JWT/storage/mTLS items [GK] unless cited)
1. **Which OAuth2 flow for SPA / mobile / service-to-service / server-rendered app?** Strong: auth code + PKCE for user-facing (all client types per RFC 9700/OWASP); client credentials for M2M [GK]; never implicit or ROPC (cited). Traps: "implicit for SPAs", "client secret in SPA". Follow-up: BFF pattern keeping tokens server-side [GK, not verified here].
2. **OAuth2 vs OIDC.** OAuth2 = delegated authorization (access token for APIs); OIDC adds identity layer: ID token (JWT), `nonce`, userinfo, discovery [GK]. Trap: using ID token as API access token; not validating `aud`.
3. **How do you validate a JWT in a resource server?** Verify signature with trusted key from JWKS, pin expected algorithm (reject `none`/alg confusion), check `iss`, `aud`, `exp`/`nbf`, scope — audience check is cited (OWASP OAuth2); the rest [GK]. Spring: `spring-boot-starter-oauth2-resource-server` with `issuer-uri` [GK].
4. **How do you revoke / log out a JWT?** Strong answer: stateless JWTs are valid until `exp`, so use short-lived access tokens + rotating refresh tokens (cited: rotation detects replay), optional denylist by `jti`/session id with TTL, or opaque tokens + introspection (RFC 7662/7009) [GK], sender-constraining to limit stolen-token use (cited). Wrong answers: "just delete it client-side", "JWTs can never be revoked", "use long expiry".
5. **Where to store tokens in a browser?** Debated; localStorage readable by XSS, HttpOnly Secure SameSite cookie mitigates XSS exfiltration but needs CSRF defense; BFF keeps tokens off browser [GK; OWASP OAuth2 sheet gave no storage guidance]. Trap: dogmatic "cookies always safe/localStorage always unsafe".
6. **Password storage.** Argon2id (cited params), bcrypt acceptable legacy with cost >= 10, PBKDF2 600k if FIPS, per-user salt, optional pepper (cited). Wrong: MD5/SHA-x alone, encrypting passwords, reversible storage. Spring: `DelegatingPasswordEncoder` for migration [GK]. Trap: bcrypt silently truncates at 72 bytes (cited).
7. **JWT signed vs encrypted; HS256 vs RS256/ES256.** JWT payload is base64url, readable; JWS signs, JWE encrypts; asymmetric lets resource servers verify without the signing secret [GK]. Wrong: "JWT is encrypted".
8. **mTLS: what and when?** Both sides present certs; used for service-to-service and for certificate-bound tokens (RFC 8705, cited in RFC 9700 as a sender-constraining option); ops concerns: cert rotation, short-lived certs, service mesh (SPIFFE) [GK].
9. **Secrets management.** No secrets in repo/env images/logs; Vault/cloud secret managers, rotation, least privilege, short-lived dynamic creds [GK; no source fetched].
10. **OWASP top issues for backend dev.** Broken access control (IDOR, missing method-level checks), injection (parameterized queries), security misconfiguration, vulnerable components, SSRF, logging failures, insecure deserialization [GK; exact 2025 list not retrieved — verify at top10.owasp.org/2025/en]. Strong answers give a Java/Spring fix per item (`@PreAuthorize`, prepared statements, CSRF, SSRF allowlists).
11. **CSRF/CORS/CSP basics and Spring Security filter chain** [GK].
12. **Refresh token handling.** Rotation with reuse detection or sender-constraint required for public clients (RFC 9700, cited).

### Inferences
- RFC 9700 (published 2025 as BCP 240) is now the authoritative reference; answers citing the older "OAuth 2.0 for browser-based apps" or implicit flow are dated.
- Interviewers for non-security roles reward a coherent trade-off narrative (short TTL + rotation + sender-constraint) more than a single "correct" revocation mechanism.

### Gaps
- OWASP Top 10:2025 category list, JWT cheat sheet, RFC 7636 (PKCE), RFC 8705, RFC 7009/7662 pages were not read (404 or budget); BFF draft not checked. RFC 9700 remaining 54k characters (refresh token section 4.14) unread.
- No real candidate reports on security-question frequency found.

## 4. Which facts are version-sensitive and need checking against current docs?

### Takeaway
Most volatile: virtual-thread pinning (21-23 vs 24+), ZGC default/flag status (21 vs 23 vs 24+), structured concurrency (still preview in 25), scoped values (final in 25), Spring virtual-thread property behavior, OWASP Top 10 edition (2021 vs 2025), and Argon2/PBKDF2 numeric parameters.

### Cited Findings
- Pinning on `synchronized` removed in JDK 24; `jdk.tracePinnedThreads` removed (no effect); remaining class-init/class-load/native-callback pinning — [JEP 491](https://openjdk.org/jeps/491). The JDK 21 guidance (`synchronized` pins, use ReentrantLock, `-Djdk.tracePinnedThreads`) is outdated for 24+ — [Oracle JDK 21 guide](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html).
- ZGC: generational opt-in in 21 (JEP 439); default in 23 (JEP 474); non-generational removed, `ZGenerational` obsolete in 24 (JEP 490) — links above.
- Structured concurrency still preview in JDK 25 (fifth preview, JEP 505, API shape changed from earlier previews: `open` factories and `Joiner`); sixth preview JEP 525 exists — [JEP 505](https://openjdk.org/jeps/505).
- Scoped Values final in JDK 25 (JEP 506); `orElse(null)` no longer accepted — [JEP 506](https://openjdk.org/jeps/506).
- Virtual threads final in JDK 21 (previews 19, 20) — [JEP 444](https://openjdk.org/jeps/444).
- Spring Boot virtual-thread property needs Java 21+; executor/scheduler auto-config changes (checked against current docs page; Boot 3.5 may differ) — [Spring Boot docs](https://docs.spring.io/spring-boot/reference/features/task-execution-and-scheduling.html).
- Password parameters from OWASP cheat sheet are current as fetched and drift over time — [OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).
- OWASP Top 10 moved to a 2025 edition — [OWASP](https://top10.owasp.org/).

### Inferences
- A flashcard should always carry a "since JDK N" tag. Suggested "verify before publishing" list: JEP 525 status/target; whether LTS JDK 25 changed any GC defaults; Boot 3.5 behavior of `spring.threads.virtual.enabled` for Tomcat; exact OWASP 2025 list; ThreadPoolExecutor/CHM details tagged [GK].

### Gaps
- Not checked: JDK 26+ changes (current date Nov 2026), Spring Boot 3.5 vs 4.x differences, Vert.x 5 specifics.

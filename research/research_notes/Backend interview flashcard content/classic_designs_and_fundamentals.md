# Classic system design questions and fundamentals for senior backend interviews (ad-tech / streaming focus)

Research scope note: about 15 tool calls. No source gives a measured frequency ranking of interview questions; the ranking below is an inference from the Hello Interview catalogue (difficulty-labelled, no popularity labels), the System Design Primer list, and low-quality listicles. Treat any "rank" as my judgement, not data.

## Which 15-20 design questions appear most in 2024-2026 senior backend loops, and what must a strong answer include?

### Takeaway
No authoritative frequency data exists; the stable "canon" is URL shortener, rate limiter, news feed, chat, notifications, distributed cache, KV store, crawler, top-K, payments, ride-hailing, video streaming, file storage, ad click aggregation. Hello Interview's catalogue and the System Design Primer are the best proxies. Ad click aggregation and a YouTube-style design are directly relevant to the user's domain.

### Cited Findings
- Hello Interview publishes 32 problem breakdowns. Easy: Bitly, Dropbox, Yelp, Local Delivery. Medium: Ticketmaster, Instagram, FB News Feed, Tinder, LeetCode, WhatsApp, Strava, Distributed Cache, Rate Limiter, Online Auction, YouTube, Job Scheduler, FB Live Comments, News Aggregator, Price Tracking, Notification System. Hard: YouTube Top K, Uber, Robinhood, Google Docs, Web Crawler, Ad Click Aggregator, FB Post Search, Payment System, Metrics Monitoring, Online Chess, ChatGPT, Flash Sale. The page shows difficulty labels only, no popularity labels — [Hello Interview answer keys](https://www.hellointerview.com/learn/system-design/answer-keys/overview)
- System Design Primer worked questions: Pastebin/Bit.ly, Twitter timeline and search (or Facebook feed), web crawler, Mint.com, social network data structures, key-value store for a search engine, Amazon sales ranking by category, scaling to millions of users on AWS. OO questions include LRU cache, hash map, parking lot, chat server — [System Design Primer](https://github.com/donnemartin/system-design-primer)
- Third-party listicles name URL shortener, chat (WhatsApp/Slack), Instagram, FB newsfeed, Google Maps, Google Drive, YouTube and Netflix-style streaming as common; 2026 lists add ChatGPT-style services. WEAK SOURCES: unsourced blog listicles, no methodology — [search result set incl. dev.to, Leland, upGrad](https://dev.to/stack_overflowed/top-30-system-design-interview-questions-in-2026-35cc)
- Ad Click Aggregator (Hello Interview, rated Hard) baseline: 10M active ads, 10k clicks/s peak, ~1k/s average (peak ≈10x avg), ~100M clicks/day; requirements: no lost clicks, each click counted once, analytics under 1 s, 1-minute granularity — [Hello Interview Ad Click Aggregator](https://www.hellointerview.com/learn/system-design/problem-breakdowns/ad-click-aggregator)
  - Must cover: server-side 302 redirect via /click so every click is tracked; evolution naive DB -> batch (Spark + OLAP, minutes stale) -> stream (Kafka/Kinesis -> Flink -> OLAP); event time + watermarks for late events; shard stream by AdId; hot-shard fix by appending random suffix to AdId then stripping before upsert; stream retention (e.g. 7 days) for replay; raw events to a data lake with periodic batch reconciliation (Lambda-style); pre-aggregated daily/weekly tables for long-range queries — same source
  - Dedupe: weak = user ID + ad; preferred = Ad Placement Service issues unique impression ID, HMAC-signed with a secret tied to adId; click processor verifies the signature, checks Redis for the ID, writes click to the stream first, then records the ID (write-first avoids losing clicks). 100M IDs x 16 B ≈ 1.6 GB — same source
  - Senior expectation stated as roughly 60% breadth / 40% depth; fully fault-tolerant design not required — same source
- YouTube-style design (Hello Interview): ~1M uploads/day, ~100M views/day; presigned URL direct-to-S3 upload; multipart/resumable upload with ~5-10 MB chunks and fingerprints; metadata in Cassandra partitioned by videoId; transcoding pipeline = split into segments -> transcode each into multiple codec/container formats in parallel -> manifests (DAG orchestrated by e.g. Temporal); client does adaptive bitrate by switching segment bitrate; CDN caches segments and manifests; hot videos need replicas plus distributed LRU cache. Senior focus: post-processing and upload details; deep dives include resume-playback position and exact vs estimated view count — [Hello Interview YouTube](https://www.hellointerview.com/learn/system-design/problem-breakdowns/youtube)
- Core concepts Hello Interview expects: networking (HTTP/TCP, WebSocket, SSE, gRPC, LB), API design (REST, pagination, auth, rate limiting), data modelling, indexing (B-tree etc.), caching (cache-aside on Redis, invalidation, stampede), sharding (shard key), consistent hashing, CAP and PACELC — [Hello Interview core concepts](https://www.hellointerview.com/learn/system-design/in-a-hurry/core-concepts)

### Inferences
- Proposed ranked list for flashcards (my judgement, not measured): 1 URL shortener, 2 rate limiter, 3 news feed/timeline, 4 chat/WhatsApp, 5 notification system, 6 distributed cache, 7 key-value store (Dynamo-style), 8 unique ID generator, 9 web crawler, 10 top-K/leaderboard, 11 payment system, 12 ride-hailing/Uber, 13 typeahead, 14 file storage/Dropbox, 15 YouTube/Netflix streaming, 16 ad click aggregator, 17 job scheduler, 18 ticket booking/flash sale, 19 metrics monitoring, 20 RTB/ad server. Items 1-10 appear in both the Primer and Hello Interview or are standard in Alex Xu's books; 15, 16, 20 are domain additions.
- Typeahead and unique ID generator are not in the Hello Interview list fetched; their inclusion rests on Alex Xu's books (not verified in this session).
- Hello Interview rating ad click aggregation and payment as "Hard" suggests they are staff-leaning, but for an ad-tech candidate they are likely to be asked at senior level.

### Gaps
- No quantitative frequency data (e.g. interviewing.io or company-tagged counts) was found; interview experience write-ups were not fetched.
- Per-question component/trade-off checklists for URL shortener, rate limiter, chat, news feed etc. were not individually fetched; they need to be written from Hello Interview breakdown pages (not read) or general knowledge.

## What are the best-known answer frameworks and rubrics (Hello Interview, Alex Xu, System Design Primer)?

### Takeaway
Three frameworks converge: requirements -> high-level design -> deep dive -> scale/wrap-up. Hello Interview gives explicit timings and a four-competency rubric; seniors are expected to move through basics fast and lead deep dives.

### Cited Findings
- Hello Interview delivery framework: Requirements (~5 min; top 3 functional, 3-5 non-functional, quantified; skip capacity estimation unless it changes design), Core Entities (~2), API (~5; REST default, user from auth token), Data Flow (~5, optional), High-Level Design (~10-15), Deep Dives (~10) — [Hello Interview delivery](https://www.hellointerview.com/learn/system-design/in-a-hurry/delivery)
- Senior-level signals there: proactively identify weaknesses in your own design and lead deep dives; failing to deliver a working system (often poor time management) is the most common mid-level failure; do not talk over the interviewer — same source
- Four evaluated competencies: Problem Navigation, Solution Design, Technical Excellence, Communication and Collaboration; mid-level covers basics well, senior works through basics quickly and shows depth in deep dives; the page says each company's rubric differs — [Hello Interview introduction](https://www.hellointerview.com/learn/system-design/in-a-hurry/introduction)
- System Design Primer 4 steps: (1) outline use cases, constraints, assumptions (users, data volume, RPS, read:write ratio); (2) high-level design; (3) design core components; (4) scale the design (LB, horizontal scaling, caching, sharding, trade-offs) — [System Design Primer](https://github.com/donnemartin/system-design-primer)
- Alex Xu 4-step: understand problem and establish scope; propose high-level design and get buy-in; deep dive; wrap-up. Step timings reported as 3-10 min scope, 10-15 high-level, 10-25 deep dive, 3-5 wrap-up. WEAK: secondary notes, not the book text; one source says the 4-step is not as canonical as claimed — [search results incl. Pragmatic Engineer review](https://blog.pragmaticengineer.com/system-design-interview-an-insiders-guide-review/), [study notes](https://study-notes-dge.pages.dev/system-design/system-design-interview/volume1/ch03-framework-for-system-design)
- Other named frameworks exist (RESHADED, PEDALS, ADEPT; Grokking 6-step) — [frameworks comparison, weak/unverified](https://handbook-hld.pages.dev/curriculum/interview-framework/frameworks-compared/)

### Inferences
- The user's requested rubric (requirements, estimation, API, data model, scaling, trade-offs, failure handling) maps cleanly to Hello Interview's steps, with "failure handling" living in deep dives. Note Hello Interview deliberately de-emphasises back-of-envelope estimation; Xu/Primer style keeps it. Do estimation briefly and only to drive a decision.

### Gaps
- No primary rubric from interviewing.io, Meta, Google, Amazon was retrieved; Alex Xu's book text itself not verified; ByteByteGo not fetched.

## For ad-tech and streaming designs, what are the accepted architectures and numbers (latency budgets, QPS, OpenRTB timeouts, pacing, dedupe)?

### Takeaway
RTB: exchange-defined tmax, practically ~80-120 ms (200 for some PG deals, looser for CTV), network time inside the budget. Event counting: Kafka + Flink with transactional/exactly-once sinks and idempotency keys, plus batch reconciliation. Pacing: probabilistic throttling and/or PID feedback. Live streaming: pre-scaled capacity ladders, not reactive autoscaling.

### Cited Findings
- OpenRTB defines tmax as max time in ms the exchange allows for bids including internet latency; the spec leaves the number to each exchange; industry documentation places the practical window ~80-120 ms; 120 appears in sample requests — [ppc.land OpenRTB](https://ppc.land/openrtb/), [ppc.land latency](https://ppc.land/latency/) (trade blog, medium reliability)
- Index Exchange does not subtract network latency from tmax passed to DSPs by default (can on request) — [Index Exchange KB](https://kb.indexexchange.com/dsps/open-rtb/list_of_supported_openrtb_bid_request_fields_dsp.htm)
- FreeWheel Programmatic Guaranteed requests always use tmax 200 — [FreeWheel hub](https://hub.freewheel.tv/x/goKnl)
- Prebid Server per-bidder deadline = tmax - request processing time - bidder network latency buffer - minimum bidder response duration; bidder skipped if too little time — [Prebid Server auction endpoint docs](https://docs.prebid.org/prebid-server/endpoints/openrtb2/pbs-endpoint-auction.html)
- Prebid.js: s2sConfig.timeout default is 75% of the PBJS auction timeout and is sent as OpenRTB tmax; recommended 50-75% of auction timeout; failsafe timeout should be much larger than auction timeout; Prebid Server shaves a safety buffer (size unspecified); docs give no single default auction timeout number — [Prebid timeouts](https://docs.prebid.org/features/timeouts.html)
- Search summary claimed Prebid FAQ suggests ~1000 ms auction timeout, ~3000 ms failsafe, 400 ms client buffer, and a pubstack article claims bidderTimeout default 3000 ms; these conflict/are unverified — [Prebid FAQ preview](https://deploy-preview-4011--prebid-docs-preview.netlify.app/dev-docs/faq), [pubstack](https://pubstack.io/topics/timeouts-immediate-results). Verify against current Prebid.js docs before quoting.
- Uber ad event pipeline: Flink aggregates raw impressions/clicks from Kafka into 1-minute buckets; exactly-once via Flink checkpoint + Kafka transactional sink (uncommitted until checkpoint) and consumers on read_committed; record UUID as idempotency key downstream; Flink keyed-state dedupe; output feeds pacing and budget updates — [Uber blog](https://www.uber.com/en-US/blog/real-time-exactly-once-ad-event-processing/)
- Budget pacing: throttling (probability filter on ad requests) vs bid modification; throttling decouples pacing from bid computation. A common production pattern splits daily budget into hourly slots and uses a PID controller to adjust request probability (58.com). Sources differ on where the PID acts (bid, request probability, or timing); PID has oscillation issues when targets change. Recent: DoorDash Smart Fast Finish (throttling + end-of-window adjustment) — [arXiv practical guide](https://arxiv.org/pdf/2503.06942), [alphaxiv smart pacing](https://alphaxiv.org/abs/1506.05851), [58.com via besthub](https://besthub.dev/articles/budget-pacing-techniques-and-their-application-in-58-com-advertising-platform-1e4ec1484bfa), [DoorDash](https://arxiv.org/html/2509.07929v1), [machinelearningatscale](https://machinelearningatscale.com/ads-systems-at-scale/budget-pacing/)
- Hotstar: 25.3M concurrent viewers at 2019 World Cup semi-final (not IPL), previous record 18.6M (IPL 2019 final; one source disputes the match); auto-scaling judged too slow; pre-defined ladders of capacity per million concurrent users; surges of ~+500k users/min from push notifications; "Game Day" load tests. Mostly conference recaps/blogs — [exchange4media](https://www.exchange4media.com/digital-news/hotstar-recorded-253-mn-viewers-during-the-india-vs-new-zealand-world-cup-semi-final-98096.html), [re:Invent 2019 CMY302 recap](https://dev.classmethod.jp/articles/reinvent-2019-cmy302/), [systemdesign.one](https://newsletter.systemdesign.one/p/hotstar-scaling)
- Netflix Open Connect: 2012 NANOG deck says one appliance offloads ~80% and a cluster 95%+; fill during off-hours (~2-6 AM local, configurable); ISPs prefer no peak-hour fill (Netflix 2021 ITU deck). Kentik via a third-party blog: ~69.6% from embedded caches in one sample. Dated and secondary — [NANOG55 Temkin](https://archive.nanog.org/meetings/nanog55/presentations/Tuesday/Temkin.pdf), [ITU 2021 deck](https://itu.int/en/ITU-T/Workshops-and-Seminars/qos/20210908/Documents/Thomas%20Volmer.pdf)
- Netflix viewing data: a "view" record per playback, with periodic position/duration signals for resume across devices (2014/2015 material); March 2025 redesign reportedly splits recent vs older history (LiveVH) — only third-party confirmation. Cassandra for bookmarks claims are from generic design pages, not a Netflix disclosure — [ByteByteGo](https://blog.bytebytego.com/p/how-netflix-stores-140-million-hours), [QCon 2015 slides](https://qconnewyork.com/ny2017/ny2015/system/files/presentation-slides/Netflix%20Viewing%20Data%20Microservices%20-%20How%20We%20Know%20Where%20You%20Are%20in%20House%20of%20Cards.pdf)

### Inferences
- For an RTB answer: state tmax ≈100-120 ms, subtract ~30-50 ms network, leaving a DSP/SSP internal budget of tens of ms; hence in-memory campaign index, precomputed targeting, async logging. The specific split is my reasoning and one blog's guess, not a standard.
- Impression/click counting answer: Kafka -> Flink event-time windows -> OLAP, idempotency key = signed impression ID, reconciliation batch. Pacing consumes the same stream; mention lag between spend and observed events causes overspend, hence throttling plus buffer.
- Continue-watching: periodic heartbeat (e.g. every 10-30 s, my suggestion) writing last-position keyed by (user, content), last-write-wins with timestamp, TTL/recency tiering; device/session management = per-account concurrent-stream limit via lease/heartbeat TTL (Redis) — design reasoning, no cited source.

### Gaps
- Real bid-request QPS figures: only an unsourced blog (5-10M/s global); not usable.
- OpenRTB 2.6 spec raw text (tmax, nbr, nurl/burl/lurl, at) was truncated on fetch; read the raw file at https://github.com/InteractiveAdvertisingBureau/openrtb2.x/raw/refs/heads/main/2.6.md.
- Header bidding architecture (Prebid.js wrapper -> client/server adapters -> ad server line-item) only partly covered via timeouts docs; no ad-server (GAM/FreeWheel) architecture source, no CTV SSAI/VAST latency source, no JioCinema/Hotstar engineering-blog primary source, no recommendation system source.

## Which standard numbers (latency, throughput, storage) are commonly quoted, and which are outdated?

### Takeaway
Hello Interview publishes a modernised numbers table (one Redis ~100k+ ops/s, DB ~50k TPS, Postgres handles TBs) and argues sharding is rarely needed at ~500 GB; classic Jeff Dean-style tables are directionally right on ratios but dated on absolute values.

### Cited Findings
- Hello Interview modern figures: cache ~1 ms, 100k+ ops/s, memory up to 1 TB; DB up to 50k TPS, sub-5 ms cached reads, 64 TiB+ storage; app server 100k+ concurrent connections, 8-64 cores, 64-512 GB RAM; message queue up to 1M msgs/s per broker, sub-5 ms e2e, up to 50 TB. Scale triggers: cache hit rate <80%, DB writes >10k TPS, CPU >70%, queue near 800k msg/s — [Hello Interview core concepts / numbers](https://www.hellointerview.com/learn/system-design/in-a-hurry/core-concepts)
- Cache hit ~1 ms vs ~20-50 ms typical DB query; in-DC network 1-10 ms; cross-continent tens to hundreds of ms; NY-London minimum ~80 ms; single Postgres comfortably handles a few TB so sharding at ~500 GB is rarely justified — same source
- Availability: 99.9% = 8h45m57s/year, 43m49.7s/month, 1m26.4s/day; 99.99% = 52m35.7s/year, 4m23s/month, 8.6s/day — [System Design Primer](https://github.com/donnemartin/system-design-primer)
- Ad click scale convention: peak ≈ 10x average; 100M events/day ≈ 1.2k/s average — [Hello Interview Ad Click Aggregator](https://www.hellointerview.com/learn/system-design/problem-breakdowns/ad-click-aggregator)

### Inferences
- Outdated pattern: old 2010-era numbers (e.g. 10 ms disk seek, 1 Gbps assumptions, "a server holds 1 GB of cache") understate modern NVMe (~100 µs) and 25-100 GbE; use Hello Interview's table instead. This is from general knowledge, not a fetched source (the Primer's appendix table was truncated).
- Memorise: 86,400 s/day (~100k); 1M/day ≈ 12/s; 1 B/day ≈ 12k/s; 99.99% ≈ 52 min/yr; 99.999% ≈ 5 min/yr (derived by arithmetic; 99.999% not in cited table).

### Gaps
- The Primer's latency/powers-of-two appendix and Hello Interview's dedicated numbers page (404/ECONNRESET) were not read; verify and capture exact table before flashcarding. ByteByteGo latency page 404.

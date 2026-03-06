# MarketPulse Optimization Plan

## Goal
Stabilize the project baseline, improve reliability/performance of the Kafka->WebSocket push path, and make delivery predictable through automated checks.

## Phase 0: Baseline Unification (P0)

### 0.1 Keep Gradle, remove Maven
- Keep `build.gradle` + Gradle Wrapper as the only build entry.
- Remove Maven build files and Maven-based instructions.
- Align artifact path to Gradle output (`build/libs/...`).

### 0.2 Environment/Profile consistency
- Split config into `application-local.yaml` and `application-docker.yaml`.
- Ensure datasource/redis/kafka values are consistent with docker-compose mappings.
- Remove hard-coded local assumptions from scripts.

### 0.3 Fix compose mounts and startup determinism
- Replace missing file mounts with existing checked-in paths.
- Keep infrastructure and app startup separated by profile.

### Acceptance
- `./gradlew clean test` passes.
- `docker-compose up -d` starts infra successfully.
- App starts with local and docker profile without manual edits.

## Phase 1: Reliability Hardening (P1)

### 1.1 Kafka consumer reliability
- Replace auto-commit with manual ack.
- Add `DefaultErrorHandler` with retry/backoff and DLT.
- Add structured logs for topic/partition/offset/key.

### 1.2 Subscription correctness
- Enforce per-channel topic subscription limits.
- Return explicit error payload for invalid event/over-limit requests.
- Track rejected subscription metrics.

### 1.3 Metrics cardinality control
- Remove high-cardinality tags (e.g., full event string).
- Keep stable tags: topic/result/type.

### Acceptance
- Failed records are retryable/traceable.
- No silent drop for parsing/subscription errors.
- Prometheus series count remains stable under load.

## Phase 2: Throughput & Latency (P1/P2)

### 2.1 Push pipeline optimization
- Remove `parallelStream()` inside actors.
- Introduce bounded async sender/executor for channel writes.
- Add backpressure/drop counters and queue depth metrics.

### 2.2 Reduce serialization/copy overhead
- Reuse payload computations for same symbol/level fanout.
- Minimize per-message object churn in hot paths.

### Acceptance
- Lower p99 latency and less jitter in `scripts/performance-test.py`.
- No OOM or unbounded queue growth under sustained load.

## Phase 3: Test & Delivery (P1)

### 3.1 Test coverage
- Unit tests: event parser, topic routing, subscription limit checks.
- Integration tests: Kafka listener -> push service -> actor routing.

### 3.2 CI pipeline
- Add CI for `./gradlew test`, static checks, and packaging.
- Block merge on failing checks.

### Acceptance
- Core paths covered by automated tests.
- Regressions caught before merge.

## Immediate Work Order
1. Phase 0.1 (current): remove Maven and keep Gradle only.
2. Phase 0.2: profile split and config alignment.
3. Phase 0.3: compose mount/path cleanup.

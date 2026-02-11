# High-Throughput Distributed Fan-Out & Transformation Engine

A production-grade **Java 21** application that streams large files (e.g. 100GB with `-Xmx512m`), transforms each record via pluggable strategies, and fans out to multiple sinks with rate limiting, retries, and dead-letter handling.

---

## Prerequisites

- **Java 21** (JDK 21)
- **Maven 3.8+**

Check versions:
```bash
java -version   # should show 21.x
mvn -version   # should show 3.8+
```

---

## Quick start (step-by-step)

1. **Open the project**  
   Use the project root as working directory (e.g. `Assignment_zeotap` or wherever the repo is cloned).

2. **Build and run tests**
   ```bash
   mvn clean verify
   ```
   Expect: `BUILD SUCCESS` and all tests passing.

3. **Run the engine with sample data**
   ```bash
   mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain"
   ```
   - Uses `src/main/resources/application.yaml` (input file: `data/sample.csv`).
   - You should see **FINAL METRICS** (total read, records/sec, per-sink ok/fail) and then **"Engine finished."**; the process exits on its own.

4. **Use your own input file**  
   Edit `src/main/resources/application.yaml` and set `input.path` to your CSV or JSONL path (e.g. `data/sample.jsonl`), then run the same command as in step 3.

5. **Optional: custom config file**
   ```bash
   mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain" "-Dexec.args=path/to/application.yaml"
   ```

6. **Optional: limit heap** (e.g. to test streaming with large files)
   ```bash
   mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain" "-Dexec.jvmArgs=-Xmx512m"
   ```

**Windows PowerShell:** keep the quotes around each `-D` argument (e.g. `"-Dexec.mainClass=..."`).

---

## Architecture

```
                    ┌─────────────────────────────────────────────────────────┐
                    │                    ORCHESTRATOR                          │
                    │  (Virtual Threads, CompletableFuture, Bounded Queue)    │
                    └─────────────────────────────────────────────────────────┘
                                         │
     ┌───────────────────────────────────┼───────────────────────────────────┐
     │                                   │                                   │
     ▼                                   ▼                                   ▼
┌─────────────┐                  ┌──────────────┐                  ┌─────────────┐
│  INGESTION  │                  │ TRANSFORMER  │                  │    SINK     │
│  (streaming │  ── Record ──►   │  (Strategy   │  ── payload ──►   │  (Strategy  │
│   CSV/JSONL)│                  │   + Factory) │                   │  + DLQ)     │
└─────────────┘                  └──────────────┘                  └─────────────┘
       │                                  │                                  │
       │  BlockingQueue (backpressure)     │  Json / Protobuf / Xml / Avro    │  RateLimiter
       │                                  │                                  │  Retry 3x
       └────────────────────────────────────────────────────────────────────┘
```

- **Ingestion**: Streams file line-by-line (CSV or JSONL) and puts records into a **bounded** `BlockingQueue`. No full-file load.
- **Transformation**: `Transformer` interface with four implementations; `TransformerFactory` selects by sink type. Adding a new sink type only requires a new transformer registration.
- **Sinks**: Each sink has its own Guava `RateLimiter`, retry with exponential backoff (up to 3 attempts), and permanent failures pushed to a **DeadLetterQueue**.
- **Orchestrator**: Uses **virtual threads** (`ExecutorService.newVirtualThreadPerTaskExecutor`) to dispatch each record to all enabled sinks in parallel via `CompletableFuture`. Consumer reads from the queue; when the queue is full, the **producer (ingestion) blocks** — so backpressure is applied at the queue boundary.

---

## Design Decisions

| Decision | Rationale |
|----------|-----------|
| **Streaming only** | Files can be 100GB+; we never load the file into memory. One line at a time via `BufferedReader` / Jackson streaming. |
| **Bounded queue** | Backpressure: if sinks are slow, the queue fills and the producer blocks. Prevents OOM and keeps memory bounded. |
| **Virtual threads** | Many lightweight tasks (one per record per sink) without platform-thread exhaustion. Suited for I/O-bound fan-out. |
| **Strategy for Transformer & Sink** | New sink or format = new implementation + config; **orchestrator code is unchanged** (Open/Closed Principle). |
| **Config-driven** | `application.yaml` for input path, enabled sinks, rate limits, retry, thread model. No hardcoded behaviour. |
| **Per-sink metrics** | Every record is counted as success or failure per sink (zero data loss from a reporting perspective). |

---

## Backpressure Handling

- **Producer**: Ingestion thread reads lines and `put()`s into a fixed-capacity `BlockingQueue`. If the queue is full, `put()` blocks — **producer slows down**.
- **Consumer**: Orchestrator `take()`s (or `poll()`s) from the queue and, for each record, waits for all sink `CompletableFuture`s to complete before taking the next. So consumer throughput is limited by the slowest sink.
- **Result**: Sinks slow → consumer slow → queue fills → producer blocks. No unbounded buffering; memory stays within `queueCapacity` records.

---

## Concurrency Model

- **One ingestion thread**: Reads file and enqueues.
- **One orchestrator thread**: Dequeues, then for each record spawns **N** virtual-thread tasks (one per sink). Uses `CompletableFuture.allOf(...).join()` so the orchestrator does not move to the next record until all sinks have finished for that record.
- **Virtual thread pool**: `Executors.newVirtualThreadPerTaskExecutor()` runs each sink send on a virtual thread; high concurrency without blocking OS threads.
- **Metrics reporter**: Lifecycle-aware; prints metrics every N seconds while the engine is RUNNING; when processing completes, prints FINAL METRICS once and the process exits.

---

## Assumptions

- Input is **UTF-8** text (CSV or JSONL). Format is inferred from file extension (`.csv` → skip header).
- Sinks are **mock** (simulated latency/failures). Real implementations would replace `doSend()` with HTTP/gRPC/Kafka/DB calls.
- DLQ is **in-memory** (bounded queue). Production would use a persistent store (e.g. Kafka topic, S3).
- Config is loaded once at startup from classpath or file path; no hot reload.
- Single process; no distributed coordination. Scaling would be via multiple processes (e.g. partition input files).

---

## Trade-offs

- **Throughput vs latency**: Waiting for all sinks per record (`allOf().join()`) means one slow sink slows the whole pipeline. Alternative: fire-and-forget per sink with separate acknowledgement handling (more complex, different delivery guarantees).
- **DLQ in memory**: Fast and simple; not durable. For production, DLQ should be a persistent channel.
- **No schema registry**: Transformers assume JSON/CSV structure. A real platform would often validate or resolve schemas per sink.

---

## Project Structure

```
src/main/java/com/zeotap/fanout/
├── config/          # application.yaml and loader
├── domain/          # Record
├── ingestion/       # StreamingRecordReader, IngestionService, RecordStream
├── transformer/     # Transformer, Json/Protobuf/Xml/AvroLikeMap, TransformerFactory
├── sink/            # Sink, AbstractSink, RestApi/Grpc/MessageQueue/WideColumnDb, DLQ, SinkRegistry
├── orchestrator/   # Orchestrator, MetricsReporter, EngineState
├── metrics/        # GlobalMetrics, SinkMetrics
├── retry/          # RetryPolicy (exponential backoff)
└── FanOutEngineMain.java
```

---

## Configuration (`application.yaml`)

- **input.path**: Path to CSV or JSONL file.
- **input.queueCapacity**: Bounded queue size (backpressure when full).
- **orchestrator.virtualThreads**: Use virtual threads when `true`.
- **metrics.reportIntervalSeconds**: Print metrics every N seconds.
- **retry**: maxAttempts, initialBackoffMs, maxBackoffMs, backoffMultiplier.
- **sinks.***: Per-sink `enabled`, `rateLimitPerSecond`, `simulatedLatencyMs`.
- **dlq**: enabled, maxSize.

---

## Lifecycle and shutdown

- **States**: `RUNNING` (processing), `COMPLETED` (producer and queue drained), `SHUTTING_DOWN` (e.g. on stop).
- **Metrics**: Printed every N seconds only while `RUNNING`. When the engine completes, **FINAL METRICS** is printed once (total read, records/sec for last window, per-sink success/failure), then the metrics thread stops.
- **Exit**: No manual Ctrl+C needed; the JVM exits after "Engine finished." is printed.

---

## How to run (reference)

From the project root:

| Goal | Command |
|------|--------|
| Build + test | `mvn clean verify` |
| Run (default config) | `mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain"` |
| Run with custom config | `mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain" "-Dexec.args=path/to/application.yaml"` |
| Run with small heap | `mvn exec:java "-Dexec.mainClass=com.zeotap.fanout.FanOutEngineMain" "-Dexec.jvmArgs=-Xmx512m"` |

Sample data: `data/sample.csv` and `data/sample.jsonl`. Set `input.path` in `application.yaml` to the file to process (default is `data/sample.csv`).

---

## Observability

- **While running**: Every N seconds (configurable via `metrics.reportIntervalSeconds`), the engine prints total records read, records/sec (delta in that window), and per-sink success/failure.
- **On completion**: One **FINAL METRICS** line with the same fields, then the process exits.
- Every record is accounted for as either success or failure per sink; failed records after all retries are pushed to the DLQ.

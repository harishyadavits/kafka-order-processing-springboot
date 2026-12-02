# Project explanation with screenshots:
[docs/Kafka_Order_Processing_Report.docx](docs/Kafka_Order_Processing_Report.docx)

# Real-Time Order Processing System (Kafka + Spring Boot)

An event-driven order pipeline built with **Java 21, Spring Boot 4.2 and Spring for Apache Kafka 4 (Kafka 4.3 broker)**.
A **producer** app simulates an e-commerce platform emitting order events. Kafka carries them.
A **consumer** app processes the events and keeps each order's status up to date.

```
┌──────────────────┐   order events (key = orderId)   ┌───────────────┐   @KafkaListener   ┌──────────────────┐
│ order-producer   │ ───────────────────────────────▶ │ Kafka topic   │ ─────────────────▶ │ order-consumer   │
│ port 8081        │  NEW → PROCESSING → COMPLETED    │ order-events  │                    │ port 8082        │
│ (simulator+REST) │                                  │ (3 partitions)│                    │ (status + REST)  │
└──────────────────┘                                  └───────────────┘                    └──────────────────┘
```

## Project layout

```
order-processing-springboot/
├── docker-compose.yml            # Kafka broker (KRaft mode, single node)
├── producer/                     # Spring Boot app #1
│   ├── pom.xml
│   └── src/main/
│       ├── resources/application.yml        # Kafka producer config (commented)
│       └── java/com/example/orders/producer/
│           ├── OrderProducerApplication.java
│           ├── KafkaTopicConfig.java        # declares the topic (auto-created)
│           ├── OrderEventPublisher.java     # KafkaTemplate send
│           ├── OrderSimulator.java          # scheduled synthetic orders + status updates
│           ├── OrderGenerator.java          # random order data
│           ├── OrderController.java         # POST /api/orders (manual order)
│           └── Order, OrderItem, OrderStatus
└── consumer/                     # Spring Boot app #2
    ├── pom.xml
    └── src/main/
        ├── resources/application.yml        # Kafka consumer config (commented)
        └── java/com/example/orders/consumer/
            ├── OrderConsumerApplication.java
            ├── OrderEventListener.java      # @KafkaListener
            ├── OrderProcessor.java          # order status business logic
            ├── OrderQueryController.java    # GET /api/orders, /summary, /{id}
            └── Order, OrderItem, OrderStatus
```

## Order event format (JSON)

```json
{
  "orderId": "ORD-3F9A12BC",
  "customerId": "CUST-1024",
  "products": [
    {"productId": "P101", "productName": "Mechanical Keyboard", "quantity": 1, "unitPrice": 89.5}
  ],
  "timestamp": "2026-11-24T10:15:30Z",
  "status": "NEW"
}
```

## Versions used

| Component | Version |
|-----------|---------|
| Apache Kafka broker (Docker image `apache/kafka`) | 4.3.1, KRaft mode, no ZooKeeper |
| Spring Boot | 4.2.0 (Spring Framework 7, Jackson 3) |
| Spring for Apache Kafka | managed by Spring Boot (via `spring-boot-starter-kafka`) |
| Java | 17 minimum (21 or newer recommended) |
| Kafka UI | kafbat/kafka-ui |

## Prerequisites

| Tool | Version | Check |
|------|---------|-------|
| JDK | 17+ | `java -version` |
| Maven | 3.8+ | `mvn -version` |
| Rancher Desktop | running | see below |

### Rancher Desktop setup

Rancher Desktop only runs the Kafka broker. Open **Rancher Desktop → Preferences → Container Engine** and pick one:

- **dockerd (moby)**: use the `docker` CLI. Commands: `docker compose ...`
- **containerd**: use the `nerdctl` CLI. Commands: `nerdctl compose ...`

Both read the same `docker-compose.yml`. Rancher Desktop forwards container ports to your machine, so the apps reach Kafka at `localhost:9092`.
Make sure Rancher Desktop has finished starting (green status) before the next step.

## Run the application

Open **three terminals** at the project root.

**1. Start Kafka**
```bash
docker compose up -d          # dockerd engine
# or
nerdctl compose up -d         # containerd engine
```
Wait ~10 seconds for the broker, then check: `docker logs kafka` (or `nerdctl logs kafka`) should contain "Kafka Server started".

**2. Start the consumer** (Terminal A)
```bash
cd consumer
mvn spring-boot:run
```

**3. Start the producer** (Terminal B)
```bash
cd producer
mvn spring-boot:run
```
The producer creates the topic, then sends 20 simulated orders and their status updates (about one event per second).

### Expected output

Producer:
```
Sent  ORD-3F9A12BC NEW -> partition 1, offset 0
Sent  ORD-3F9A12BC PROCESSING -> partition 1, offset 1
```
Consumer:
```
RECEIVED ORD-3F9A12BC NEW customer=CUST-1024 items=2 total=$114.49
UPDATED  ORD-3F9A12BC NEW -> PROCESSING
UPDATED  ORD-3F9A12BC PROCESSING -> COMPLETED
```

### Watch statuses via REST (consumer)

```bash
curl http://localhost:8082/api/orders/summary      # {"NEW":2,"PROCESSING":3,"COMPLETED":5}
curl http://localhost:8082/api/orders              # all orders, latest state
curl http://localhost:8082/api/orders/ORD-3F9A12BC # one order
```

### Place an order manually (producer)

```bash
curl -X POST http://localhost:8081/api/orders
```
The new order is published as `NEW` and then moved through `PROCESSING` and `COMPLETED` by the simulator.

## Kafka UI (optional web console)

`docker compose up -d` also starts Kafka UI. Open **http://localhost:8080** to see the `order-events` topic, its messages and the `order-processors` consumer group.
Note: `localhost:9092` is the Kafka protocol port used by the apps. It is not a web page and cannot be opened in a browser.

## Configuration

Set environment variables, or edit each module's `application.yml`.

| Variable | App | Default | Meaning |
|----------|-----|---------|---------|
| `KAFKA_BOOTSTRAP_SERVERS` | both | `localhost:9092` | Broker address |
| `ORDER_TOPIC` | both | `order-events` | Topic name |
| `ORDER_COUNT` | producer | `20` | Orders simulated automatically |
| `INTERVAL_MS` | producer | `1000` | Delay between events (ms) |
| `SIMULATOR_ENABLED` | producer | `true` | `false` = only manual `POST /api/orders` |
| `CONSUMER_GROUP` | consumer | `order-processors` | Consumer group id |

Example: `ORDER_COUNT=100 INTERVAL_MS=200 mvn spring-boot:run` (in `producer/`).

## Things to try

- **Scale out:** run a second consumer on another port (same group):
  `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8083`
  Kafka splits the 3 partitions between the two instances.
- **Fault tolerance:** stop the consumer (Ctrl+C), restart it, and it resumes from its last committed offset.
- **Inspect the topic:**
  ```bash
  docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server localhost:9092 --topic order-events --from-beginning
  ```
  (use `nerdctl exec -it kafka ...` with the containerd engine)

## Key design decisions (see comments in code and YAML)

- **Message key = `orderId`**: all events of one order go to the same partition, so Kafka keeps their order.
- **Producer `acks=all` + idempotence**: no lost or duplicated messages on retries.
- **JSON via Spring Kafka's `JacksonJsonSerializer` / `JacksonJsonDeserializer`**, with `ErrorHandlingDeserializer` so a malformed message is skipped instead of crashing the consumer.
- **Offsets committed after each processed record**: at-least-once delivery; `OrderProcessor` ignores duplicate or stale statuses, so reprocessing is safe.
- **In-memory order store** keeps the demo simple; replace the `Map` in `OrderProcessor` with a database (Spring Data JPA) for production.

## Cleanup

```bash
docker compose down        # or: nerdctl compose down
```

## Troubleshooting

- *`Connection to node -1 (localhost/127.0.0.1:9092) could not be established`*: broker not ready or not running. Check Rancher Desktop is started and run `docker ps` (or `nerdctl ps`).
- *Port 9092 already in use*: stop other Kafka instances or change the port mapping and `KAFKA_BOOTSTRAP_SERVERS`.
- *Port 8081/8082 in use*: change `server.port` in the `application.yml`.
- *Consumer shows nothing*: make sure both apps use the same `ORDER_TOPIC`.
- *`docker: command not found`*: Rancher Desktop is on the containerd engine; use `nerdctl`, or switch the engine in Preferences.

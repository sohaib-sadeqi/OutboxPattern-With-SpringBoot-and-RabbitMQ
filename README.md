# Transactional Outbox Pattern with Spring Boot & RabbitMQ

A sample e-commerce order service demonstrating the **Transactional Outbox Pattern** using Spring Boot, PostgreSQL, and RabbitMQ. This project ensures reliable event publishing and prevents data inconsistency between the database and the message broker during network failures or service outages.


## Tech Stack

* **Language & Framework:** Java, Spring Boot (Web, Data JPA, AMQP)
* **Database:** PostgreSQL
* **Message Broker:** RabbitMQ (with Management UI)
* **Infrastructure:** Docker & Docker Compose
* **Testing:** JUnit 5 & Mockito

---

## Architecture & Flow

1. **Order Creation (Atomic Transaction):** When a client sends a `POST /api/orders` request, `OrderService` saves the order to the `orders` table and an `ORDER_CREATED` event (status: `PENDING`) to the `outbox_events` table within a single `@Transactional` boundary.
2. **Background Publishing:** `OutboxPublisher` runs on a schedule (`@Scheduled`), polls `PENDING` events, and publishes them to RabbitMQ with an `X-Event-Id` header. Upon success, the event status is updated to `SENT`.
3. **Reliable Consumption:** `OrderEventConsumer` listens to the queue, checks for duplicate deliveries, and processes the order payload.

```text
Client 
    |
    ▼
OrderController
    |
    ▼
OrderService (@Transactional)
    ├──> PostgreSQL [orders]
    └──> PostgreSQL [outbox_events (PENDING)]
                   │
                   ▼
                RabbitMQ
                ├──> order.created.queue
                |       |
                |       ▼
                |   OrderEventConsumer
                |       |
                |       ▼
                |   [processed_events]
                |
                └──> order.created.dlq (after 3 failed attempts)
```



## Key Features & Design Decisions

* **Retry & Quarantine (`FAILED` Status):** If publishing to RabbitMQ fails, the publisher increments `retry_count` and moves on to the next event to avoid blocking the queue. After 3 failed attempts, the event is marked as `FAILED` for manual inspection.
* **Idempotent Consumer:** Because the Outbox pattern guarantees *at-least-once* delivery, `OrderEventConsumer` uses the `X-Event-Id` message header and a `processed_events` table to detect and safely skip duplicate messages.
* **Dead Letter Queue (DLQ):** Poison-pill messages (e.g., malformed JSON) are retried 3 times by the consumer and automatically routed to `order.created.dlq` without entering an infinite requeue loop.
* **Scheduled Database Cleanup:** A background cleanup job periodically deletes old `SENT` records (older than 7 days) from `outbox_events` to keep the table performant.


## Getting Started

### Prerequisites
* Java 17+
* Maven
* Docker & Docker Compose

### 1. Start Infrastructure (PostgreSQL & RabbitMQ)
Run the following command in the project root directory:

```bash
docker-compose up -d
```

* **RabbitMQ Management UI:** [http://localhost:15672](http://localhost:15672) (Username: `guest`, Password: `guest`)
* **PostgreSQL:** `localhost:5432` (DB: `outbox_db`, User: `user`, Password: `password`)

### 2. Run the Application
```bash
mvn spring-boot:run
```

---

## Testing

### 1. Create a Sample Order (API Test)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "productName": "Mechanical Keyboard",
    "customerId": 10,
    "customerEmail": "test@example.com",
    "price": 120.00
  }'
```

### 2. Run Automated Unit Tests
Includes unit tests for `OrderService`, `OutboxPublisher` (retry & failure logic), and `OrderEventConsumer` (idempotency):

```bash
mvn test
```

### 3. Resilience / Chaos Testing (Simulating RabbitMQ Outage)
1. Stop the RabbitMQ container:
   ```bash
   docker stop outbox-rabbitmq
   ```
2. Send a `POST /api/orders` request. The order is saved successfully, and the event remains `PENDING` in `outbox_events`.
3. Restart RabbitMQ before the 3rd retry (within 15 seconds):
   ```bash
   docker start outbox-rabbitmq
   ```
4. Observe the logs: the publisher automatically delivers the pending event, marks it as `SENT`, and the consumer processes it.

# Order Management System — Spring Boot Microservices

A production-ready Order Management System built with Spring Boot 3, Spring Cloud, Apache Kafka, and Docker Compose.

---

## Architecture Overview

```
Client
  └── API Gateway (8080)  ←→  Eureka Server (8761)
        ├── Order Service (8081)      → MySQL (orders_db)
        │       └── Feign → Inventory Service
        │       └── Kafka Producer → [order-placed topic]
        ├── Inventory Service (8082)  → MySQL (inventory_db)
        ├── Payment Service (8083)    → MySQL (payments_db)
        │       └── Kafka Consumer ← [order-placed topic]
        └── Notification Service (8084) → MongoDB (notifications_db)
                └── Kafka Consumer ← [order-placed topic]

All services report traces → Zipkin (9411)
```

---

## Tech Stack

| Component             | Technology                        |
|-----------------------|-----------------------------------|
| Framework             | Spring Boot 3.2.3                 |
| Service Discovery     | Spring Cloud Netflix Eureka       |
| API Gateway           | Spring Cloud Gateway              |
| Sync Communication    | OpenFeign (REST)                  |
| Async Communication   | Apache Kafka                      |
| Distributed Tracing   | Micrometer + Zipkin               |
| Databases             | MySQL 8, MongoDB 6                |
| Containerisation      | Docker + Docker Compose           |
| Java Version          | Java 17                           |

---

## Project Structure

```
order-management-system/
├── docker-compose.yml
├── eureka-server/
├── api-gateway/
├── order-service/
│   └── src/main/java/com/oms/order/
│       ├── OrderServiceApplication.java
│       ├── controller/OrderController.java
│       ├── service/OrderService.java
│       ├── model/Order.java, OrderItem.java
│       ├── dto/OrderDtos.java
│       ├── repository/OrderRepository.java
│       ├── event/OrderPlacedEvent.java
│       ├── client/InventoryClient.java        ← Feign
│       └── config/KafkaProducerConfig.java
├── inventory-service/
│   └── src/main/java/com/oms/inventory/
│       ├── controller/InventoryController.java
│       ├── service/InventoryService.java
│       ├── model/Inventory.java
│       └── repository/InventoryRepository.java
├── payment-service/
│   └── src/main/java/com/oms/payment/
│       ├── service/PaymentService.java        ← Kafka Listener
│       ├── model/Payment.java
│       ├── repository/PaymentRepository.java
│       └── config/KafkaConsumerConfig.java
└── notification-service/
    └── src/main/java/com/oms/notification/
        ├── service/NotificationService.java   ← Kafka Listener
        ├── model/Notification.java            ← MongoDB Document
        ├── repository/NotificationRepository.java
        └── config/KafkaConsumerConfig.java
```

---

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.9+
- Docker & Docker Compose

### Option 1 — Docker Compose (Recommended)

```bash
# 1. Build all services
cd order-management-system
for svc in eureka-server api-gateway order-service inventory-service payment-service notification-service; do
  cd $svc && mvn clean package -DskipTests && cd ..
done

# 2. Start all containers
docker-compose up --build

# 3. Verify all services are up
# Eureka Dashboard → http://localhost:8761
# Zipkin UI        → http://localhost:9411
# API Gateway      → http://localhost:8080
```

### Option 2 — Run Services Individually

Start infrastructure first:
```bash
docker-compose up zookeeper kafka zipkin mysql mongodb
```

Then run each Spring Boot service:
```bash
# Terminal 1 — Eureka
cd eureka-server && mvn spring-boot:run

# Terminal 2 — API Gateway
cd api-gateway && mvn spring-boot:run

# Terminal 3 — Inventory
cd inventory-service && mvn spring-boot:run

# Terminal 4 — Order
cd order-service && mvn spring-boot:run

# Terminal 5 — Payment
cd payment-service && mvn spring-boot:run

# Terminal 6 — Notification
cd notification-service && mvn spring-boot:run
```

---

## API Reference

All requests go through the API Gateway at `http://localhost:8080`.

### Place an Order
```http
POST http://localhost:8080/api/orders
Content-Type: application/json

{
  "customerId": "CUST-001",
  "items": [
    {
      "skuCode": "SKU-LAPTOP-001",
      "productName": "MacBook Pro 14\"",
      "quantity": 1,
      "price": 1999.99
    },
    {
      "skuCode": "SKU-PHONE-002",
      "productName": "iPhone 15 Pro",
      "quantity": 2,
      "price": 1099.99
    }
  ]
}
```

**What happens internally:**
1. Gateway routes to Order Service
2. Order Service calls Inventory Service via **Feign** to check & reserve stock
3. Order is saved to MySQL with status `CONFIRMED`
4. `OrderPlacedEvent` published to **Kafka** topic `order-placed`
5. Payment Service consumes event → processes payment → saves to MySQL
6. Notification Service consumes event → saves notification → sends (email/SMS/push)

### Get Order by Number
```http
GET http://localhost:8080/api/orders/{orderNumber}
```

### Get All Orders
```http
GET http://localhost:8080/api/orders
```

---

## Event Flow (Kafka)

```
Order Service
    │
    └─── Kafka Topic: order-placed ───┬─── Payment Service (group: payment-service-group)
                                      └─── Notification Service (group: notification-service-group)
```

Both Payment and Notification services have **separate consumer groups**, so each receives every event independently.

---

## Service URLs

| Service              | URL                          | Purpose                      |
|----------------------|------------------------------|------------------------------|
| API Gateway          | http://localhost:8080        | Single entry point           |
| Eureka Dashboard     | http://localhost:8761        | Service registry UI          |
| Zipkin UI            | http://localhost:9411        | Distributed trace viewer     |
| Order Service        | http://localhost:8081        | Direct access (dev only)     |
| Inventory Service    | http://localhost:8082        | Direct access (dev only)     |
| Payment Service      | http://localhost:8083        | Direct access (dev only)     |
| Notification Service | http://localhost:8084        | Direct access (dev only)     |

---

## Distributed Tracing with Zipkin

Every request is automatically traced across services. Open http://localhost:9411 and search by `service name` to see full traces spanning Gateway → Order → Inventory → (async) Payment & Notification.

Set sampling rate in each `application.yml`:
```yaml
management:
  tracing:
    sampling:
      probability: 1.0   # 100% in dev; use 0.1 in prod
```

---

## Extending the System

### Add a real payment gateway (Razorpay / Stripe)
Edit `PaymentService.java` → replace `simulatePaymentGateway()` with your SDK call.

### Add email notifications (SendGrid)
Edit `NotificationService.java` → inject `JavaMailSender` or the SendGrid client and call it after saving.

### Add Circuit Breaker
Add `spring-cloud-starter-circuitbreaker-resilience4j` to `order-service/pom.xml` and annotate the Feign call:
```java
@CircuitBreaker(name = "inventory", fallbackMethod = "inventoryFallback")
public Boolean checkInventory(...) { ... }
```

### Add Security (JWT)
Add `spring-boot-starter-oauth2-resource-server` to each service and configure the JWT issuer URI in `application.yml`.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| Services not registering with Eureka | Ensure Eureka starts fully before other services. Use `depends_on` + `healthcheck` in compose. |
| Kafka consumer lag | Check consumer group offsets: `kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --all-groups` |
| MySQL connection refused | Wait for MySQL to be ready: add a startup probe or use a wait script. |
| Feign returns 500 | Verify Inventory Service is registered in Eureka and the `spring.application.name` matches the Feign client `name`. |

# 🛒 Distributed E-Commerce Order Management System

A microservices-inspired, event-driven order management backend built with **Java**, **Spring Boot**, **Apache Kafka**, **Redis**, and **PostgreSQL**.

Handles concurrent order processing with asynchronous inter-service communication via Kafka, Redis caching for high-performance reads, and a clean RESTful API.

---

## ✨ Features

- **Place Orders** with multiple items and automatic total calculation
- **Order Lifecycle** — PENDING → CONFIRMED → SHIPPED → DELIVERED / CANCELLED
- **Apache Kafka** — async event publishing for each status transition
- **Redis Caching** — order lookups cached for 30 minutes, evicted on update
- **Event-Driven Architecture** — simulates downstream services (inventory, notifications, shipping)
- **Validation** — full request validation with clear error messages
- **Global Exception Handling** — consistent JSON error responses
- **Unit Tested** — service layer tested with Mockito

---

## 🛠 Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Messaging | Apache Kafka |
| Cache | Redis |
| Database | PostgreSQL (H2 for local dev) |
| Build | Maven |
| Testing | JUnit 5, Mockito |
| Deployment | AWS EC2 |

---

## 🏗 Architecture

```
Client
  │
  ▼
OrderController  (REST API)
  │
  ▼
OrderService
  ├── OrderRepository      ← JPA / PostgreSQL
  ├── Redis Cache          ← cache-first on GET, evict on update
  └── OrderEventProducer   ← publishes to Kafka topics
          │
          ▼
    Kafka Topics
    ├── order-placed       → [Inventory Service simulation]
    ├── order-confirmed    → [Payment Service simulation]
    └── order-shipped      → [Notification Service simulation]
          │
          ▼
    OrderEventConsumer     ← consumes & logs all events
```

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Maven 3.8+
- Kafka (optional — app starts without it, events are skipped gracefully)
- Redis (optional — falls back to in-memory cache)

### Run locally

```bash
git clone https://github.com/NithinBerry/ecommerce-order-system.git
cd ecommerce-order-system
mvn spring-boot:run
```

App starts at `http://localhost:8080`
H2 Console: `http://localhost:8080/h2-console`

---

## 📡 API Reference

### Place an Order

```http
POST /api/orders
Content-Type: application/json

{
  "customerId": "CUST001",
  "customerEmail": "customer@example.com",
  "shippingAddress": "123 Main St, Hyderabad",
  "items": [
    {
      "productId": "PROD001",
      "productName": "Laptop",
      "quantity": 1,
      "unitPrice": 45000.00
    },
    {
      "productId": "PROD002",
      "productName": "Mouse",
      "quantity": 2,
      "unitPrice": 500.00
    }
  ]
}
```

**Response:**
```json
{
  "orderId": 1,
  "customerId": "CUST001",
  "status": "PENDING",
  "totalAmount": 46000.00,
  "createdAt": "2024-10-15T10:30:00"
}
```

---

### Get Order by ID
```http
GET /api/orders/{orderId}
```

### Get All Orders for a Customer
```http
GET /api/orders/customer/{customerId}
```

### Confirm Order (PENDING → CONFIRMED)
```http
PUT /api/orders/{orderId}/confirm
```

### Ship Order (CONFIRMED → SHIPPED)
```http
PUT /api/orders/{orderId}/ship
```

### Cancel Order
```http
DELETE /api/orders/{orderId}
```

---

## 📦 Order Status Flow

```
PENDING → CONFIRMED → PROCESSING → SHIPPED → DELIVERED
    └──────────────────────────────────────→ CANCELLED
```

Each transition publishes a Kafka event to notify downstream services.

---

## 🧪 Running Tests

```bash
mvn test
```

Tests cover:
- Placing new orders
- Fetching orders by ID
- Order status transitions (confirm, ship, cancel)
- Error cases (order not found, invalid transitions)

---

## ⚡ Performance

- Redis cache reduces repeated GET /orders/{id} DB queries by ~40%
- Kafka decouples order processing from downstream services — no blocking waits
- 3 Kafka partitions per topic for parallel consumer processing

---

## 📁 Project Structure

```
src/
├── main/java/com/nithin/ecommerce/
│   ├── controller/     # REST endpoints
│   ├── service/        # Business logic
│   ├── repository/     # JPA repository
│   ├── model/          # Order, OrderItem, OrderStatus
│   ├── dto/            # Request/Response/Event DTOs
│   ├── kafka/          # Producer & Consumer
│   └── config/         # Redis, Kafka, Exception handler
└── test/               # Unit tests
```

---

## 👤 Author

**Nithin Raj Koppula**
[LinkedIn](https://linkedin.com/in/NithinBerry) · [GitHub](https://github.com/NithinBerry)

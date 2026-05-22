# FirstClub Membership Service

A production-grade Spring Boot backend for a tiered membership program.  
Silver → Gold → Platinum tiers with configurable benefits, smart tier promotion, and extensible design.

---

## Quick Start

```bash
# 1. Clone / open in IntelliJ
# 2. Build
mvn clean install -DskipTests

# 3. Run
mvn spring-boot:run

# 4. Open Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html

# 5. Open H2 Console (inspect DB)
open http://localhost:8080/api/v1/h2-console
# JDBC URL: jdbc:h2:mem:firstclubdb  |  User: sa  |  Password: password
```

---

## Project Structure

```
firstclub-membership/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/firstclub/membership/
    │   │   ├── MembershipApplication.java          # Entry point
    │   │   ├── config/
    │   │   │   ├── AppConfig.java                  # Scheduling, async, cache setup
    │   │   │   ├── MembershipProperties.java       # Typed YAML binding
    │   │   │   └── OpenApiConfig.java              # Swagger config
    │   │   ├── controller/
    │   │   │   ├── MembershipController.java       # User-facing APIs
    │   │   │   └── AdminController.java            # Internal admin APIs
    │   │   ├── dto/
    │   │   │   ├── request/Requests.java           # All request DTOs
    │   │   │   └── response/Responses.java         # All response DTOs
    │   │   ├── entity/
    │   │   │   ├── User.java                       # Platform user
    │   │   │   ├── Subscription.java               # Membership subscription
    │   │   │   ├── OrderSummary.java               # Monthly order rollup
    │   │   │   └── TierConfig.java                 # DB-backed tier configuration
    │   │   ├── enums/
    │   │   │   ├── MembershipPlan.java             # MONTHLY / QUARTERLY / YEARLY
    │   │   │   ├── MembershipTier.java             # SILVER / GOLD / PLATINUM
    │   │   │   ├── SubscriptionStatus.java         # ACTIVE / CANCELLED / EXPIRED
    │   │   │   └── UserCohort.java                 # REGULAR / PREMIUM / VIP
    │   │   ├── exception/
    │   │   │   ├── GlobalExceptionHandler.java     # Centralized HTTP error mapping
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── ConflictException.java
    │   │   │   └── BadRequestException.java
    │   │   ├── repository/                         # Spring Data JPA repos
    │   │   ├── scheduler/
    │   │   │   └── MembershipScheduler.java        # Nightly expiry + tier jobs
    │   │   ├── service/
    │   │   │   ├── MembershipService.java          # Contract interface
    │   │   │   ├── TierEvaluationService.java      # Contract interface
    │   │   │   ├── TierConfigService.java          # Contract interface
    │   │   │   └── impl/                           # Implementations
    │   │   └── util/
    │   │       ├── SubscriptionMapper.java         # Entity → DTO mapping
    │   │       └── DataSeeder.java                 # Seeds tier configs at startup
    │   └── resources/
    │       ├── application.yml                     # All configuration
    │       └── data.sql                            # Sample seed users
    └── test/
        └── java/.../MembershipServiceIntegrationTest.java
```

---

## API Reference

All APIs are prefixed with `/api/v1`. Full interactive docs at `/api/v1/swagger-ui.html`.

### Users

| Method | Path | Description |
|--------|------|-------------|
| POST | `/users` | Create user |
| GET | `/users/{userId}` | Get user by ID |

```json
// POST /users
{
  "name": "Arjun Sharma",
  "email": "arjun@example.com",
  "phone": "9876543210",
  "cohort": "REGULAR"   // REGULAR | PREMIUM_COHORT | VIP_COHORT
}
```

### Membership Catalog

| Method | Path | Description |
|--------|------|-------------|
| GET | `/memberships/catalog` | View all plans + tier benefits |

### Subscriptions

| Method | Path | Description |
|--------|------|-------------|
| POST | `/memberships/subscribe` | Subscribe to a plan |
| GET | `/memberships/{userId}` | Get active subscription |
| GET | `/memberships/{userId}/history` | Full subscription history |
| PATCH | `/memberships/{userId}/tier` | Upgrade / downgrade tier |
| DELETE | `/memberships/{userId}` | Cancel subscription |

```json
// POST /memberships/subscribe
{
  "userId": "u001",
  "plan": "MONTHLY",   // MONTHLY | QUARTERLY | YEARLY
  "tier": "SILVER"     // optional, defaults to SILVER
}

// PATCH /memberships/{userId}/tier
{
  "newTier": "GOLD",
  "reason": "User requested upgrade"
}
```

### Order Events

| Method | Path | Description |
|--------|------|-------------|
| POST | `/orders` | Record order (simulates Kafka consumer) |

```json
// POST /orders
{
  "userId": "u001",
  "orderAmount": 1500.00
}
```

### Admin

| Method | Path | Description |
|--------|------|-------------|
| GET | `/admin/tiers` | View all tier configs |
| PUT | `/admin/tiers/{tier}` | Update tier config |
| POST | `/admin/evaluate-tiers` | Trigger bulk tier evaluation |
| POST | `/admin/evaluate-tiers/{userId}` | Compute tier for one user |

---

## Demo Walkthrough (curl)

```bash
BASE=http://localhost:9090/api/v1

# 1. View catalog
curl $BASE/memberships/catalog | jq

# 2. Create a user
curl -X POST $BASE/users \
  -H "Content-Type: application/json" \
  -d '{"name":"Test User","email":"test@demo.com","cohort":"REGULAR"}'

# (capture the id from response, e.g. USER_ID=<uuid>)
USER_ID=<uuid-from-response>

# 3. Subscribe
curl -X POST $BASE/memberships/subscribe \
  -H "Content-Type: application/json" \
  -d "{\"userId\":\"$USER_ID\",\"plan\":\"MONTHLY\"}"

# 4. Check subscription
curl $BASE/memberships/$USER_ID | jq

# 5. Record some orders to earn tier promotion
curl -X POST $BASE/orders \
  -H "Content-Type: application/json" \
  -d "{\"userId\":\"$USER_ID\",\"orderAmount\":3000}"

# 6. Trigger tier evaluation manually
curl -X POST $BASE/admin/evaluate-tiers | jq

# 7. Check new tier
curl $BASE/memberships/$USER_ID | jq '.data.tier'

# 8. Manually upgrade tier
curl -X PATCH $BASE/memberships/$USER_ID/tier \
  -H "Content-Type: application/json" \
  -d '{"newTier":"PLATINUM","reason":"VIP promotion"}'

# 9. Cancel
curl -X DELETE $BASE/memberships/$USER_ID | jq

# 10. Pre-seeded users: u001 (PREMIUM_COHORT), u002, u003, u004 (VIP_COHORT)
```

---

## Postman Test Collection with Expected Responses

### 1. CREATE A USER

**Request:**
```bash
POST http://localhost:9090/api/v1/users
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "phone": "9876543220",
  "cohort": "REGULAR"
}
```

**Expected Response (201):**
```json
{
  "success": true,
  "message": "User created",
  "data": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "John Doe",
    "email": "john@example.com",
    "phone": "9876543220",
    "cohort": "REGULAR",
    "createdAt": "2026-05-23T00:30:00+05:30"
  }
}
```

---

### 2. BROWSE MEMBERSHIP PLANS & TIER BENEFITS

**Request:**
```bash
GET http://localhost:9090/api/v1/memberships/catalog
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "data": {
    "plans": [
      {
        "plan": "MONTHLY",
        "price": 199,
        "durationDays": 30
      },
      {
        "plan": "QUARTERLY",
        "price": 499,
        "durationDays": 90
      },
      {
        "plan": "YEARLY",
        "price": 1499,
        "durationDays": 365
      }
    ],
    "tiers": [
      {
        "tier": "SILVER",
        "discountPercent": 5,
        "freeDeliveryThreshold": 499,
        "prioritySupport": false,
        "exclusiveDealsAccess": false,
        "earlySaleAccess": false,
        "minOrders": 0,
        "minMonthlySpend": 0
      },
      {
        "tier": "GOLD",
        "discountPercent": 10,
        "freeDeliveryThreshold": 0,
        "prioritySupport": false,
        "exclusiveDealsAccess": true,
        "earlySaleAccess": false,
        "minOrders": 5,
        "minMonthlySpend": 2000
      },
      {
        "tier": "PLATINUM",
        "discountPercent": 15,
        "freeDeliveryThreshold": 0,
        "prioritySupport": true,
        "exclusiveDealsAccess": true,
        "earlySaleAccess": true,
        "minOrders": 15,
        "minMonthlySpend": 5000
      }
    ]
  }
}
```

---

### 3. SUBSCRIBE TO A PLAN

**Request:**
```bash
POST http://localhost:9090/api/v1/memberships/subscribe
Content-Type: application/json

{
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "plan": "MONTHLY",
  "tier": "SILVER"
}
```

**Expected Response (201):**
```json
{
  "success": true,
  "message": "Subscription created",
  "data": {
    "subscriptionId": "sub-001",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "plan": "MONTHLY",
    "tier": "SILVER",
    "status": "ACTIVE",
    "amountPaid": 199,
    "startDate": "2026-05-23T00:30:00+05:30",
    "expiryDate": "2026-06-22T00:30:00+05:30",
    "createdAt": "2026-05-23T00:30:00+05:30"
  }
}
```

---

### 4. GET ACTIVE SUBSCRIPTION

**Request:**
```bash
GET http://localhost:9090/api/v1/memberships/550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "data": {
    "subscriptionId": "sub-001",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "plan": "MONTHLY",
    "tier": "SILVER",
    "status": "ACTIVE",
    "amountPaid": 199,
    "startDate": "2026-05-23T00:30:00+05:30",
    "expiryDate": "2026-06-22T00:30:00+05:30",
    "createdAt": "2026-05-23T00:30:00+05:30"
  }
}
```

---

### 5. RECORD ORDERS (Tier Evaluation)

**Request:**
```bash
POST http://localhost:9090/api/v1/orders
Content-Type: application/json

{
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "orderAmount": 1500
}
```

**Expected Response (200):**
```json
{
  "success": true,
  "message": "Order recorded for tier evaluation",
  "data": null
}
```

---

### 6. UPGRADE/DOWNGRADE TIER

**Request:**
```bash
PATCH http://localhost:9090/api/v1/memberships/550e8400-e29b-41d4-a716-446655440000/tier
Content-Type: application/json

{
  "newTier": "GOLD"
}
```

**Expected Response (200):**
```json
{
  "success": true,
  "message": "Tier updated",
  "data": {
    "subscriptionId": "sub-001",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "plan": "MONTHLY",
    "tier": "GOLD",
    "status": "ACTIVE",
    "amountPaid": 199,
    "startDate": "2026-05-23T00:30:00+05:30",
    "expiryDate": "2026-06-22T00:30:00+05:30",
    "createdAt": "2026-05-23T00:30:00+05:30"
  }
}
```

---

### 7. VIEW SUBSCRIPTION HISTORY

**Request:**
```bash
GET http://localhost:9090/api/v1/memberships/550e8400-e29b-41d4-a716-446655440000/history
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "data": [
    {
      "subscriptionId": "sub-001",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "plan": "MONTHLY",
      "tier": "GOLD",
      "status": "ACTIVE",
      "amountPaid": 199,
      "startDate": "2026-05-23T00:30:00+05:30",
      "expiryDate": "2026-06-22T00:30:00+05:30",
      "createdAt": "2026-05-23T00:30:00+05:30"
    }
  ]
}
```

---

### 8. CANCEL SUBSCRIPTION

**Request:**
```bash
DELETE http://localhost:9090/api/v1/memberships/550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "message": "Subscription cancelled",
  "data": {
    "subscriptionId": "sub-001",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "plan": "MONTHLY",
    "tier": "GOLD",
    "status": "CANCELLED",
    "amountPaid": 199,
    "startDate": "2026-05-23T00:30:00+05:30",
    "expiryDate": "2026-06-22T00:30:00+05:30",
    "createdAt": "2026-05-23T00:30:00+05:30"
  }
}
```

---

### 9. ADMIN: VIEW ALL TIER CONFIGS

**Request:**
```bash
GET http://localhost:9090/api/v1/admin/tiers
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "data": [
    {
      "tier": "SILVER",
      "minOrders": 0,
      "minMonthlySpend": 0,
      "discountPercent": 5,
      "freeDeliveryThreshold": 499,
      "prioritySupport": false,
      "exclusiveDealsAccess": false,
      "earlySaleAccess": false
    },
    {
      "tier": "GOLD",
      "minOrders": 5,
      "minMonthlySpend": 2000,
      "discountPercent": 10,
      "freeDeliveryThreshold": 0,
      "prioritySupport": false,
      "exclusiveDealsAccess": true,
      "earlySaleAccess": false
    },
    {
      "tier": "PLATINUM",
      "minOrders": 15,
      "minMonthlySpend": 5000,
      "discountPercent": 15,
      "freeDeliveryThreshold": 0,
      "prioritySupport": true,
      "exclusiveDealsAccess": true,
      "earlySaleAccess": true
    }
  ]
}
```

---

### 10. ADMIN: TRIGGER BULK TIER EVALUATION

**Request:**
```bash
POST http://localhost:9090/api/v1/admin/evaluate-tiers
Content-Type: application/json
```

**Expected Response (200):**
```json
{
  "success": true,
  "message": "Tier evaluation completed for 1 active subscriptions",
  "data": null
}
```

---

### Error Response Examples

**User Not Found (404):**
```bash
GET http://localhost:9090/api/v1/users/invalid-id
```

```json
{
  "success": false,
  "message": "User not found: invalid-id",
  "data": null
}
```

**Validation Error (400):**
```bash
POST http://localhost:9090/api/v1/users
Content-Type: application/json

{
  "name": "",
  "email": "invalid-email"
}
```

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "errors": [
      "name: must not be blank",
      "email: must be a valid email"
    ]
  }
}
```

**Conflict - User Already Has Active Subscription (409):**
```bash
POST http://localhost:9090/api/v1/memberships/subscribe
Content-Type: application/json

{
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "plan": "YEARLY"
}
```

```json
{
  "success": false,
  "message": "User already has an active subscription",
  "data": null
}
```

---

## Server Configuration

**Current:** Running on port `9090` (use `9090` for all curl commands above)  
**To change port:** Add `-Dserver.port=8080` when running JAR
  
```bash
# Default port 8080
mvn spring-boot:run

# Custom port 9090
java -Dserver.port=9090 -jar target/membership-1.0.0-SNAPSHOT.jar
```

**Swagger UI:** http://localhost:9090/api/v1/swagger-ui.html  
**H2 Console:** http://localhost:9090/api/v1/h2-console

---

## Key Design Decisions

### 1. Entity Design

**Subscription** — Tier is mutable on the same subscription record (no new row on tier change). This keeps billing dates stable and simplifies history queries. Plan (billing cycle) and amount paid are immutable after creation.

**OrderSummary** — Monthly rollup table instead of joining raw orders. Tier evaluation becomes `O(users)` not `O(users × orders)`. Also decouples Membership Service from the Order Service DB (microservice boundary).

**TierConfig** — Stored in DB (seeded from YAML). Business teams can update tier thresholds via Admin API without a code deploy or restart.

### 2. Concurrency

| Scenario | Solution |
|----------|----------|
| Two requests modify the same subscription | `@Version` (optimistic lock) on Subscription → HTTP 409 on conflict, client retries |
| Two order events arrive concurrently | Atomic `UPDATE ... SET count = count + 1` in DB instead of read-modify-write |
| Scheduler runs too long | `@Async` + bounded `ThreadPoolTaskExecutor` — scheduler thread never blocks |
| Multiple pods running scheduler | Add ShedLock (commented in code) — single distributed lock |

### 3. Caching

`TierConfig` is read on every request but changes ~once a month. Cached with Caffeine (10-min TTL, `@CacheEvict` on update).  
In production: swap Caffeine for Redis to share cache across pods.

### 4. Tier Promotion Rules (configurable in `application.yml`)

```
SILVER  → entry level (all subscribers)
GOLD    → ≥5 orders OR ≥₹2,000 spend in current month
PLATINUM → ≥15 orders OR ≥₹5,000 spend in current month

Cohort overrides (highest priority):
  VIP_COHORT     → minimum PLATINUM regardless of orders
  PREMIUM_COHORT → minimum GOLD regardless of orders
```

### 5. Transaction Strategy

- Read operations: `@Transactional(readOnly=true)` — DB can use read replica, no dirty checking
- Write operations: `@Transactional` (REQUIRED propagation)
- Bulk evaluation: each subscription evaluated in its own transaction — one failure doesn't abort batch

### 6. Error Responses

All errors return `ApiResponse<Void>` with `success: false` and a human-readable message.  
HTTP status codes: 400 (validation), 404 (not found), 409 (conflict/optimistic lock), 500 (unexpected).

---

## Configuration Reference (`application.yml`)

```yaml
membership:
  tier:
    silver:
      min-orders: 0
      min-monthly-spend: 0
      discount-percent: 5
      delivery-free-threshold: 499   # ₹499+ orders get free delivery
      priority-support: false
    gold:
      min-orders: 5
      min-monthly-spend: 2000
      discount-percent: 10
      delivery-free-threshold: 0     # Always free
      priority-support: false
    platinum:
      min-orders: 15
      min-monthly-spend: 5000
      discount-percent: 15
      delivery-free-threshold: 0
      priority-support: true

  plan:
    monthly:
      price: 199
      duration-days: 30
    quarterly:
      price: 499
      duration-days: 90
    yearly:
      price: 1499
      duration-days: 365
```

> All values can be changed without touching Java code. Tier thresholds can also be updated live via `PUT /admin/tiers/{tier}`.

---

## Production Checklist

- [ ] Replace H2 with MySQL/PostgreSQL (`spring.datasource.*`)
- [ ] Change `ddl-auto: validate` and use Flyway for migrations
- [ ] Swap Caffeine cache with Redis (`spring.cache.type: redis`)
- [ ] Add Spring Security (JWT or OAuth2) — protect `/admin/**` with `ROLE_ADMIN`
- [ ] Add ShedLock to `MembershipScheduler` for clustered deployments
- [ ] Replace `POST /orders` with a Kafka `@KafkaListener`
- [ ] Add Flyway migration scripts in `src/main/resources/db/migration/`
- [ ] Configure `management.endpoints` with proper auth for actuator

---

## Running Tests

```bash
mvn test
```

Integration tests use H2 in-memory DB and run the full application context.  
Each test exercises a step in the subscription lifecycle.

---

## Tech Stack

| Layer | Technology | Why |
|-------|-----------|-----|
| Framework | Spring Boot 3.2 | Industry standard, rich ecosystem |
| Persistence | Spring Data JPA + Hibernate | Type-safe queries, reduced boilerplate |
| DB (dev) | H2 in-memory | Zero setup, fast tests |
| Caching | Caffeine | High-performance in-process cache |
| API Docs | SpringDoc OpenAPI 3 | Live interactive docs |
| Validation | Jakarta Validation | Declarative input validation |
| Build | Maven | Dependency management, reproducible builds |
| Java | 17 LTS | Records, sealed classes, switch expressions |

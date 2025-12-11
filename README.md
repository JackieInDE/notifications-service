# Notifications Service (Kotlin + Spring Boot)

This project implements a scalable **Notification Category Subscription** system designed to solve the "evolving notification types" problem. It transitions users from a legacy "Notification Type" subscription model to a "Category" based model, ensuring that users automatically receive notifications for new types added to their subscribed categories.

## Tech Stack

* **Language:** Kotlin (JDK 17)
* **Framework:** Spring Boot 3.3.0 (Web, Data JPA)
* **Database:** PostgreSQL 15 (Production), H2 (Testing)
* **Migration:** Flyway 10.x
* **Build Tool:** Maven
* **Containerization:** Docker & Docker Compose
* **Testing:** JUnit 5, MockK, Spring Boot Test

##  Architecture & Design Decisions

### 1. The Migration Strategy (Backfill)
To handle millions of existing users, the system includes a `UserCategoryBackfillRunner` that runs on startup (configurable via `app.backfill.enabled`).
* **Keyset Pagination:** Instead of standard OFFSET pagination (which degrades in performance), the runner uses **Keyset Pagination (Seek Method)** on User IDs. This ensures O(1) database performance regardless of how much data is processed.
* **Idempotency:** The runner safely handles restarts by checking existing records before insertion.

### 2. Dual-Read Logic (Zero Downtime)
To ensure no notifications are lost during the transition period or while the backfill is running:
1.  **Primary Check:** The system checks if the user is subscribed to the *Category* of the incoming notification (Future-proof).
2.  **Fallback Check:** If no category subscription is found, it falls back to the legacy *Notification Type* subscription table.

### 3. Concurrency Handling
The `RegistrationService` implements a **Dual-Write** strategy (writing to both Legacy and Category tables). It handles high-concurrency scenarios (e.g., duplicate requests) by leveraging database unique constraints and gracefully handling `DataIntegrityViolationException`.

## Getting Started

### Prerequisites
* **Docker & Docker Compose** (Recommended for running the app)
* **Java 17 JDK** (Only if running locally without Docker)

### Running with Docker

1.  **Build the Application JAR**
    ```bash
    mvn clean package -DskipTests
    ```

2.  **Start Services**
    This will start the PostgreSQL container and the Spring Boot Application container.
    ```bash
    docker-compose up --build -d
    ```

3.  **Check Logs**
    Wait until you see "Started NotificationsApplication" in the logs.
    ```bash
    docker-compose logs -f app
    ```

## API Usage

You can test the endpoints using `curl` or Postman.

### 1. Register a User
Registers a user for specific notification types. The system will automatically calculate and subscribe the user to the corresponding Categories.

* **Category A:** Contains `type1`, `type2`, `type3`, `type6`
* **Category B:** Contains `type4`, `type5`

**Request:**
```bash
curl -X POST -H "Content-Type: application/json" \
  http://localhost:8080/register \
  -d '{ "id": "bcce103d-fc52-4a88-90d3-9578e9721b36", "notifications": ["type1","type5"]}'
```

**Response:** `200 OK` (Empty body)



### 2. Send a Notification

Sends a notification. The system checks if the user is subscribed to the Category associated with the type.

**Request:**

```bash
curl -X POST -H "Content-Type: application/json" \
  http://localhost:8080/notify \
  -d '{ "userId": "bcce103d-fc52-4a88-90d3-9578e9721b36", "notificationType": "type5", "message": "your app rocks!"}'
```

**Response:**

```Plaintext
Notification sent
```

## Database Schema

- **`notification_category`**: Dictionary table for categories (e.g., A, B).
- **`notification_type_category`**: Mapping table. Maps specific types (type1...type6) to categories.
- **`user_notifications`**: (Legacy) Stores direct user-to-type subscriptions.
- **`user_category_subscription`**: (New) Stores derived user-to-category subscriptions.

## Testing

The project includes comprehensive Unit and Integration tests using H2 in-memory database.

To run the tests:

```bash
mvn test
```

**Test Coverage Includes:**

- **IntegrationTest**: Verifies the full flow (Register -> Database State -> Notify) and the Backfill logic.
- **Unit Tests**: Covers service logic, edge cases, and repository mocking.

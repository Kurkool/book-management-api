# Book Management API

A small Spring Boot REST service for managing books in MySQL.
Two endpoints (POST + GET) with
Buddhist-calendar date input, indexed author lookup, and Flyway-managed schema.

---

## Prerequisites

- **JDK 17** on PATH (`java -version`)
- **Docker** (Docker Desktop on Mac/Windows, or native engine on Linux)
- Maven is **not** required - use the bundled `./mvnw` (Linux/macOS) or `./mvnw.cmd` (Windows)

---

## Step 1: Clone and enter the project

```bash
git clone <repo-url>
cd book-management
```

---

## Step 2: Run the integration tests

This is the fastest way to verify everything works on your machine.
**Testcontainers brings its own MySQL** - you don't need to start any database manually.

```bash
./mvnw test
```

**Expected:**
```
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

**What happens under the hood (~40 seconds first time):**
1. Maven compiles the project.
2. Testcontainers pulls `mysql:8.0` if not cached (~700 MB).
3. A fresh MySQL container starts on a random port.
4. Spring Boot starts and Flyway applies `V1__create_books.sql`.
5. 12 integration tests run (POST happy path + leap-day edge case + 5 validation + 4 GET cases + smoke).
6. Container is torn down.

If Step 2 passes, the code is correct end-to-end. Stop here if you only need verification. Continue to Step 3 if you want to hit the endpoints with curl / Postman.

---

## Step 3: Start a MySQL container for the live server

```bash
docker run --name book-mysql \
  -e MYSQL_ROOT_PASSWORD=password \
  -e MYSQL_DATABASE=book_management \
  -p 3306:3306 \
  -d mysql:8.0
```

**What this does on first run:**
- Pulls `mysql:8.0` if not already cached.
- Starts MySQL with `root` / `password` on host port `3306`.
- The `MYSQL_DATABASE=book_management` env var triggers the official image to **create the `book_management` schema automatically** - no `CREATE DATABASE` by hand.

**Common issue - port 3306 already in use:** if you have native MySQL installed locally, either stop the service first (`Stop-Service MySQL80` in PowerShell admin on Windows) or change the host port (e.g. `-p 3307:3306` + set `DB_URL` accordingly in Step 4).

---

## Step 4: Wait until MySQL is ready (~5-10 seconds)

```bash
docker logs book-mysql 2>&1 | grep "ready for connections"
```

When that line appears, MySQL is accepting connections. If you start the server too early, you'll see `Connection refused`.

---

## Step 5: Start the Spring Boot server

```bash
./mvnw spring-boot:run
```

(Or in IntelliJ: open `src/main/java/com/example/bookmanagement/BookManagementApplication.java` and click ▶ next to `main()` - same result.)

**What happens:**
- Spring Boot connects to `localhost:3306` using defaults (`root` / `password` / `book_management`).
- **Flyway applies `V1__create_books.sql`** - creates the `books` table with the `idx_books_author` index.
- App listens on port `8080`.

You should see this near the end of startup:
```
INFO ... Successfully applied 1 migration to schema `book_management`
INFO ... Tomcat started on port 8080 (http) with context path ''
```

---

## Step 6: Try the API

In a new terminal, use these `curl` examples (or open Postman against `http://localhost:8080/books`).

### Create a book - `POST /books`

```bash
curl -X POST http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{
        "title": "สามก๊ก",
        "author": "เจ้าพระยาพระคลัง (หน)",
        "publishedDate": "2567-05-17"
      }'
```

`publishedDate` is in the **Buddhist calendar** (`yyyy-MM-dd`, BE year). Both request and response use BE format. Internally the service stores Gregorian (BE - 543) in MySQL so date math works natively; conversion happens only at the API boundary.

**Response - `201 Created`:**
```json
{
  "id": 1,
  "title": "สามก๊ก",
  "author": "เจ้าพระยาพระคลัง (หน)",
  "publishedDate": "2567-05-17"
}
```

### List books by author - `GET /books?author=...`

```bash
curl 'http://localhost:8080/books?author=Tester'
```

**Response - `200 OK`:**
```json
{
  "content": [
    {
      "id": 1,
      "title": "สามก๊ก",
      "author": "เจ้าพระยาพระคลัง (หน)",
      "publishedDate": "2567-05-17"
    }
  ],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

**Pagination** via the standard Spring params:
```bash
curl 'http://localhost:8080/books?author=Tester&page=0&size=10&sort=id,asc'
```

Backed by an index on `books(author)` to avoid full table scans.

### Validation errors - example

POST with a blank `title` to see the error format:

```bash
curl -X POST http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{"title":"","author":"Tester","publishedDate":"2567-05-17"}'
```

**Response - `400 Bad Request` (`application/problem+json`):**
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed",
  "errors": [
    { "field": "title", "message": "must not be blank" }
  ]
}
```

Other 400 cases:
- `author` blank -> `errors[].field == "author"`
- `publishedDate` resolves to Gregorian year <= 1000
- `publishedDate` resolves to Gregorian year > current year
- `publishedDate` malformed (e.g. `"2567/05/17"`)

---

## Useful commands

**Reboot of your machine - reuse the same container** (data persists):
```bash
docker start book-mysql
./mvnw spring-boot:run
```

**Wipe and start fresh:**
```bash
docker rm -f book-mysql
# then go back to Step 3
```

**Stop the app:** Ctrl-C in the terminal running `./mvnw spring-boot:run`.

**Override default connection** (point at a different MySQL):
```bash
DB_URL='jdbc:mysql://prod-host:3306/book_management' \
DB_USER='app' \
DB_PASSWORD='*****' \
./mvnw spring-boot:run
```

---

## Project details

### Endpoints

| Method | Path                       | Notes                                         |
|--------|----------------------------|-----------------------------------------------|
| POST   | `/books`                   | `publishedDate` accepted in Buddhist calendar |
| GET    | `/books?author={name}`     | Pagination via `page`, `size`, `sort` params  |

### Database schema (Flyway V1)

`src/main/resources/db/migration/V1__create_books.sql`:

```sql
CREATE TABLE books (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    title           VARCHAR(500) NOT NULL,
    author          VARCHAR(255) NOT NULL,
    published_date  DATE         NOT NULL,
    PRIMARY KEY (id),
    KEY idx_books_author (author)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

Flyway runs this **automatically** on app start (Step 5) and at the start of each integration-test JVM (Step 2). You never apply the SQL by hand.

### Tech stack

- Java 17
- Spring Boot 4.0.6 (Spring MVC, Spring Data JPA, Bean Validation)
- MySQL 8 (production) / Testcontainers MySQL 8 (tests)
- Flyway (schema migrations)
- Maven (build)

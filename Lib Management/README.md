# Library Management API

A REST API for a small library, built with **Java 17, Spring Boot 3, Spring Data JPA (Hibernate) and MySQL / H2**.
Librarians can add books and members, members can borrow and return books, and the app enforces the
library's rules (stock, borrowing limit, due dates and late fines). It comes with **Shelfwise**, a modern animated web page
built with plain HTML, CSS and JavaScript (no frameworks) that uses the API.

![Books screen](docs/screenshots/books.png)
![Loans screen](docs/screenshots/loans.png)

## Features

- **Books**: add, update, delete, list, search by title or author
- **Members**: register, list, view one member's loan history
- **Loans**: borrow a book, return a book, list current loans, list overdue loans
- **Business rules**
  - a book can be borrowed only if a copy is available
  - a member can hold at most **3** books at a time
  - a member can't borrow the same book twice at the same time
  - a loan is due in **14 days**; late returns cost **₹10 per day**
  - a book with loan history can't be deleted
- **Validation** of input (`@NotBlank`, `@Email`, `@Min`, `@Pattern`) with clear error messages
- **One error format** for every error, from a global exception handler
- **Swagger UI** to see and test every API
- **Tests**: unit tests with JUnit 5 + Mockito, integration tests with MockMvc (13 tests)
- **Web page (Shelfwise)**: glass-style cards, animated background, live stats that count up, sliding tabs,
  book cards with stock bars, pop-up forms with inline errors, toast messages, loan filters (borrowed / overdue / returned),
  light and dark theme saved in the browser, works on phones, and respects "reduce motion" settings

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.4 (Spring Web, Spring Data JPA, Validation) |
| ORM | Hibernate (through Spring Data JPA) |
| Database | H2 in-memory (default), MySQL 8 (`mysql` profile) |
| API docs | springdoc-openapi (Swagger UI) |
| Tests | JUnit 5, Mockito, MockMvc |
| Build | Maven (wrapper included) |
| Frontend | HTML, CSS (variables, grid, flexbox, keyframe animations), vanilla JavaScript (fetch API) |

## Project structure

```
src/main/java/com/veer/library
├── LibraryApplication.java      starts the app
├── controller/                  HTTP layer: receives requests, returns JSON
│   ├── BookController.java
│   ├── MemberController.java
│   └── LoanController.java
├── service/                     business rules
│   ├── BookService.java
│   ├── MemberService.java
│   └── LoanService.java         borrow / return / fine logic
├── repository/                  database access (Spring Data JPA interfaces)
├── entity/                      tables: Book, Member, Loan, LoanStatus
├── dto/                         request bodies with validation
├── exception/                   custom exceptions + GlobalExceptionHandler
└── config/DataLoader.java       adds sample data on first start
src/main/resources
├── application.properties       H2 settings (default)
├── application-mysql.properties MySQL settings
└── static/                      Shelfwise web page: index.html, style.css, app.js
src/test/java/com/veer/library
├── LoanServiceTest.java         unit tests (Mockito)
└── LibraryApiIntegrationTest.java  full API tests (MockMvc + H2)
```

## How to run

You need **JDK 17 or newer**. Maven is not needed; the project has the Maven wrapper.

**Windows (Command Prompt), from the project folder:**

```
mvnw.cmd spring-boot:run
```

**Or in Eclipse / STS / IntelliJ:** File > Import > Existing Maven Project, then run `LibraryApplication.java`.

Then open:

- App (Shelfwise web page): http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:librarydb`, user `sa`, no password)

### Run with MySQL

1. In MySQL: `CREATE DATABASE librarydb;`
2. Put your MySQL username and password in `src/main/resources/application-mysql.properties`
3. Run: `mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql`

Hibernate creates the tables (`books`, `members`, `loans`) by itself.

### Run the tests

```
mvnw.cmd test
```

## API endpoints

| Method | URL | What it does |
|---|---|---|
| GET | `/api/books` | all books (`?search=java` to search) |
| GET | `/api/books/{id}` | one book |
| POST | `/api/books` | add a book |
| PUT | `/api/books/{id}` | update a book |
| DELETE | `/api/books/{id}` | delete a book |
| GET | `/api/members` | all members |
| GET | `/api/members/{id}` | one member |
| POST | `/api/members` | register a member |
| GET | `/api/members/{id}/loans` | a member's loans |
| POST | `/api/loans/borrow` | borrow: `{"memberId": 1, "bookId": 2}` |
| PUT | `/api/loans/{id}/return` | return a book, fine is calculated |
| GET | `/api/loans` | all loans (`?status=BORROWED` or `RETURNED`) |
| GET | `/api/loans/overdue` | loans past their due date |

Example request body for `POST /api/books`:

```json
{ "title": "Clean Code", "author": "Robert C. Martin", "isbn": "9780132350884", "totalCopies": 2 }
```

Example error (borrowing when no copy is left), HTTP 409:

```json
{ "status": 409, "error": "Conflict", "messages": ["No copies of 'Clean Code' are available right now"], "timestamp": "..." }
```

## HTTP status codes used

| Code | When |
|---|---|
| 200 OK | read or update worked |
| 201 Created | book, member or loan created |
| 204 No Content | book deleted |
| 400 Bad Request | invalid input (validation failed, bad JSON) |
| 404 Not Found | id doesn't exist |
| 409 Conflict | a library rule was broken |

## What I would add next

- Spring Security with JWT login (librarian vs member roles)
- Pagination on the book list (`Pageable`)
- Response DTOs instead of returning entities
- Flyway for database migrations
- Docker and Docker Compose for the app + MySQL
- Email reminders before the due date

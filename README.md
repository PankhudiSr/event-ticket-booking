# EventHub - Event Ticket Booking System

A full-stack ticket booking application: a **Java / Spring Boot REST API** (JWT auth, JPA, test-driven)
and a **React + Tailwind CSS single-page app**.

Users register, browse and search upcoming events, book a chosen number of tickets and cancel bookings
before the event starts. Admins manage the event catalogue (create, update, delete, add seats).

> **Status note:** every file in this repo was written without being able to download dependencies, so
> the code has **not been compiled or run yet** and no test results exist. Follow
> [Run the tests](#run-the-tests) first and fix anything the compiler or tests flag. See
> [Test report](#test-report) for where to record the results.

## Tech stack

| Layer    | Technology |
|----------|------------|
| Backend  | Java 21, Spring Boot 3.3 (Web, Data JPA, Security, Validation), jjwt 0.12 |
| Database | H2 **file** database by default (persisted in `backend/data/`), PostgreSQL via the `postgres` profile |
| Frontend | React 18, React Router 6, Tailwind CSS 3, Vite 5 (HTML5 + CSS3) |
| Tests    | JUnit 5, Mockito, AssertJ, Spring MockMvc, JaCoCo coverage |

## Project structure

```
backend/                      Spring Boot API
  src/main/java/com/eventhub/
    domain/                   Entities with business rules (Event, Booking, User)
    repository/               Spring Data repositories (+ pessimistic lock finder)
    service/                  AuthService, EventService, BookingService, search specifications
    security/                 JWT creation/validation, auth filter, JSON 401/403 handlers
    config/                   Security, Clock/PasswordEncoder beans, admin seeder
    web/                      REST controllers, DTO records, uniform error handling
  src/test/java/...           Unit tests (*Test) and HTTP-level tests (*IT)
frontend/                     React SPA (Vite + Tailwind)
docker-compose.yml            Optional PostgreSQL
prompts/                      AI chat history export (required by the assessment)
```

## Run it locally

Prerequisites: **JDK 21+**, **Maven 3.9+**, **Node 18+** (Docker is optional, only for PostgreSQL).

### 1. Backend

```bash
cd backend
mvn spring-boot:run
```

The API starts on <http://localhost:8080>. Data is stored in `backend/data/eventhub.mv.db`.

On first start an admin account is created:

| Email | Password |
|-------|----------|
| `admin@eventhub.local` | `Admin@12345` |

Override with the `ADMIN_EMAIL` / `ADMIN_PASSWORD` / `ADMIN_NAME` environment variables. Set `JWT_SECRET`
(at least 32 characters) for any real deployment.

**Using PostgreSQL instead of H2**

```bash
docker compose up -d                                   # from the repo root
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Connection settings can be changed with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

### 2. Frontend

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies `/api` to `http://localhost:8080` (change with
`VITE_API_TARGET`), so there is no CORS setup needed in development. Set `VITE_CURRENCY` (default `USD`)
to change how prices are formatted. `npm run build` produces a static bundle in `frontend/dist`.

## API reference

All endpoints except `/api/auth/*` need `Authorization: Bearer <token>`. Errors share one shape:
`{ "status": 409, "error": "Conflict", "message": "...", "fieldErrors": { "field": "..." } }`.

| Method & path | Who | Description |
|---------------|-----|-------------|
| `POST /api/auth/register` | public | `{name, email, password}` → `201 {token, user}`. Always creates a `USER`. |
| `POST /api/auth/login` | public | `{email, password}` → `200 {token, user}` |
| `GET /api/events` | user | Upcoming events, soonest first |
| `GET /api/events/search` | user | Query params: `name`, `venue` (partial, case-insensitive), `category`, `from`, `to` (ISO instants), `minPrice`, `maxPrice`. Upcoming events only. |
| `POST /api/events` | admin | Create `{code, name, venue, category, startsAt, price, seats}` |
| `PUT /api/events/{id}` | admin | Update details (seats are changed only via add-seats) |
| `DELETE /api/events/{id}` | admin | Delete (refused with 409 if the event has bookings) |
| `POST /api/events/{id}/add-seats` | admin | `{seats: 50}` |
| `POST /api/events/{id}/book` | user | `{tickets: 2}` → `201` booking |
| `GET /api/bookings/me` | user | The caller's bookings, newest first |
| `POST /api/bookings/{id}/cancel` | owner | Cancel a booking |

### Business rules and where they live

| Rule | Behaviour | Enforced in |
|------|-----------|-------------|
| Unique event code | Codes are trimmed/upper-cased; duplicates on create or update → `409` | `EventService` (+ DB unique constraint) |
| Ticket count | Whole number ≥ 1 and ≤ seats available, otherwise `400` and seats unchanged (`1.5` is rejected, not truncated) | `BookingService`, `Event.reserve`, Jackson config |
| No past events | Event whose start time has passed → `409` on booking | `BookingService` / `Event.hasStarted` |
| Booking record | user, event, tickets, `totalPrice` = price at booking × tickets, `bookedAt`, status `CONFIRMED`/`CANCELLED` | `Booking`, `BookingService` |
| Cancellation | Owner only (`403` otherwise), only before the event starts, returns seats, never twice (`409`) | `BookingService` |
| Overselling | Booking and cancelling lock the event row (`SELECT … FOR UPDATE`) | `EventRepository.findByIdForUpdate` |

## Run the tests

```bash
cd backend
mvn verify
```

* Unit tests: `EventTest`, `JwtServiceTest`, `AuthServiceTest`, `EventServiceTest`, `BookingServiceTest`
  (the booking tests use a frozen `Clock`, so "event already started" cases are deterministic).
* HTTP-level tests (`*IT`): `AuthControllerIT`, `EventControllerIT`, `BookingControllerIT` run the full
  Spring context against an in-memory H2 used **only by the tests**.
* Reports: `backend/target/surefire-reports/` (results) and `backend/target/site/jacoco/index.html` (coverage).

## Test report

_Not recorded yet._ After running `mvn verify`, paste the summary here (tests run / failures / skipped) and
the JaCoCo line-coverage figure, for example:

```
Tests run: N, Failures: 0, Errors: 0, Skipped: 0
Line coverage: NN%
```

## Screenshots

_Add screenshots of the running app here (login, events dashboard, booking dialog, My Bookings, admin
console) after you have started it, e.g. `docs/screenshots/events.png`._

## Development process

The backend was built test-first, and the git history reflects that order:

1. `test: … (red)` - tests added for a feature before any implementation exists
2. `feat: … (green)` - the implementation that satisfies them
3. `refactor: …` - behaviour-preserving cleanups

Domain rules sit on the entities (`Event`, `Booking`), orchestration in services, and HTTP concerns
(validation, status codes, serialisation) in controllers/DTOs, so each layer can be tested on its own.
Every commit that involved AI carries a `Co-authored-by` trailer.

## My AI Usage

**Tools used:** Claude (Anthropic) in an agentic coding session.

**How I used it** _(edit to match what actually happened)_:

* Had Claude read the assignment and generate the project structure for a Java/Spring Boot backend
  (the brief lists Node, Python and Ruby; Java was chosen instead).
* Had it write the tests first (domain, service and HTTP level), commit them, then write the
  implementation to satisfy them, and finally a small refactor.
* Had it generate the React/Tailwind frontend: auth pages, event dashboard with filters, booking modal,
  My Bookings, and the admin console.
* Had it review its own concurrency handling. That review changed the design: `Event` uses
  `@DynamicUpdate` so editing details cannot overwrite the seat count with a stale value, and the
  booking→event association is lazy so cancellation takes the row lock before reading the seat count.

**Reflection** _(write this in your own words before submitting)_: what AI sped up, what you had to
check or correct yourself, anything you would not trust it with, and what you would do differently.
Be ready to explain every class in this repository in the interview.

The full, unedited chat history is in [`prompts/`](prompts/).

## Possible next steps

* Pagination for the events list and bookings.
* Refresh tokens / token revocation.
* Frontend component tests (Vitest + Testing Library) and an end-to-end test (Playwright).
* Deployment (e.g. backend on Render/Fly.io with PostgreSQL; frontend on Vercel/Netlify with a rewrite rule that
  forwards `/api/*` to the deployed API, because the SPA calls relative `/api` URLs. `VITE_API_TARGET` only affects
  the local dev proxy).

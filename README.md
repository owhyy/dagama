# DaGama

A small travel itinerary planner: **Trip → Day → Stop**.
Each stop has a description, a duration, expenses, and photos.

## Stack

Java 27 · Spring Boot 4.2 · H2 (file) · Thymeleaf · htmx 4.0.2 · Oat 1.1.0

## Run

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>.

H2 console: <http://localhost:8080/h2-console> — JDBC URL
`jdbc:h2:file:./data/dagama`, user `sa`, empty password.

## Autoreload

Spring Boot DevTools restarts the app when compiled classes change, and
`spring-boot:run` serves `src/main/resources` directly, so template and static
changes show up on refresh without a restart.

Keep `./mvnw spring-boot:run` running and recompile in another terminal after
Java changes:

```bash
./mvnw compile
```

DevTools also enables LiveReload; use a browser extension to refresh
automatically.

## Test

```bash
./mvnw test
```

## Reset data

Stop the app and delete `./data/`.

## API

REST endpoints live under `/api`. See the running app for the full surface:

| Method | Path | Purpose |
|---|---|---|
| GET/POST | `/api/trips` | List / create trips |
| GET/PUT/DELETE | `/api/trips/{id}` | Trip detail / update / delete |
| POST | `/api/trips/{id}/days` | Add a day |
| GET/PUT/DELETE | `/api/days/{id}` | Day detail / update / delete |
| POST | `/api/days/{id}/stops` | Add a stop |
| GET/PUT/DELETE | `/api/stops/{id}` | Stop detail / update / delete |
| POST | `/api/stops/{id}/expenses` | Add an expense |
| GET/DELETE | `/api/expenses/{id}` | Expense detail / delete |
| GET | `/api/trips/{id}/summary` | Trip totals |
| POST/GET | `/api/stops/{id}/photos` | Upload / list photos |
| GET/DELETE | `/api/photos/{id}` | Photo content / delete |

## Web UI

The server-rendered UI starts at <http://localhost:8080/trips>. Oat and htmx
are vendored under `src/main/resources/static`; htmx only boosts navigation
and adds delete confirmations, so every flow works with JavaScript disabled.

| Path | Purpose |
|---|---|
| `GET /trips` | Trip list |
| `GET /trips/new` | Create trip form |
| `GET /trips/{id}` | Whole itinerary tree: days, stops, expenses, photos |

## Patterns

MVC, layered architecture, Repository, DTO, Facade, Composite, Strategy.

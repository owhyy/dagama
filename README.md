# DaGama

A small travel itinerary planner built with Spring Boot. A **trip** is made of
**days**, and each day holds **stops** with a description, a duration, expenses,
and photos.

## Stack

Java 27 · Spring Boot 4.2 · H2 (file) · Thymeleaf · htmx 4.0.2 · Oat 1.1.0

## Run

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>.

H2 console: <http://localhost:8080/h2-console> — JDBC URL
`jdbc:h2:file:./data/dagama`, user `sa`, empty password.

## Test

```bash
./mvnw test
```

## Reset data

Stop the app and delete `./data/`.

## Features

- Create, edit, and delete trips with destination, dates, description, and
  currency (RON, EUR, or USD).
- Add, edit, and delete days with an optional date and title.
- Add, edit, and delete stops with a name, description, and duration.
- Add and delete expenses with a category and amount; totals are shown per
  stop, per day, and for the whole trip.
- Upload, view, and delete photos; image bytes are stored as H2 BLOBs.
- Inline editing for trip fields and modal dialogs for day and stop editing.

## API

JSON endpoints live under `/api`. Validation failures and missing resources
are reported as `ProblemDetail` responses.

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

## Web UI

The server-rendered UI starts at <http://localhost:8080/trips>. Oat and htmx are
vendored under `src/main/resources/static`. htmx only boosts navigation and
handles inline saves, so every flow also works with JavaScript disabled.

| Path | Purpose |
|---|---|
| `GET /trips` | Trip list |
| `GET /trips/new` | Create trip form |
| `GET /trips/{id}` | Itinerary: days, stops, expenses, and photos |
| `GET /trips/{id}/edit` | Full trip edit form |

## Project layout

```text
src/main/java/uvt/sp/dagama/
├── trip/        Trip entity, service, API controller, DTOs
├── day/         Day entity, repository, DTOs and summaries
├── stop/        Stop entity, repository, DTOs
├── expense/     Expense entity, category, DTOs
├── photo/       Photo entity and repository
├── common/      ProblemDetail advice and NotFoundException
└── web/         Thymeleaf page controller
src/main/resources/
├── templates/   Thymeleaf pages and fragments
└── static/      Vendored Oat CSS and htmx
```

## Design

The code follows an MVC layout: page and API controllers call `TripService`,
which owns the transactions and works through Spring Data repositories and JPA
entities. API responses and view data use immutable record DTOs.

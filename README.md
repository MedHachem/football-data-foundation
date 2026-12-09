# football-data-foundation

A production-ready football reference-data foundation for the African football gaming
platform (Football Bingo, Contextinho, Possession Play): countries, players, clubs,
competitions, seasons, career history, trophies, and data provenance. On top of that
foundation this repository also now contains **Football Bingo**, the first playable game
(see "Football Bingo" below) - everything else remains the shared data layer the other two
games are built on top of.

Stack: Java 17, Spring Boot 3.3, PostgreSQL, Flyway, Spring Data JPA, Caffeine, springdoc-openapi.

## Why real data isn't needed to start

The real African football dataset isn't complete yet, so this project ships with a
**synthetic mock dataset** (fictional players, synthetic career records) that is loaded
only under the `dev` Spring profile, generated deterministically by
`MockFootballDataGenerator` (see `seed/dev/README.md` for full disclosure). Production
starts with an empty, schema-only database that real data is imported into progressively.

## Running locally

```
createdb football_data_dev
export SPRING_PROFILES_ACTIVE=dev
export DATABASE_URL=jdbc:postgresql://localhost:5432/football_data_dev
export DATABASE_USERNAME=football_dev
export DATABASE_PASSWORD=football_dev
mvn spring-boot:run
```

On first boot: Flyway applies the 26 schema migrations, then `DevDataSeeder` loads the
mock dataset (~300 players, ~30 clubs, ~680 club-history rows, ~450 competition
participations, ~65 trophies). Subsequent restarts skip reseeding unless the seed files
changed (checksum-based) or `SEED_FORCE_RESEED=true` is set.

The API is now live at `http://localhost:8080/api/v1/...` - try:

```
curl http://localhost:8080/api/v1/competitions
curl "http://localhost:8080/api/v1/players?nationalityIso3=NGA&size=5"
```

Swagger UI: **http://localhost:8080/swagger-ui.html** (OpenAPI JSON at `/v3/api-docs`).

To regenerate the mock dataset itself: see `src/main/resources/seed/dev/README.md`.

## REST API

Base path: **`/api/v1`**. Every response is a plain JSON DTO - no JPA entity is ever
serialized directly. All endpoints are `GET`, read-only, and public (see "Security model"
below).

### Players

| Method | Path | Description |
|---|---|---|
| GET | `/players` | Paginated search - query params: `nameQuery`, `nationalityIso3`, `positionCode`, `clubId`, `competitionId`, `verificationStatus` (`MOCK`\|`UNVERIFIED`\|`VERIFIED`), `syntheticOnly`, plus `page`/`size`/`sort` |
| GET | `/players/autocomplete?prefix=&limit=` | Prefix autocomplete (`limit` 1-50, default 10) |
| GET | `/players/{id}` | Player detail |
| GET | `/players/{id}/career` | Club-by-club career history |
| GET | `/players/{id}/competitions` | Competition participation history |
| GET | `/players/{id}/trophies` | Trophies and individual awards |

**Example** - `GET /api/v1/players?nationalityIso3=NGA&positionCode=GK&size=2`:

```json
{
  "content": [
    {
      "id": 160, "firstName": "Thabo", "lastName": "Khune", "displayName": "Thabo Khune",
      "nationalityIso3": "ZAF", "nationalityName": "South Africa",
      "positionCode": "GK", "positionName": "Goalkeeper",
      "retired": false, "synthetic": true, "verificationStatus": "MOCK"
    }
  ],
  "page": 0, "size": 2, "totalElements": 30, "totalPages": 15, "first": true, "last": false
}
```

**Example** - `GET /api/v1/players/1`:

```json
{
  "id": 1, "firstName": "Oluwaseun", "lastName": "Adebanjo", "displayName": "Oluwaseun Adebanjo",
  "dateOfBirth": "2009-04-27", "dateOfBirthConfidence": "EXACT", "gender": "MALE",
  "nationalityIso3": "NGA", "nationalityName": "Nigeria", "secondaryNationalityIso3": null,
  "positionCode": "RB", "positionName": "Right-Back", "heightCm": 170,
  "retired": false, "synthetic": true, "verificationStatus": "MOCK", "aliases": []
}
```

A player that doesn't exist returns `404`:

```json
{
  "timestamp": "2026-12-08T10:46:11.108Z", "status": 404, "error": "Not Found",
  "message": "Player not found: 999999999", "path": "/api/v1/players/999999999", "fieldErrors": []
}
```

### Competitions

| Method | Path | Description |
|---|---|---|
| GET | `/competitions` | List all competitions (cached) |
| GET | `/competitions/{id}` | Competition detail |
| GET | `/competitions/{id}/seasons` | Editions (`competition_season`) the competition has run, ordered by season |
| GET | `/competitions/{id}/seasons/{seasonId}/participants` | Players who appear in that specific edition |

### Eligibility

Nested under a player, since every check is "does/did this player...":

| Method | Path | Description |
|---|---|---|
| GET | `/players/{playerId}/eligibility/club?clubId=&onDate=YYYY-MM-DD` | Was the player registered at this club on this date? |
| GET | `/players/{playerId}/eligibility/competition?competitionSeasonId=` | Did the player participate in this competition edition? |
| GET | `/players/{playerId}/eligibility/nationality?countryId=` | Does the player hold this nationality (primary or secondary)? |

**Example** - `GET /api/v1/players/1/eligibility/club?clubId=1&onDate=2026-08-01`:

```json
{ "eligible": true, "reason": "Player has a player_club_history record placing them at this club on 2026-08-01" }
```

### Football Bingo

Base path `/api/v1/bingo`. Unlike every other endpoint in this API, answer submission is a
**write** - see "Football Bingo" below for why that's still served with no authentication.

| Method | Path | Description |
|---|---|---|
| GET | `/bingo/today` | Today's 4x4 challenge. Omit `participantId` to just see the puzzle; supply it to create/resume that participant's session and include their progress |
| POST | `/bingo/sessions/{sessionId}/answers` | Submit `{ participantId, cellId, playerId }` as an answer for one cell |
| GET | `/bingo/sessions/{sessionId}/progress?participantId=` | Current state of an in-progress (or just-finished) session |
| GET | `/bingo/sessions/{sessionId}/result?participantId=` | Final score once a session is `COMPLETED` or `EXPIRED`; `409` if still in progress |
| GET | `/bingo/history?participantId=` | Paginated past results for a participant, newest first |

**Example** - `GET /api/v1/bingo/today?participantId=3fa85f64-5717-4562-b3fc-2c963f66afa6`:

```json
{
  "challengeId": 1, "challengeDate": "2026-12-08", "expiresAt": "2026-12-09T00:00:00Z",
  "minVerificationStatus": "VERIFIED",
  "sessionId": 1, "sessionStatus": "IN_PROGRESS",
  "totalScore": 0, "answeredCount": 0, "totalCells": 16,
  "cells": [
    {
      "id": 1, "row": 0, "col": 0, "category": "NATIONALITY", "difficulty": "EASY", "points": 10,
      "promptText": "Name a player from Nigeria",
      "answered": false, "correct": null, "submittedPlayerId": null, "submittedPlayerName": null
    }
  ]
}
```

**Example** - `POST /api/v1/bingo/sessions/1/answers` with
`{"participantId":"3fa85f64-5717-4562-b3fc-2c963f66afa6","cellId":1,"playerId":1}`:

```json
{
  "cellId": 1, "playerId": 1, "correct": true, "pointsAwarded": 10,
  "sessionStatus": "IN_PROGRESS", "totalScore": 10, "answeredCount": 1, "totalCells": 16
}
```

A player that fails the challenge's verification policy, or has already been used elsewhere
in the grid, is rejected with `409` **before** anything is persisted - no cell slot is
consumed by an invalid submission (see "Invalid vs. incorrect" below):

```json
{
  "timestamp": "2026-12-08T11:02:47.331Z", "status": 409, "error": "Conflict",
  "message": "Player does not meet this challenge's verification policy (requires at least VERIFIED, player is MOCK)",
  "path": "/api/v1/bingo/sessions/1/answers", "fieldErrors": []
}
```

### Validation and errors

Every non-2xx response has this shape (`fieldErrors` only populated for validation failures):

```json
{
  "timestamp": "2026-12-08T10:51:22.815Z", "status": 400, "error": "Bad Request",
  "message": "Request validation failed", "path": "/api/v1/players",
  "fieldErrors": [{ "field": "nameQuery", "message": "size must be between 0 and 200" }]
}
```

| Situation | Status |
|---|---|
| Resource not found | 404 |
| Invalid path/query parameter (non-positive id, oversized string, bad enum value, wrong type, missing required param) | 400 |
| Anything unexpected | 500 (generic message only - no stack trace in the response body) |

### Pagination

`page` (0-indexed), `size` and `sort` (e.g. `sort=displayName,asc`) are standard Spring Data
query params. Page size is capped at **100** regardless of what's requested (enforced at the
controller boundary, not just configuration - see `PageResponse.MAX_PAGE_SIZE` /
`PageResponse.capPageSize`, shared by `PlayerController` and `BingoController`).

## Security model

**There is no authentication anywhere in this application** - no `spring-boot-starter-security`
dependency, no login, no API keys. This is a deliberate decision, not an oversight:

- Every endpoint this API exposes is **read-only** and operates over the reference dataset
  (real data in prod, synthetic in dev) - there is nothing here a public game client
  shouldn't be able to read. The one exception is `POST /bingo/sessions/{id}/answers`, a
  genuine write - but it writes only game-play data scoped to an opaque, client-generated
  `participantId` (not a real account), the server independently re-validates every fact the
  request implies, and there is nothing in that data worth protecting with a login a public
  game wouldn't otherwise need. See "Football Bingo" below for the full reasoning.
- The one operation in the codebase that *writes* data outside of seeding -
  `PlayerSimilarityService.scanForDuplicateCandidates()` (populates `player_duplicate_flag`
  for a human to review) - is **not wired to any HTTP endpoint**. It stays an internal,
  service-level operation (callable from a scheduled job or an admin tool later). This is
  the actual enforcement of "protect administrative/data-modification operations": they
  simply aren't reachable over HTTP at all yet.
- CORS (`WebConfig`) allows any origin to make `GET` requests under `/api/v1/**` - there are
  no cookies or credentials anywhere in this app, so there's nothing a cross-origin request
  could steal.
- `GlobalExceptionHandler`'s catch-all never returns exception messages or stack traces to
  the client (logged server-side only) - standard information-disclosure hygiene regardless
  of auth.

**When this changes**: the moment a write or administrative endpoint is added (e.g.
exposing the duplicate-scan trigger, or a future "mark record VERIFIED" endpoint for human
reviewers), that is the point to add `spring-boot-starter-security` scoped to *that*
endpoint - not to the read API, which should stay public. `ApiSecurityAndProductionReadinessIT`
locks in the current posture (no `Authorization` header anywhere, no endpoint ever returns
401/403) so that change would be a visible, deliberate one, not an accident.

## Football Bingo

The first game built on top of the data foundation: a daily 4x4 grid where each cell asks
the player to name a real footballer matching a criterion (a club, a nationality, a
competition, a trophy, or a playing position). This module adds **no new football data** -
it only reads clubs/countries/competitions/positions/players that already exist and
generates puzzles and validates answers against them.

### Domain model

Six new tables, all under the `bingo_` prefix, that *reference* the existing football
schema rather than duplicate it:

| Table | Purpose | References existing data via |
|---|---|---|
| `bingo_cell_category` | Static taxonomy: `CLUB`, `NATIONALITY`, `COMPETITION`, `TROPHY`, `POSITION` | - |
| `bingo_challenge` | One row per calendar day (`uq_bingo_challenge_date`) | - |
| `bingo_cell` | One of a challenge's 16 cells; exactly one of `club_id`/`country_id`/`competition_id`/`player_position_id` is set (`ck_bingo_cell_exactly_one_criterion`, Postgres `num_nonnulls()`) | `club`, `country`, `competition`, `player_position` |
| `bingo_game_session` | One participant's attempt at one challenge (`uq_bingo_session_challenge_participant`) | - |
| `bingo_player_answer` | One submitted answer for one cell in one session; `uq_bingo_answer_session_cell` blocks re-answering a cell, `uq_bingo_answer_session_player` blocks reusing a player in the same grid | `player` |
| `bingo_result` | Finished session's score, frozen once (`uq_bingo_result_session`); denormalizes `participant_id` for a future leaderboard query (`idx_bingo_result_challenge_score`) without a join | - |

All new IDs are `BIGINT IDENTITY`, consistent with every existing table in this schema -
*except* `participant_id` (`bingo_game_session`, `bingo_result`), which is a client-generated
`UUID`. That's deliberate: there is no `User`/account entity anywhere in this foundation, and
adding one just for Bingo would be exactly the kind of premature abstraction the brief asked
to avoid. A `participantId` is just "whoever the Angular client says is playing" - an opaque
identifier, not an authenticated identity. If a real account system is added later, swapping
this UUID for a foreign key to it is a contained, additive migration; nothing about the
current design blocks that.

### Generation algorithm

`BingoChallengeService` seeds a `Random` with `challengeDate.toEpochDay()` so a day's puzzle
is reproducible, not stored-then-replayed. Categories are cycled and shuffled across the 16
cells; for each cell a concrete criterion (e.g. "Al Ahly", "Nigeria", "position GK") is
picked and accepted only if at least 2 real players in the data actually satisfy it (falling
back to `NATIONALITY`, always solvable, after 20 failed attempts) - so no cell is ever
unwinnable against the current dataset. Difficulty is a fixed per-category tier:

| Category | Difficulty | Points | Why |
|---|---|---|---|
| `NATIONALITY`, `POSITION` | EASY | 10 | Every player has exactly one of each - broadest pool |
| `CLUB`, `COMPETITION` | MEDIUM | 20 | Narrower pool |
| `TROPHY` | HARD | 30 | Narrowest pool |

Completing all 16 cells correctly adds a flat **+50** bonus. This is a deliberately simple
v1 heuristic (fixed tiers, not a computed rarity score) - documented as such in
`BingoChallengeService`'s class javadoc alongside the rest of the generation algorithm.

### Validation: invalid vs. incorrect

Every fact behind a submitted answer is re-derived from the database inside
`BingoAnswerService` - the client's own notion of "is this player eligible" is never trusted.
A submission is one of two outcomes:

- **Invalid** - rejected with `409`/`404` *before* anything is written: unowned or unknown
  session, session not `IN_PROGRESS` (completed, or past the challenge's `expires_at`,
  checked lazily on every call), unknown cell, cell from a different challenge, cell already
  answered, unknown player, player below the challenge's `minVerificationStatus`, or player
  already used elsewhere in this grid. **No cell slot is consumed** by an invalid submission
  - the player can retry that cell.
- **Incorrect** - everything above passes, but the named player doesn't actually satisfy the
  cell's criterion. This **is** persisted (`isCorrect=false`, `pointsAwarded=0`) and **does**
  consume the slot - guessing wrong is a real, final answer, not a free retry.

Correctness itself is answered by four new `PlayerEligibilityService` methods added for this
feature (reusing the existing `EligibilityResult` DTO so Bingo doesn't invent its own
yes/no-with-reason shape): `checkClubHistoryEligibility` (ever played for this club, any
date), `checkCompetitionHistoryEligibility` and `checkTrophyEligibility` (participated in /
won a trophy in any edition of this competition), and `checkPositionEligibility`. The
existing `checkNationalityEligibility` is reused unchanged for the `NATIONALITY` category.

### Verification policy

Only players at or above a configurable `VerificationStatus` tier can be accepted as answers
- `app.bingo.default-min-verification-status` (default `VERIFIED`). This is resolved once,
at challenge-generation time, into that challenge's own `min_verification_status` column -
so changing the property later affects only challenges generated afterwards, never rewrites
a challenge already in progress. `app.bingo.challenge-duration-hours` (default `24`) controls
how long a daily challenge accepts submissions for, counted from midnight UTC on its date.

### Concurrency

No pessimistic locking. The same unique constraints that define correctness
(`uq_bingo_challenge_date`, `uq_bingo_session_challenge_participant`,
`uq_bingo_answer_session_cell`, `uq_bingo_answer_session_player`) are also what makes
concurrent requests safe: application-level pre-checks run first, but if two requests race
past them, the database allows exactly one insert to win and the loser's
`DataIntegrityViolationException` is translated to a `409 Conflict` - never a `500`, never a
duplicate row. Verified directly in `BingoAnswerServiceIT` with concurrent submissions
against both the same cell and the same player.

### Frontend

A playable Angular 18 client for Football Bingo lives in `frontend/` - see
`frontend/README.md` for its architecture, design system, and how to run it locally alongside
this backend. It talks to this API exclusively through the endpoints documented above; no
gameplay rule is computed or duplicated client-side.

## Architecture decisions

- **Flyway migrations are schema-only.** Mock data is never a migration - it's loaded by
  `DevDataSeeder`, a `@Profile("dev")` + `app.seed.mock-data.enabled`-gated
  `ApplicationRunner` reading the checked-in CSV files under `seed/dev/`.
- **Two independent layers keep mock data out of production**: the dev-only seeder, and a
  `@Profile("prod")` `ProdSyntheticDataGuard` that refuses to let the app start if any
  `is_synthetic = true` row exists (covers the "a dev DB snapshot got restored into prod"
  scenario, not just "someone set the wrong Spring profile").
- **`is_synthetic` and `verification_status` are independent axes.** The former marks a
  row as part of the synthetic dataset; the latter (MOCK/UNVERIFIED/VERIFIED) simulates
  where a record sits in the real data-confirmation pipeline, deliberately varied across
  all three values in the mock dataset so that pipeline itself can be developed and
  tested now.
- **Historical data uses date ranges + confidence levels**, not season-only links, so
  mid-season transfers and incomplete/unknown dates are first-class, not edge cases
  bolted on.
- **A GiST exclusion constraint** (`player_club_history`, V11) prevents a player having
  two contradictory simultaneous club spells at the database level - except LOAN spells,
  which legitimately overlap the parent-club registration they originate from.
- **The REST layer adds no business logic.** Every controller method is a thin translation
  from HTTP params to an existing service call - `PlayerCareerService` gained four small,
  focused methods (`getPlayerDetail`/`getClubHistory`/`getCompetitionParticipations`/
  `getTrophies`) so each of the three "player history" endpoints runs one targeted query
  instead of loading the full career aggregate and discarding most of it; `CompetitionService`
  gained `getCompetition(id)`. No existing method's signature or behaviour changed.
  `Player` still has no `@OneToMany` back to its history - filtering by club/competition in
  `PlayerSearchService` uses correlated `EXISTS` subqueries instead, unchanged from before.
- **A custom `PageResponse<T>` envelope**, not Spring Data's `Page` serialized directly -
  `Page`'s JSON shape isn't a stable public contract across Spring Data versions.
- **Bean Validation messages are forced to English** (`ValidationConfig`) regardless of the
  host OS/JVM locale - Spring's `spring.mvc.locale-resolver: fixed` alone does not control
  Hibernate Validator's message interpolation locale, which otherwise silently follows the
  server's default locale (caught during manual testing: validation errors came back in
  French on this dev machine).

See inline comments in the Flyway migrations (`src/main/resources/db/migration/`) for the
reasoning behind individual constraints.

## Services

All exposed over HTTP via `PlayerController` / `CompetitionController` / `EligibilityController`
(see "REST API" above), and still directly usable as plain Spring beans by a future game module.

- `PlayerSearchService` - filtered/paginated search, cached prefix autocomplete
- `PlayerCareerService` - player detail, club history, competition participation, trophies
  (individually or as the full `getCareer` aggregate)
- `CompetitionService` - competitions, editions, participants, trophy cabinets
- `PlayerEligibilityService` - club/competition/nationality eligibility checks, game-agnostic
- `PlayerSimilarityService` - fuzzy name search and batch duplicate-candidate detection
  (pg_trgm) - **not exposed over HTTP** (see "Security model")

Football Bingo adds two more, exposed via `BingoController` (see "Football Bingo" above):

- `BingoChallengeService` - deterministic daily puzzle generation/retrieval
- `BingoAnswerService` - session lifecycle and the authoritative answer-validation/scoring
  rule engine, built on top of `PlayerEligibilityService`

## Tests

```
mvn test     # unit tests (fast, no Docker)
mvn verify   # unit + integration tests (Testcontainers PostgreSQL required)
```

Integration tests (`*IT.java`) run via the Failsafe plugin against real PostgreSQL
containers (schema constraints, N+1 query-count checks, mock/verified separation,
incomplete-data handling, eligibility, search/autocomplete, duplicate detection,
HTTP-level routing/validation/status codes/pagination/security posture).

**Last full run: 111/111 tests passed, 0 failures, 0 errors** (2 unit tests via Surefire +
109 integration tests across 14 classes via Failsafe; run three times to confirm the
concurrency tests aren't flaky). Coverage:

| Area | Test class |
|---|---|
| DB constraints (exclusion, partial unique indexes, CHECKs) | `SchemaConstraintsIT` |
| Mock dataset shape, mock/verified separation, incomplete data | `MockDatasetIT` |
| Production synthetic-data guard | `ProdSyntheticDataGuardTest` |
| Search, filtering, pagination, autocomplete, N+1 check | `PlayerSearchServiceIT` |
| Career aggregation, incomplete histories, N+1 check | `PlayerCareerServiceIT` |
| Competitions, editions, participants, trophies | `CompetitionServiceIT` |
| Club/competition/nationality/club-history/competition-history/trophy/position eligibility | `PlayerEligibilityServiceIT` |
| Fuzzy search, duplicate-candidate detection, idempotency | `PlayerSimilarityServiceIT` |
| Player endpoints: search/autocomplete/detail/career/competitions/trophies, validation, 404s, MOCK/UNVERIFIED/VERIFIED filtering | `PlayerControllerIT` |
| Competition endpoints: list/detail/seasons/participants, 404s | `CompetitionControllerIT` |
| Eligibility endpoints: club/competition/nationality, missing/malformed params | `EligibilityControllerIT` |
| Public access (no auth header, no 401/403 ever), error-body leak check, page-size clamp, Swagger reachability | `ApiSecurityAndProductionReadinessIT` |
| Daily challenge generation: uniqueness, exactly-one-criterion grid shape, independent dates, unknown-challenge 404 | `BingoChallengeServiceIT` |
| Answer validation/scoring: correct/incorrect, MOCK/UNVERIFIED rejection, duplicate cell/player, invalid challenge/session/cell/player, expiry, concurrent submissions, completion bonus | `BingoAnswerServiceIT` |
| Bingo HTTP endpoints: today/answers/progress/result/history, validation, 404s, ownership, pagination clamp | `BingoControllerIT` |

### A note on this environment

During development, Testcontainers initially failed against this machine's Docker Desktop
installation with a Windows-named-pipe compatibility error unrelated to this project's
code (`testcontainers` 1.20.1 + Docker Desktop 4.94 on Windows); upgrading to
`testcontainers` 1.21.4 resolved it. If integration tests fail to find a Docker
environment elsewhere, that version pin is the first thing to check.

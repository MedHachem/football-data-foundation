# Football Bingo — Frontend

Angular 18 (standalone components, signals) client for **Football Bingo**, the first playable
game built on the `football-data-foundation` backend. This app contains the game's UI only -
all rules, scoring, and eligibility are decided server-side (see "Architecture decisions"
below); nothing here invents gameplay the backend doesn't already enforce.

## Running locally

```
cd frontend
npm install
npm start            # ng serve, defaults to http://localhost:4200
```

Requires the backend running with the `dev` profile (see the repo root `README.md`) so that
`/api/v1/**` resolves - the dev environment (`src/environments/environment.development.ts`)
points at `http://localhost:8080/api/v1`.

```
npm run build         # production build -> dist/frontend
npm test              # unit tests (Karma/Jasmine) - see "Testing" below
```

## Architecture

```
src/app/
  core/               # Cross-cutting, game-agnostic - reusable by future games
    models/             PageResponse, ApiError, Player*  (mirror backend DTOs 1:1)
    services/            ParticipantService (opaque per-browser UUID), PlayerApiService
    interceptors/        apiErrorInterceptor - the one place HttpErrorResponse is unwrapped
  shared/
    components/ui/      button, badge, card, progress-bar, football-entity-icon
    data/                country-iso-map.ts (ISO3->ISO2 for the flag asset lookup)
    utils/               badge.util.ts (initials/color generation for fallback badges)
  features/
    football-bingo/     Everything Bingo-specific - lazy-loaded at /bingo
      models/             BingoChallenge, BingoCell, BingoResult, ... (mirror backend DTOs)
      services/            BingoApiService - the only place /api/v1/bingo/** is called
      state/               BingoGameStore - single signals-based source of UI state
      components/          bingo-grid, bingo-cell, candidate-player-card, game-score, game-timer
      pages/                bingo-home, bingo-game, bingo-results
```

**Why this split**: `core`/`shared` never import from `features/football-bingo` - when
Contextinho or Possession Play are built, they reuse `PlayerApiService`, `ParticipantService`,
and every `shared/ui` component without depending on Bingo at all.

### State management

`BingoGameStore` (`features/football-bingo/state/bingo-game.store.ts`) is the single source of
UI state, built on Angular signals. It never computes correctness, eligibility, or score
itself - every signal is either a verbatim copy of the backend's last response, or pure UI-only
state. Components read it reactively via `inject()`; there is no `@Input`/`@Output`
prop-drilling of game state between pages and their child components.

### Player-first flow

The game is **player-first**, not cell-first: the backend proposes one candidate player at a
time (`GET .../candidate-player`, known to satisfy at least one still-unanswered cell, but never
revealing which one), and the participant picks a grid cell to place them on
(`BingoGameStore.placeCandidateOnCell`). "Skip" just fetches another candidate
(`skipCandidate()`) - there's no backend concept of skipping, it's simply "show me someone
else" before submitting anything.

A guess can be **incorrect without being final**: the backend only locks a cell once a *correct*
answer lands on it (see the backend README's "invalid vs. incorrect vs. locked" rule) - a wrong
guess is recorded (for scoring/analytics) but the cell stays open for a future candidate who
might actually fit. Accordingly `BingoCellComponent` has no "wrong" visual state at all - a cell
is either still open (`idle`) or resolved (`correct`); it never flashes red, because that would
incorrectly suggest the cell is now unusable by a later candidate. After *every* placement
(right or wrong) the store fetches a fresh candidate automatically, since that candidate's turn
is over either way.

`CandidatePlayerCardComponent` deliberately shows **only the candidate's name** - no nationality,
no position, no flag. Surfacing either would trivially hand away the answer to any
NATIONALITY/POSITION cell on the board, so the card is intentionally minimal; `candidatesRemaining`
and a Skip button are the only other things on it.

State does **not** survive a browser refresh, and isn't meant to: `ParticipantService` persists
only an opaque UUID to `localStorage`, and `BingoGameStore.loadToday()` always re-fetches from
the server on page load, resuming the right session because the backend looks it up by
`(challengeId, participantId)`. Refreshing mid-game re-syncs to the server's state rather than
trusting anything cached client-side.

### API integration

`BingoApiService` is the only place `/api/v1/bingo/**` is called - typed request/response
models throughout, no raw `HttpClient` calls from components. `apiErrorInterceptor`
(`core/interceptors`) is the only place an `HttpErrorResponse` is ever unwrapped: every
service/component downstream sees a plain `ApiError` (`{status, message, fieldErrors,
isConflict}`), whether the failure was a validation error, a 409 conflict, or the network being
unreachable entirely (`status: 0`). The participant UUID is attached by `BingoGameStore`
itself (via `ParticipantService`), not threaded manually through every call site.

**CORS note**: the backend's `WebConfig` originally allowed only `GET` cross-origin, which
silently broke every real-browser submission to `POST .../answers` (MockMvc/curl testing never
caught it, since neither sends an `Origin` header, so CORS enforcement was never actually
exercised). Fixed backend-side (`allowedMethods("GET", "POST")`); nothing to do here, but worth
knowing if a future write endpoint mysteriously fails only in the browser.

### Football entity icon system

`FootballEntityIconComponent` (`shared/components/ui/football-entity-icon`) is the one place
"what does this football entity look like" is decided, for every category Bingo's
`BingoCategoryCode` can produce - plus `FEDERATION`, included for completeness even though no
Bingo cell emits it today. **Only `NATIONALITY` renders a real asset**: an ISO flag SVG, copied
from the `flag-icons` npm package into `public/football/nations/` (see that folder's own
README for why - `flag-icons`' own CSS couldn't be used directly, it collides in Angular's
esbuild asset pipeline). Every other category (`CLUB`, `COMPETITION`, `TROPHY`, `POSITION`)
renders a **generated placeholder badge** - initials + a color deterministically derived from
the entity's own id/code (`shared/utils/badge.util.ts`) - because this codebase has no
rights-cleared source for real club crests, trophies, or player photos, and does not fake them.
Swapping in real assets later only touches this one component; see `public/football/README.md`
for the intended file-naming convention when that happens.

This required one small, additive backend change: `BingoCellDto` didn't originally expose a
stable per-cell identifier for the concrete criterion behind a category (only free-text
`promptText`, e.g. "Name a player from Nigeria") - `entityCode`/`entityName` were added (country
ISO3, club/competition id, or position code) so the icon system has something to key off
instead of parsing prose. Similarly, `BingoResultDto` gained `sessionStatus` (COMPLETED vs.
EXPIRED) so the results screen can tell "every cell answered" apart from "the clock ran out" -
both outcomes otherwise look identical from `correctCount`/`totalCells` alone. Both are
backward-compatible field additions, not endpoint changes.

Each grid cell displays the terse `entityName` (e.g. "Botola Pro") rather than the full
auto-generated `promptText` sentence ("Name a player who has played in the Botola Pro") - the
long form is still returned by the API (unused in the UI) in case a future layout has room for
it, but the compact grid only ever shows the short label.

## Design system

The visual design (palette, typography, card/cell/timer treatment) is adapted from a
client-approved HTML/CSS prototype, translated into this app's component architecture rather
than copied as static markup - the prototype's own game logic (client-side fake players,
accept-lists) was **not** ported; this app's game logic is entirely server-driven (see above).

- **Tokens** (`src/styles/_tokens.scss`): violet `#2e167d` (primary), green `#10bf8a`
  (success), gold `#d8a429` (accent), coral `#d95f45` (warn - errors, timer's final hour), on a
  warm paper (`#fffaf0`) background.
- **Typography**: Space Grotesk (headings, scores, timer) + Inter (body/UI text), self-hosted
  via `@fontsource` (no external font CDN request at runtime).
- **Pattern background** (`src/styles/_pattern.scss`): a generic, hand-authored diagonal
  crosshatch + two soft radial color blooms, kept at low opacity so it never competes with
  text - not a reproduction of any specific textile/kente pattern.
- Shared primitives in `shared/components/ui/`: `app-button` (primary/secondary/ghost), `app-badge`
  (pill, used for the "Daily Challenge"/status eyebrows), `app-card`, `app-progress-bar`.

### Screenshots

| Home (mobile) | Game board (mobile) |
|---|---|
| ![Home](docs/screenshots/home-mobile.png) | ![Game](docs/screenshots/game-mobile.png) |

| Game board (desktop) |
|---|
| ![Game desktop](docs/screenshots/game-desktop.png) |

## Timer and skip - what's actually implemented and why

Before building these, the brief required auditing what the backend actually enforces, rather
than inventing gameplay rules client-side.

**Timer**: `app.bingo.challenge-duration-hours` (backend config, default 24) controls only the
*daily challenge's* expiry - there is no separate per-answer/per-question timer anywhere in the
backend (`BingoChallengeService`/`BingoAnswerService`). `GameTimerComponent` is therefore a pure
countdown **display** to `BingoChallenge.expiresAt`: a circular ring showing the real proportion
of the day's window remaining, colored green normally and coral in the last hour. It is
explicitly documented (see the component's class doc) as **not** the source of truth - when the
local clock reaches zero it emits `expired` exactly once, and the parent re-fetches progress
from the server (`BingoAnswerService.expireIfPastDeadline` re-checks the real deadline on every
request). A session is resumable after a refresh because `/today` is always re-queried from the
server, which is what actually decides whether a session is still `IN_PROGRESS`.

**Skip**: the backend has no skip endpoint, no skip limit, and no concept of a "skipped" cell -
in the player-first flow, "Skip" just means "give me a different candidate"
(`BingoGameStore.skipCandidate()`, which re-calls `GET .../candidate-player`). It has no
persisted effect and no effect on scoring - the server doesn't remember "the current one" at
all, so skipping and simply placing the next auto-fetched candidate are indistinguishable to it.

## Testing

Unit tests are written for every interactive piece: `BingoGameStore` (candidate fetch/skip,
placing a candidate on a cell, 409-conflict handling, session resumption, history),
`BingoCellComponent`/`BingoGridComponent` (rendering, click-to-place, disabled states),
`CandidatePlayerCardComponent` (renders only the name + remaining count - explicitly asserts
nationality/position never appear, and that no cell id leaks), `GameTimerComponent` (countdown
display, the single `expired` emission), `BingoResultsComponent`
(no-session/loading/error/COMPLETED/EXPIRED states).

**Known environment limitation**: this sandbox's installed Chrome (157/158) cannot complete
`karma-chrome-launcher`'s DevTools handshake even with `--no-sandbox` and a dedicated
`ChromeHeadlessCI` launcher (`karma.conf.js`) - confirmed this isn't a stale-cache or
config issue (raw `chrome.exe --headless=new --screenshot` works fine independently of Karma),
and confirmed `karma-chrome-launcher@3.2.0` is in fact the latest published version, so there's
no newer release to pull in. All spec files type-check cleanly (`npx tsc -p tsconfig.spec.json
--noEmit`, zero errors) and were verified logically by hand; actual Jasmine execution needs a
different environment (a normal developer machine, or a CI image with a matched
Chrome/karma-chrome-launcher pairing) to run via `npm test`.

**What *was* verified**, end-to-end, against the real backend + PostgreSQL (not mocked):
headless-Chrome screenshots of every screen at desktop and mobile widths with live data from
`/api/v1/bingo/**`; the full answer-submission flow via direct API calls mirroring exactly what
`BingoApiService` sends (correct answer, duplicate-player rejection, verification-policy
rejection); and that refreshing (re-querying `/today` with the same participant id) resumes the
exact same session with its accumulated progress intact.

The player-first flow and the retry-per-cell rule were additionally verified with real
simulated browser clicks (a same-origin iframe loading `/bingo/play`, with
`dispatchEvent(new MouseEvent('click', ...))` against the live DOM, read back via
`--headless=new --dump-dom` - this sandbox's karma-chrome-launcher limitation, below, doesn't
affect raw Chrome automation). Six consecutive wrong guesses against the same cell all
confirmed: the cell stayed `cell--idle` (never locked, never shown as "wrong"), remained
clickable, and a fresh candidate was fetched every time with no errors - this is also what
caught the real CORS bug noted above (a wrong-answer POST reaching a GET-only CORS config fails
exactly like this in a real browser, but is invisible to MockMvc/curl).

## Known limitations

- No leaderboard screen - the backend has no endpoint for one yet (`idx_bingo_result_challenge_score`
  is there for when it does; see the backend README). Not faked with placeholder data.
- No player avatars/photos - initials-only, consistent with the "no unlicensed assets" rule
  that also applies to club crests and trophies.
- Flags are scoped to the ~54 CAF (African Football Confederation) member countries the backend
  is currently seeded with (`shared/data/country-iso-map.ts`) - a country outside that list
  falls back to a generated badge rather than crashing.
- Karma unit test *execution* is blocked in this specific development sandbox (see "Testing"
  above) - this is an environment limitation, not a gap in what was written.

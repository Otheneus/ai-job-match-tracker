# AI Job-Match Tracker

[![ci](https://github.com/Otheneus/ai-job-match-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/Otheneus/ai-job-match-tracker/actions/workflows/ci.yml)

Paste a job posting and your CV. An LLM (Claude, via the Anthropic API) pulls out the job's
requirements, checks each one against the CV, scores the fit from 0 to 100, lists the missing
skills and suggests concrete CV edits. Every analysis is stored. Then track the application
itself: company, role, link, notes, the linked analysis, and its status
(APPLIED → TEST → INTERVIEW → OFFER / REJECTED) with a full status history.

**Stack:** Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL 17, Flyway, Bean Validation,
springdoc OpenAPI, Anthropic Java SDK, React 19 + Vite, JUnit 5, Testcontainers, MockWebServer,
Docker, GitHub Actions.

> CV line: **AI Job-Match Tracker — Java, Spring Boot, React, PostgreSQL, LLM API:** Full-stack app
> that extracts job requirements with an LLM, scores CV fit and suggests improvements, and tracks
> applications end-to-end; REST API with tests, built AI-first.

## How it works

```
React (Vite)  ──fetch──▶  Spring Boot REST API  ──JPA──▶  PostgreSQL (Flyway)
                               │
                               ▼
                         LlmProvider (interface)
                          ├─ AnthropicLlmProvider  → Claude Messages API, structured JSON output
                          └─ FakeLlmProvider       → deterministic keyword matcher (tests / no key)
                               │
                               ▼
                    MatchResultParser (validate)  →  ScoreCalculator  →  analysis table
```

1. `POST /api/analyses` sends the posting and CV to the active `LlmProvider`.
2. `AnthropicLlmProvider` calls Claude (`claude-opus-5-5` by default) with a **JSON schema**
   (`output_config.format`), so the answer has a fixed shape: requirements (MUST / NICE, matched,
   evidence), score, missing skills, suggestions, summary.
3. `MatchResultParser` does not trust the answer: it rejects bad JSON, scores outside 0–100,
   unknown importance values, blank names and empty requirement lists; it drops duplicates and
   adds every unmatched MUST requirement to the missing skills. Refusals, cut-off answers
   (`max_tokens`) and API errors become a `502` ProblemDetail with `reason: LLM_ERROR`.
4. `ScoreCalculator` computes the final score: **70 % weighted requirement coverage** (MUST = 2,
   NICE = 1, computed in code, so it is explainable and stable) **+ 30 % the model's own score**.
5. The validated result is stored as JSON next to the score columns.

### Runs without an API key

If `ANTHROPIC_API_KEY` is not set, the app uses `FakeLlmProvider`: it finds ~30 common tech
skills in the posting, marks a skill NICE when its line says "nice to have" / "bonus" / "plus",
and checks the CV for it. It goes through the same parser and scorer. The UI shows an
"offline demo mode" badge. Tests always use the fake or a stubbed HTTP server, so CI needs no key.

## Run it

### Docker (everything)

```bash
docker compose up --build
# open http://localhost:8080  (UI)  and  http://localhost:8080/swagger-ui.html  (API docs)
```

To use Claude instead of the offline matcher:

```bash
export ANTHROPIC_API_KEY=sk-ant-...      # your key from console.anthropic.com
docker compose up --build
```

### Local dev

```bash
docker compose up -d db                  # PostgreSQL on :5432
mvn spring-boot:run                      # API on :8080 (JDK 21 + Maven)
cd frontend && npm install && npm run dev  # UI on :5173, proxies /api to :8080
```

### Configuration

| Env var | Default | What |
|---|---|---|
| `ANTHROPIC_API_KEY` | *(empty)* | Claude API key. Empty = offline fake provider |
| `LLM_PROVIDER` | `auto` | `auto`, `anthropic` or `fake` |
| `LLM_MODEL` | `claude-opus-5-5` | Claude model id |
| `ANTHROPIC_BASE_URL` | `https://api.anthropic.com` | API base URL |
| `LLM_MAX_TOKENS` | `16000` | Output cap per analysis |
| `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USER` / `DB_PASSWORD` | `localhost` / `5432` / `jobmatch` / `jobmatch` / `jobmatch` | PostgreSQL |

## API

All errors are RFC 9457 `ProblemDetail` JSON; app-specific errors carry a `reason` field.
Interactive docs: `/swagger-ui.html`, spec: `/v3/api-docs`.

| Method | Path | What |
|---|---|---|
| `POST` | `/api/analyses` | Analyse `{jobText, cvText}` → score, requirements, missing skills, suggestions (201) |
| `GET` | `/api/analyses` | List stored analyses, newest first |
| `GET` | `/api/analyses/{id}` | One analysis with full result and the input texts |
| `DELETE` | `/api/analyses/{id}` | Delete (linked applications are kept, just unlinked) |
| `GET` | `/api/llm` | Active provider and model |
| `POST` | `/api/applications` | Create `{company, role, link?, notes?, analysisId?, status?}` (default `APPLIED`) |
| `GET` | `/api/applications?status=INTERVIEW` | List, optional status filter |
| `GET` | `/api/applications/stats` | Count per status |
| `GET` | `/api/applications/{id}` | One application with its status history |
| `PUT` | `/api/applications/{id}` | Update company, role, link, notes, linked analysis |
| `PATCH` | `/api/applications/{id}/status` | Move to `{status, note?}`; adds a history row (409 if unchanged) |
| `DELETE` | `/api/applications/{id}` | Delete (history goes with it) |

Example:

```bash
curl -s localhost:8080/api/analyses -H 'Content-Type: application/json' -d '{
  "jobText": "Backend Engineer. Must: Java, Spring Boot, PostgreSQL. Nice to have: Kafka.",
  "cvText":  "4 years of Java and Spring Boot, REST APIs on PostgreSQL."
}'
```

## Tests

`mvn verify` runs 32 tests (Docker needed for Testcontainers):

- **API tests** (`AnalysisApiTest`, `ApplicationApiTest`): the whole app on a random port against a
  real PostgreSQL in Testcontainers, over real HTTP: analysis flow, CRUD, status history order,
  filter by status, validation and ProblemDetail errors, analysis unlinking, OpenAPI docs.
- **LLM over HTTP** (`AnthropicLlmProviderTest`): the real Anthropic SDK client against an OkHttp
  `MockWebServer` that plays the Messages API. Checks the request (model, JSON schema, effort,
  prompt) and the handling of valid answers, invalid JSON, refusals, `max_tokens` cut-offs and 401s.
- **Unit tests**: `MatchResultParserTest`, `ScoreCalculatorTest`, `FakeLlmProviderTest`.

## Project layout

```
src/main/java/com/jobmatch/
  llm/          LlmProvider, AnthropicLlmProvider, FakeLlmProvider, MatchPrompt,
                MatchResultParser, ScoreCalculator, LlmConfig (picks provider)
  analysis/     Analysis entity, service, REST controller
  application/  JobApplication + StatusChange entities, service, REST controller
  common/       ApiException, ApiExceptionHandler (ProblemDetail)
src/main/resources/db/migration/   Flyway SQL
frontend/       React + Vite UI (built into the jar's /static by the Dockerfile)
```

## Built AI-first

This project was built **AI-first**: I planned it and steered it, and the code, tests, Docker
setup, CI and this README were written with AI coding tools, mainly
[Claude Code](https://claude.com/claude-code). My part was the product idea, the requirements,
the architecture choices (provider interface with a deterministic fake, code-computed coverage
score, strict validation of model output), reviewing the code, and running and checking the
tests and the app. It is meant to show how I work with AI tools: give clear specs, keep the
design testable, and verify everything instead of trusting the output.

## Limits

- Single user, no login: it is a personal tracker meant to run locally or behind your own auth.
- The fake provider only knows a fixed skill list; it is a demo / test double, not a matcher.
- CV input is plain text (no PDF upload yet).

# Maiia Pro — project context

Practitioner appointment booking: a Spring Boot API (`src/`) and a Next.js client (`client/`).
Architecture, API, business rules (`BR-xx`) and known limitations: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Stack and commands

| What | Command / value |
|---|---|
| Backend | Spring Boot 4.2, Java 21, Gradle 9 (wrapper) |
| Tests | `./gradlew test` |
| Run backend | `./gradlew bootRun` → API on :8080, Swagger `/swagger-ui/index.html`, H2 `/h2-console` |
| Frontend | `client/`: `yarn install` then `yarn dev` → :3000. **Requires Node.js 16** (Next.js 10); otherwise `npx -y -p node@16 -c 'yarn dev'` |

## Non-negotiable rules

- **Never modify `src/test/java/com/maiia/pro/service/ProAvailabilityServiceTest.java`**: it is the reference specification
  (`git diff 99f549f -- <that file>` must stay empty). Add new cases in another test class.
- **Do not touch `HELP.md`.**
- Both rules are enforced by a hook (`.claude/hooks/protect-files.py`).

## How we work

- Answer the user in French; code, commits and versioned docs are in English.
- TDD: see the test fail, write the minimal code, run the full suite.
- State only what was run and observed; otherwise write "expected".
- Any change to behavior, API, rules or limitations updates `docs/ARCHITECTURE.md`.

## Conventions

- Availability computation lives in `AvailabilityCalculator` (pure, no Spring); `ProAvailabilityService` reads, computes, then replaces the stored availabilities.
- Services return entities (the reference test reads `Availability` from the service); controllers convert them with `XxxResponse.from(entity)`.
- Booking errors are `ProblemDetail`s mapped in `ApiExceptionHandler`.

## Known pitfalls

- Loaded `TimeSlot`s are managed JPA entities: never modify them inside a transaction (changes would be flushed).
- In the browser, a "CORS" error can hide a 404 or 405 from the backend: check the real status with `curl`.
- `403` errors to `cdn.ampproject.org` during `yarn install` are harmless.

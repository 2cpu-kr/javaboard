# javaboard Project Guidelines

@AGENTS.md

## Project Tech Stack
- Java 25, Spring Boot 4.0
- PostgreSQL (`app_db`), Flyway
- Spring Security (Form Login, Audit Log)
- Gradle

## Commands
- Build & Test: `./gradlew test`
- Run Server: `./gradlew bootRun` (requires PostgreSQL and `.env`; tests do not)
- Tests run on in-memory H2 with Hibernate-generated schema, so they do not exercise Flyway migrations or PostgreSQL-specific behavior.

## Core Architecture & Rules
- QA Gate: All existing unit/integration tests must keep passing on every change. Add tests for new behavior.
- Security: Form login redirects to `/admin/settings` on success, `/login?error=true` on failure with UI error handling.
- Audit Logging (`admin_access_logs`):
  - Successful admin actions (e.g. site setting update) are recorded in the same transaction as the business change (`Propagation.MANDATORY`), so they roll back together.
  - Authentication/authorization failures are recorded in a separate `REQUIRES_NEW` transaction so they persist regardless of the outer outcome.
  - Never log sensitive data (passwords, credentials, tokens, request bodies, query strings, setting values, PII).
- Database: Schema is managed by Flyway migrations in `src/main/resources/db/migration`. Add schema changes as a new versioned migration, never by editing an applied one.

## Prompt Log (`docs/prompts/`)
Work prompts are written in Gemini and pasted here. For every work prompt, save a record so others can follow the history:
- File: `docs/prompts/YYYY-MM-DD-<task-in-kebab-case>.txt` (date the work was done, short English task name).
- Content: the prompt verbatim, then a line `--- 답변, <model name>`, then the result summary in Korean: what changed, changed files, test result (e.g. `./gradlew test` N tests PASS), and anything left undone or unverified.
- Write it when the work is finished, and commit it together with the code change.
- Do not edit existing files under `docs/prompts/`; they are a record of past work.

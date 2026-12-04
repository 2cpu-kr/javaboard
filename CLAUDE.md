# javaboard Project Guidelines

@AGENTS.md

## Project Tech Stack
- Java 25, Spring Boot 4.0
- PostgreSQL (`app_db`), Flyway
- Spring Security (Form Login, Audit Log), Spring Session JDBC (sessions in `SPRING_SESSION`, cookie `SESSION`)
- Gradle

## Commands
- Build & Test: `./gradlew test`
- Run Server: `./gradlew bootRun` (requires PostgreSQL and `.env`; tests do not)
- Tests run on in-memory H2. Most use a Hibernate-generated schema (one random database per Spring context, set in `src/test/resources/config/application.yml`); HTTP tests extend `support/WebIntegrationTest` for the shared request, login and CSRF helpers, and classes with the same configuration share one context, so use distinct usernames per class; `FlywayMigrationTest` applies the real Flyway migrations to H2 in PostgreSQL mode and validates the entities against them. H2's compatibility mode is not PostgreSQL.
- Real PostgreSQL migration check (opt-in, skipped otherwise): set `JAVABOARD_PG_TEST_URL`, `JAVABOARD_PG_TEST_USERNAME`, `JAVABOARD_PG_TEST_PASSWORD` and run `./gradlew test --tests com.javaboard.db.PostgresFlywayMigrationTest`. It migrates a throwaway `javaboard_migration_test_*` schema and drops it. Run it after changing a migration.
- Browser tests of the admin page scripts (opt-in, skipped otherwise): once per machine `./gradlew playwrightInstall` (headless Chromium into `~/.cache/ms-playwright`), then `JAVABOARD_BROWSER_TESTS=true ./gradlew test --tests '*BrowserTest'`. They run on the H2 test server and also fail on browser console errors (script errors, CSP violations). Run them after changing admin templates or scripts.

## Core Architecture & Rules
- QA Gate: All existing unit/integration tests must keep passing on every change. Add tests for new behavior.
- Security: Form login (`/login`, shared by members and administrators) redirects administrators to `/admin/dashboard` and members to the home page `/` on success (`LandingPageSuccessHandler`; members never land in the admin area), `/login?error=true` on failure with UI error handling (`/login?error=locked` while sign-in attempts are refused).
  - Sign-in attempt limits apply to form login and HTTP Basic alike (`LoginAttemptLimiter`: per account in `users.failed_login_count`/`locked_until`, per IP in memory). Security failure audits are capped per IP per minute.
  - Site pages: the home page `GET /` and `GET/POST /register` are open to everyone; `/my/**` is for signed-in members only, not administrators (`MemberAuthorizationManager`). Site page controllers are marked `@SitePage` (`SiteLayoutAdvice` adds the signed-in card `siteMember`, service time zone and copyright year); pages use `layouts/default.html` (header, content, right sidebar, footer) or `layouts/narrow.html` (forms, no sidebar), built from `templates/fragments/` (`head`, `header`, `sidebar`, `footer`, `form`). Server-rendered forms bind to form DTOs with Bean Validation and show `BusinessException` field errors through `FormErrors`.
  - Static files are served under content-hashed URLs (`admin-<md5>.css`) with a one-year private cache; pages and API responses stay `no-store`. Always reference assets through Thymeleaf `th:src`/`th:href` (or `ResourceUrlProvider`, as the login page does) so the hash is added. `GET /admin/*-ui/**` needs only a signed-in user, not the per-request administrator check; `GET /site-ui/**` (public and member page assets) is open to everyone.
  - Pages send a strict Content-Security-Policy (`script-src 'self'; style-src 'self'`, Swagger excluded): no inline `<script>`/`<style>`, no `style=""` or `on*=""` attributes, no external CDNs (`TemplateContentSecurityPolicyTest` scans templates and admin scripts for these). Admin styles are Tailwind classes compiled into `static/admin/common-ui/admin.css` (sources: admin templates, admin scripts and `*Badges.java`); public and member pages use `static/site-ui/site.css` (sources: non-admin templates and `static/site-ui` scripts, `tailwind.site.config.js`). After adding or changing classes run `scripts/build-admin-css.sh` (builds both) and commit the CSS (see the script for getting the Tailwind CLI).
  - Production runs with `SPRING_PROFILES_ACTIVE=prod` (`application-prod.yml`): Secure session cookie, forwarded headers from internal proxies, Swagger/API docs off.
- Time zone: Times shown to people use the service time zone (site setting `site.time_zone`, default `Asia/Seoul`, validated on save), not the server's. Format them with the `DisplayTime` bean, never `ZoneId.systemDefault()`. Stored timestamps are written as wall-clock times of the storage time zone (`JAVABOARD_STORAGE_TIME_ZONE`, property `javaboard.storage.time-zone`, default `Asia/Seoul`, invalid IDs fail startup), not the JVM zone: `StorageTimeZone` sets Hibernate's `hibernate.jdbc.time_zone` with `Instant` bound as plain `TIMESTAMP`. Changing it on a database with rows needs those rows converted. In all work, never record a time in the server's zone (the server may sit in the US for a service in Korea): set points in time with `Instant.now()`, dates with an explicit zone (`LocalDate.now(storageTimeZone.zone())`), and never use no-argument `LocalDate.now()`/`LocalDateTime.now()`, `ZoneId.systemDefault()`, `new Date()`, `Calendar.getInstance()` or SQL `CURRENT_TIMESTAMP`/`CURRENT_DATE` (`ServerTimeZoneUsageTest` scans `src/main/java` for them).
- Page language: Templates that render a whole page put the `site.language` setting into `<html lang="ko" th:lang="${@siteLanguage.tag()}">` (`TemplateLanguageTest` checks it); admin pages get it from `admin/layout.html`.
- Network: The server runs IPv4-only (`JavaboardApplication.main` sets `java.net.preferIPv4Stack=true` before startup) so audit logs record client IPs as IPv4. Keep this unless the user decides otherwise.
- Audit Logging (`admin_access_logs`):
  - Action names, endpoints and target types are `AuditAction` constants; add one (and its badge color in `AuditActionBadges`) for each new audited action. Role names and `@PreAuthorize` expressions are in `AdminRoles`, member status values in `MemberStatus`.
  - Successful admin actions (e.g. site setting update) are recorded in the same transaction as the business change (`Propagation.MANDATORY`), so they roll back together.
  - Authentication/authorization failures are recorded in a separate `REQUIRES_NEW` transaction so they persist regardless of the outer outcome.
  - Member self-service actions (`MEMBER_REGISTER`, `MEMBER_UPDATE`, `MEMBER_WITHDRAW`) are recorded with `AuditRecorder.recordMemberAction` in the same transaction (`MANDATORY`), with the member as actor and no administrator.
  - Successful form logins are recorded as `LOGIN_SUCCESS` (account, IP, User-Agent) in their own `REQUIRES_NEW` transaction; a failed write never blocks the login. HTTP Basic requests are not recorded.
  - Never log sensitive data (passwords, credentials, tokens, request bodies, query strings, setting values, PII).
- Database: Schema is managed by Flyway migrations in `src/main/resources/db/migration`. Add schema changes as a new versioned migration, never by editing an applied one.

## Prompt Log (`docs/prompts/`)
Work prompts are written in Gemini and pasted here. For every work prompt, save a record so others can follow the history:
- File: `docs/prompts/YYYY-MM-DD-<task-in-kebab-case>.txt` (date the work was done, short English task name).
- Content: the prompt verbatim, then a line `--- 답변, <model name>`, then the result summary in Korean: what changed, changed files, test result (e.g. `./gradlew test` N tests PASS), and anything left undone or unverified.
- Write it when the work is finished, and commit it together with the code change.
- Also update the progress snapshot in `docs/prompts/README.md` (sections "1. 완료된 핵심 작업", "2. 현재 상태", "3. 다음 진행 작업"): add a checked item for the finished work, refresh the current state (including the test count), and list follow-up/unverified items as next work. Commit it with the same change.
- Do not edit existing prompt log `.txt` files under `docs/prompts/`; they are a record of past work. `docs/prompts/README.md` is the only file there that is updated.

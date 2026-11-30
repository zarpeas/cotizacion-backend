# Backend security hardening

Objective: close the audited high-severity findings (no authorization, client-supplied identity, client-trusted pricing) plus the configuration findings. Branches: backend `security/hardening-auth-pricing`, frontend `security/hardening-client-integration`. Delivery: work-unit commits on each feature branch; no push or PR. Test runners: backend `.\mvnw test`, frontend `npx ng test --watch=false`.

## Specs

S1. "de acuerdo aplica todo los cambios de rerreccion" — user acceptance of all corrections proposed in the preceding audit report: (1) add real Spring Security with server-derived roles; (2) derive `idUsuario` from the authenticated principal and validate quote ownership instead of accepting it as a request param; (3) recompute cost and price on `/confirmar`, ignoring client-supplied values, and add `@Valid`; (4) rotate/remove the hardcoded DB password, restrict CORS, stop leaking exception internals, disable `show-sql`, and stop trusting `useSSL=false`.

S2. "si" — user authorization to review and correct the backend repo `D:\PI1\cotizacion-backend`.

S3. Session-based authentication is the chosen mechanism: the backend creates an `HttpSession` on successful login; the frontend sends credentials and the CSRF token on every `/api` request. Client-side role/identity data remains display-only and is never used for authorization.

S4. Authorization matrix: `/api/auth/login` public; `/api/usuarios/**`, `/api/reportes/**`, `/api/dashboard/**` and quote accept/reject require `ADMIN`; other `/api/**` endpoints require authentication; non-admin users may only read or mutate their own quotes; client creation/edit/deletion requires `ADMIN`.

S5. Verification: backend `.\mvnw test`; frontend `npx ng test --watch=false`; differential behavior of `/predecir` (public-ish prediction) and quote listing must remain unchanged for an authenticated admin apart from the identity/price fixes.

## Tasks

T1 — S1,S3,S4 — backend authentication/authorization layer (pom, SecurityConfig, principal, UserDetailsService, AuthController, CORS) — route: inline — risk: item 2 (security) — commit: 4c819942e1a18a018ee8052537b1e3185d8d7329 — checks: `.\mvnw test` BUILD SUCCESS (6 tests) — native review: unavailable (reviewer transport provider_failed twice; lineage review-ff9039f4b831d9f6).
T2 — S1,S4 — backend identity/ownership and server-side pricing (controllers, facade, services, repository query, DTO validation, tests) — route: inline — risk: item 2 (security) — checks: `.\mvnw test` BUILD SUCCESS (12 tests) — commit: 252ab74cf4466b9dfbf29f2c22175f34f16e94d4.
T3 — S1 — backend configuration hygiene (properties, exception handling, ML error messages, env-only DB credentials, hermetic test config) — route: inline — risk: item 5 (environment) — checks: `.\mvnw test` BUILD SUCCESS (14 tests) — commit: 5a853e742605b33972fdbb3a637504101a3278b7.
T4 — S3 — frontend session integration (credential/CSRF interceptor, login/logout through AuthService, stop sending identity params and client prices) — route: inline — risk: item 3 (shared HTTP behavior) — commit: pending.

## Log

L1: "quiero que hagas auditoria ciberseguridad del sistema"
L2: "si"
L3: "de acuerdo aplica todo los cambios de rerreccion"
Baseline 2026-11-29: `.\mvnw test` -> BUILD SUCCESS (3 tests; 1 context test logs a pre-existing MySQL FK type warning and Mockito self-attach warning). Frontend baseline: stock `app.spec.ts` title test is known stale per AGENTS.md.
Design decision: HTTP session + cookie CSRF rather than JWT, so the role and user id never have to be trusted from browser storage.
T1 evidence 2026-11-29: commit `4c819942e1a18a018ee8052537b1e3185d8d7329`; `.\mvnw test` -> BUILD SUCCESS, 6 tests. Native assess -> high_risk; consent granted; START created lineage `review-ff9039f4b831d9f6` with lenses risk,reliability. Both OpenCode reviewer relays returned `opencode_review_transport_relay_refused (reason: provider_failed)` after one bounded retry; no review receipt exists. Native review is recorded as unavailable, not approved.
Advisory reviewer output (not a native receipt) named three T1 concerns: manual login skipped session-id rotation, login was exempt from CSRF, and CORS exposes XSRF-TOKEN to configured origins. T2 rotates the session id on successful login, requires CSRF on login, and adds `GET /api/auth/csrf` so the SPA can obtain the token. A reported `@WebMvcTest` CORS context failure was not reproduced: `SecurityConfigTest` loads and passes with the current beans.
T2 evidence 2026-11-29: RED observed in `CotizacionComandoServiceGuardarTest` when client-supplied cost/price were still persisted (`expected: <0> but was: <1>`); GREEN after recomputing totals server-side with `.\mvnw test` -> BUILD SUCCESS, 12 tests. `/confirmar` now takes `idUsuario` from `AppUserPrincipal`, applies `@Valid`, and ignores browser price fields via `@JsonIgnore`. Non-admin listing and quote reads/mutations are filtered or denied by `CotizacionService` using `Cotizacion.usuario`; admins keep full access. `ResponseStatusException` keeps ownership denials as 403. Client ownership over `Cliente` cannot be enforced because `Cliente` has no owner/user relation.
T2 necessarily touched the pre-existing WIP in `MuebleInputDTO.java`, `CotizacionComandoService.java` and `CotizacionConsultaService.java` because the pricing flow under correction lives in those files; `CotizacionListadoDTO.java` WIP remains uncommitted.
T3 evidence 2026-11-30: `useSSL=false` removed from the datasource URL; `show-sql` and `format_sql` disabled. The plaintext `DB_PASSWORD` was removed from the gitignored `application-local.properties`; credentials now come only from the environment. `GlobalExceptionHandler` logs the throwable server-side and returns a generic `Error inesperado` body; a dedicated `ResponseStatusException` handler preserves 403/401 statuses. `MLClientService` logs the upstream failure and no longer appends `e.getMessage()` to the client-facing error. RED observed in `GlobalExceptionHandlerTest` while the generic message was still raw (`1 failure`), GREEN after the fix.
Removing the local password exposed that `CotizacionBackendApplicationTests` depended on a live MySQL connection. Added `src/test/resources/application.properties` with an explicit MySQL dialect, `hibernate.boot.allow_jdbc_metadata_access=false` and `ddl-auto=none`, so the test context loads without contacting a database. No new dependency was added. Full suite: `.\mvnw test` -> BUILD SUCCESS, 14 tests. The ERROR line in the test log is the deliberate `RuntimeException` from the leak test.

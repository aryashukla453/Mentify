# Phase 3 verification checklist (Authentication & Security)

Status of everything below: **NOT YET RUN**. The authoring sandbox had no Maven and no access to Maven Central.
Run these on your machine (Windows, IntelliJ, JDK 21/22, MySQL on port 3307) and paste results back.

## 0. One-time setup
1. In `C:\Projects\Mentify-Java\.env` set (copy new keys from `.env.example`):
   - `DB_URL=jdbc:mysql://localhost:3307/mentify?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&characterEncoding=UTF-8`
   - `DB_PASSWORD=<your mysql password>`
   - **`JWT_SECRET=<32+ random characters>`** (new, required - startup fails without it)
   - optional admin: `MENTIFY_ADMIN_EMAIL=admin@mentify.local` and `MENTIFY_ADMIN_PASSWORD=<8+ chars, letter+digit>`
2. `mvn -v` must show Java 21 or 22.

## 1. Build and tests
```
mvn clean verify
```
Expected: BUILD SUCCESS. New test classes: `JwtServiceTest` (7), `AuthServiceTest` (8), `AdminSeederTest` (4), `AuthSecurityIntegrationTest` (~24),
plus the Phase 2 tests (`ExceptionHandlingTest` was edited to run `@WithMockUser` + CSRF). Paste the "Tests run:" summary and any failure.

## 2. Manual browser checks (`mvn spring-boot:run`, then http://localhost:8080)
| # | Step | Expected |
|---|---|---|
| 1 | Open `/` | Landing with Get started / Login; navbar Login + Register |
| 2 | Register as Mentee (weak password `abcdefgh`) | Inline error: letter and digit required |
| 3 | Register as Mentee (valid) | Redirect to /login with "Account created" |
| 4 | Register same email again | Error "An account with this email already exists" |
| 5 | Log in | Redirect to /mentee/dashboard, navbar shows name + Dashboard + Log out |
| 6 | Browser dev tools > Application > Cookies | `mentify_token`: HttpOnly yes, SameSite Lax, Path / |
| 7 | Open `/mentor/dashboard` as mentee | 403 error page |
| 8 | Click Log out | Back at /login, cookie removed, `/mentee/dashboard` redirects to /login |
| 9 | Register as Mentor, log in | /mentor/dashboard; `/mentee/dashboard` gives 403 |
| 10 | Log in with the admin from .env | /admin/dashboard |
| 11 | MySQL: `SELECT email, password_hash FROM users;` | hashes start with `$2a$`/`$2b$`, no plain passwords |
| 12 | Swagger `/swagger-ui.html` | "Authentication" group with register/login/logout/me |
| 13 | Start the app with `JWT_SECRET` removed or short | Startup fails with a clear message |

## 3. Things most likely to need a fix on first build
1. Dependency resolution of `jjwt 0.12.6` (if not found, use 0.12.5 / 0.12.3).
2. JSP rendering of `${_csrf.parameterName}` in forms (if the login POST returns 403 with a valid form, report it).
3. `CookieCsrfTokenRepository` + `CsrfCookieFilter` behaviour.
4. Spring Security deprecation warnings (harmless) vs. real compile errors on `ignoringRequestMatchers`.

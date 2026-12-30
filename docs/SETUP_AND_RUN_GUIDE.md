# Setup and verification

Use JDK 21, Node.js 24 with npm, and PostgreSQL. The Gradle wrapper lives in `backend`. Run commands from the indicated directory. The application and the automated tests use separate databases.

## Backend

1. Create a PostgreSQL database and a user with permission to create and update tables. Hibernate runs with `ddl-auto=update`. Back up existing data before applying schema changes.
2. In `backend`, copy `.env.example` to `.env` if you have no local settings. Set `SPRING_DATASOURCE_URL` (for example `jdbc:postgresql://localhost:5432/nslb`), `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`. Provide a private Base64-encoded `JWT_SECRET` containing at least 32 random bytes. Keep this file out of version control.
3. Choose the [AI routing mode](#ai-routing). The app works without provider keys.
4. Run `.\gradlew.bat bootRun` on Windows or `./gradlew bootRun` on macOS or Linux. In IntelliJ, run the Spring Boot main class with the repository root or backend directory as the working directory. The default port is 8080.

## AI routing

Set `AI_PROVIDER=auto` and provide both `GEMINI_API_KEY` and `GROQ_API_KEY` in the backend environment. Restart the backend after changing settings. On Render, set the secrets on the backend service. Existing installations with an explicit `gemini` or `groq` setting must change it to `auto` to enable both providers.

| Request | First choice | Backup |
| --- | --- | --- |
| Career guidance and diagnosis of a wrong answer | Gemini | Groq |
| Study guides, remedial task drafts and generated quiz questions | Groq | Gemini |

The server skips providers without keys. It calls the backup once if the first call times out, returns an error or fails the feature's content checks. If neither succeeds, the existing local fallback handles that feature. A reassessment uses faculty questions first and only requests generated questions for the remaining places. The app labels each question by its source. Cached career guidance keeps its original model label. Use **Re-analyze with AI** to request fresh guidance.

- In automatic mode the same prompt can reach both providers. Enable only providers approved for your institution's coursework and assessment data. Set `AI_PROVIDER=gemini` or `AI_PROVIDER=groq` to limit requests to one provider. Leave both keys empty for local operation.
- Defaults are `GEMINI_MODEL=gemini-flash-lite-latest` and `GROQ_MODEL=openai/gpt-oss-120b`. The per-provider timeout `AI_REQUEST_TIMEOUT_SECONDS` defaults to 12 seconds. Allow for two attempts when setting client and proxy timeouts.
- The server still calculates grades, subject gaps, attendance, class statistics and risk indicators from records and institutional settings. Provider output cannot override those calculations.

## Demo and existing data

Normal startup leaves demo seeding disabled. For a **dedicated empty demo database only**, set both `SPRING_PROFILES_ACTIVE=demo` and `APP_SEED_ENABLED=true`. Leave `APP_SEED_FORCE_RESET=false`. Enabling forced reset in demo mode can truncate data on every startup. The demo administrator is `admin` with password `password123`. Keep demo accounts off public deployments.

For legacy partial rosters, check that elective subjects have a category containing `ELECTIVE` before repair. The repair adds every active student to published active required subjects matching their branch and current semester. It preserves prior enrollments and marks. Back up the database, set `APP_ENROLLMENT_BACKFILL=true` for one startup, then unset it. Verify a class by division before taking attendance. Explicit elective enrollment is still required.

Demo startup does not populate assessment schemes. [Configure assessment components](ASSESSMENT_RULES_AND_GRADE_CALCULATION.md) before entering marks or generating demo results.

## Frontend

From `frontend`, run `npm ci` and `npm run dev`. Open [the local app](http://localhost:5173). Vite proxies `/api/v1` to port 8080. For a separate production API, set `VITE_API_BASE_URL` including `/api/v1` at build time and configure `CORS_ALLOWED_ORIGINS` with the frontend origin on the server.

To check attendance, sign in as allocated faculty, open the attendance register, select the class, date and lecture slot, and confirm the roster before saving. Verify the student's attendance summary and any correction requests with the corresponding account.

## AWS Amplify preview

The [Amplify Gen 3 configuration](../frontend/amplify.jsonc) builds the Vite frontend from `frontend` and serves `dist`. Direct visits to student, faculty and admin routes load `index.html`. Spring Boot, authentication and PostgreSQL stay on the existing backend.

1. Use Node.js 24 and AWS CLI v2 with `aws amplifygen3`. Sign in with `aws login` or your configured SSO profile. Verify the account with `aws sts get-caller-identity`. Use the same AWS region for all Amplify commands.
2. From `frontend`, check `aws amplifygen3 app list` and `aws amplifygen3 app get --app no-student-left-behind`. If the app is absent, run `aws amplifygen3 create --name no-student-left-behind` to provision it before setting the preview variable. If the name exists, verify ownership and project identity before deploying.
3. Set the preview API root with `aws amplifygen3 var set VITE_API_BASE_URL https://no-student-left-behind-backend.onrender.com/api/v1 --env preview`. Substitute the actual HTTPS Spring Boot address if it differs. Verify its `/health` endpoint first. Vite bundles this URL into public JavaScript. Keep database credentials, JWT secrets and AI keys on the backend.
4. Run `aws amplifygen3 deploy --env preview`. Add the exact HTTPS origin from the returned preview URL to the Spring Boot service's comma-separated `CORS_ALLOWED_ORIGINS`, preserving its other origins. Restart the backend after changing that setting. Verify sign-in and reload a dashboard route.

Changing the API URL requires another preview build. See the [AWS agent setup guide](https://docs.aws.amazon.com/amplify/latest/userguide/deploy-with-ai-agents.md).

## Checks

- From `frontend`, run `npm test`, `npm run lint` and `npm run build`.
- From `backend`, run `.\gradlew.bat test bootJar` or `./gradlew test bootJar`. The default test database is in-memory H2.
- For PostgreSQL integration tests, use a **disposable** local database named `nslb_test`. Export `NSLB_TEST_URL=jdbc:postgresql://127.0.0.1:5432/nslb_test`, `NSLB_TEST_USER` and `NSLB_TEST_PASSWORD` in the shell before running Gradle. Test schema creation and teardown destroy existing tables. JPA slice tests can still select H2. CI provides its own PostgreSQL service.

If the frontend cannot reach the API, check the backend startup log, the port and the configured origin. If the demo is empty, confirm both demo settings and the selected database. A database containing users skips automatic seeding.

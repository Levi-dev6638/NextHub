# NextHub — Opportunities Board

**English** · [Português (Brasil)](README.pt-BR.md)

I built NextHub to bring internships, courses, freelance work, and events together in a searchable, personalized opportunities board for students.

## Problem and solution

I saw students finding opportunities scattered across social networks, group chats, and physical boards. I centralized those listings in NextHub so students can find relevant options, keep a résumé and interests on their profile, save opportunities, and track applications. I also built a flow for companies to publish listings and manage applicants.

## MVP features

- I implemented student and company registration, login, and logout.
- I created student profiles with one selected area of interest, courses, education, preferred format, and availability.
- I added PDF résumé uploads (up to 5 MB) and restricted access to the applicant and the relevant company.
- I implemented opportunity listings, text search, and filters by type, format, and area. Text search also covers subjects.
- I added opportunity details, explainable recommendations, favorites, and internal or external applications.
- I let companies create, edit, and close opportunities, review applicants, and update application statuses. Companies can open a résumé from the candidate profile and change the status alongside the profile action; students can withdraw their applications.
- I configured application-based notifications to become read when opened; the unread indicator appears only while unread items remain in the current browser.
- I built a responsive interface with a light/dark theme, role-specific navigation, and a fixed mobile navigation bar that accounts for device safe areas. I kept favorite-grid columns consistent with fewer items, added a sliding tab indicator, and made opportunity details a centered, internally scrollable modal.
- I prepared fictional demonstration data: 20 opportunities, 10 users, 14 applications, and 3 favorites.

I require a résumé for internal applications and send students to the published application URL for external listings. I calculate up to three recommendations deterministically from the selected area of interest, course names, and preferred format; the application does not call an external AI service.

## Technology

- **Frontend:** I chose React 18, Vite 6, JavaScript, and CSS.
- **Backend:** I chose Java 25, Spring Boot 3.5.7, Spring Data JPA, Hibernate 6, and Bean Validation.
- **Persistence:** I use SQLite and local files for development; the hosting configuration uses PostgreSQL and private Supabase Storage.
- **Tests and quality:** I use JUnit 5, Spring Boot Test, Maven, ESLint, and GitHub Actions.

## Repository layout

```text
.
├── Back-end/
│   ├── src/main/java/br/com/nexthub/
│   ├── src/main/resources/application.properties
│   ├── src/main/resources/db/migration/
│   ├── data/nexthub.sqlite
│   ├── uploads/
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── public/
│   └── eslint.config.js
├── .github/workflows/ci.yml
├── .env.example
├── scripts/maven-wrapper.mjs
├── package.json              # Root development and test scripts
└── README.md
```

I organize `frontend/` and `Back-end/` as the single active application. The Maven build packages fictional data from `backend/data/seed.json`. The seed runs only when enabled and inserts missing records without updating existing users, opportunities, applications, or favorites. I keep local runtime data in SQLite and back up `Back-end/data/nexthub.sqlite` before manual maintenance.

## Prerequisites and setup

- Java 25 or newer.
- Node.js 22.13 or newer and npm.
- Maven Wrapper (included).

To set up the project, I run these commands from the repository root:

```sh
npm ci
npm --prefix frontend ci
copy .env.example .env
```

On macOS/Linux, use `cp .env.example .env` instead of `copy`. The root `.env` configures the Vite proxy; `VITE_API_URL` defaults to `http://localhost:8080/api`. The other values in `.env.example` are deployment references and are not loaded by Spring from the root `.env`. The backend optionally loads `Back-end/.env` before Spring starts; if it is absent, the defaults in `application.properties` apply. Existing operating-system variables take precedence. Do not set `SPRING_PROFILES_ACTIVE=prod` for local development; without that explicit setting, SQLite and local file storage remain in use.

## Run locally

To run NextHub, I open two terminals from the repository root.

Terminal 1 — API (PowerShell):

```sh
cd Back-end
.\mvnw.cmd spring-boot:run
```

Alternatively, run `npm run dev:backend` from the repository root. In Git Bash, macOS, or Linux:

```sh
cd Back-end
bash ./mvnw spring-boot:run
```

Terminal 2 — Vite frontend:

```sh
npm run dev:frontend
```

Then I open <http://localhost:5173/#/mural>; Vite proxies `/api` requests to the backend origin configured by `VITE_API_URL`.

I configured the backend to create or update `Back-end/data/nexthub.sqlite` with Hibernate (`ddl-auto=update`) without deleting existing data. Local seed loading is enabled by default and idempotent; production seed loading remains disabled by default. I can set the allowed CORS origin with `NEXTHUB_CORS_ALLOWED_ORIGIN` (default: `http://localhost:5173`).

For demonstrations, I use these fictional accounts, both with the password `demo1234`:

- Student: `ana@nexthub.demo`
- Company: `talentos@nexthub.demo`

## Frontend

I use React, JSX, Vite, and React Router's `HashRouter`; application routes appear after `#` (for example, `http://localhost:5173/#/mural`). I keep pages in `frontend/src/pages/`, shared components in `frontend/src/components/`, API calls in `frontend/src/services/api.js`, and the Vite proxy configuration in `frontend/vite.config.js`. The frontend sends same-origin `/api` requests and uses the Vercel rewrite in production.

## API endpoints

In the Java API, I preserved the contracts used by the frontend:

- Authentication: `POST /api/auth/register`, `/api/auth/login`, and `/api/auth/logout`; `GET /api/me`.
- Profile: `PATCH /api/profile`.
- Opportunities: `GET` and `POST /api/opportunities`; `PATCH` and `DELETE /api/opportunities/{id}`; `GET /api/company/opportunities`.
- Favorites: `GET /api/favorites` and `POST /api/favorites/{id}`.
- Applications: `GET /api/applications`, `POST /api/applications/{id}`, `PATCH /api/applications/{id}`, and `DELETE /api/applications/{id}` for the owning student to withdraw an application.
- Résumés: `POST /api/resume` and `GET /api/resume/{id}`.

## Tests and lint

```sh
npm run lint:frontend
npm run build:frontend
```

To validate the API, I run Java tests in a separate terminal. In PowerShell:

```sh
cd Back-end
.\mvnw.cmd test
```

In Git Bash, macOS, or Linux:

```sh
cd Back-end
bash ./mvnw test
```

The Maven suite currently covers backend startup, profile and application flows, seed idempotency, environment loading, and Supabase Storage request construction. The 14 frontend browser tests cover registration and login, student applications, company publishing, notification read state, candidate profile and résumé access, card interactions, tabs, dialogs, and mobile navigation while scrolling. To run the browser tests, I install Chromium once and run:

```sh
cd frontend
npm ci
npx playwright install chromium
npm run test:e2e
```

I configured Playwright to start the API and Vite automatically and to use a temporary SQLite database separate from my local database.

## CI

I configured GitHub Actions to run on pull requests targeting `main` and on pushes to `main`. The workflow installs both dependency sets and Chromium, lints and builds the frontend, runs backend tests, and exercises frontend happy paths with Playwright. I keep this configuration in `.github/workflows/ci.yml`. The workflow verifies changes; it does not contain a deployment job. Check GitHub Actions for the status of a specific run.

## Persistence and security

I modeled tables for users, opportunities, applications, favorites, and résumés. Authentication uses server-side HTTP sessions and BCrypt password hashes. Local development uses SQLite, Hibernate (`ddl-auto=update`), local file storage, and in-memory sessions. The `prod` profile uses PostgreSQL, Flyway, and JDBC-backed sessions; the production session schema is managed by migration V2, with Spring Session schema initialization disabled. Production uses private Supabase Storage. The API validates PDF uploads up to 5 MB and authorizes downloads for the résumé owner or a company that received an application from that student for one of its opportunities. The Supabase service key is backend-only. Production seed loading is controlled by `NEXTHUB_SEED_ENABLED` and defaults to `false`.

## Production hosting configuration

The production backend runs on Render and uses Supabase PostgreSQL and private Storage. `frontend/vercel.json` is configured to proxy `/api/*` to the Render API at `https://nexthub-backend.onrender.com`. The repository records this integration but does not establish current service uptime or confirm the Vercel frontend's deployment status. The GitHub Actions workflow runs checks only; it is not the deployment pipeline.

The current deployment is configured as follows:

1. **Supabase:** PostgreSQL and a private Storage bucket named `nexthub-resumes` are used by the production API. `SUPABASE_URL` must be the project origin only, such as `https://<project-ref>.supabase.co`, without `/storage/v1` or another path. The database uses the Supabase session-mode pooler connection details.
2. **Render:** the API is built from the repository root using `Back-end/Dockerfile`; the Dockerfile builds with the Maven Wrapper and the `production` profile. The server reads the port from `PORT` (default `8080`) and exposes `/actuator/health`.
3. **Vercel:** configure `frontend/` as the project root. Vite outputs `dist/`, and the existing rewrite forwards `/api/*` to Render so browser sessions remain same-origin. The rewrite destination is the configured Render API URL; change it only when the API origin changes.

The production database had no Flyway history when it was baselined at version `0`; deployment logs confirmed V1 and V2 were then applied successfully, reaching version `2`. V1 creates the application tables and V2 creates the Spring Session JDBC tables. Subsequent startups use the existing Flyway history; these successful migrations are not reapplied.

Configure these values in the Render dashboard, not in source files or the frontend:

| Variable | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DATABASE_URL` | `jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require` |
| `DATABASE_USERNAME` | Exact pooler username shown by Supabase |
| `DATABASE_PASSWORD` | Supabase database password |
| `SUPABASE_URL` | Project origin only: `https://<project-ref>.supabase.co` |
| `SUPABASE_STORAGE_BUCKET` | `nexthub-resumes` |
| `SUPABASE_SERVICE_ROLE_KEY` | Project service key; backend-only secret |
| `NEXTHUB_CORS_ALLOWED_ORIGIN` | Exact HTTPS URL of the Vercel frontend |
| `NEXTHUB_SEED_ENABLED` | `false` |
| `DATABASE_POOL_MAX` | `5` (optional) |
| `SESSION_TIMEOUT` | `30m` (optional) |

In `.env.example`, `VITE_API_URL` configures the local Vite proxy; the remaining entries are placeholders for deployment and Spring does not load the root file. The backend's optional `.env` loader reads `Back-end/.env` before Spring starts, while operating-system variables take precedence. Set production variables in provider dashboards; never commit keys, passwords, or `.env` files. Keep the bucket private and never configure the service key in Vercel. Demo seeding is disabled by default in `prod`; if a demo load is needed, enable it for a controlled single-instance startup and then restore `false`.

**Hosting limitations:** free plans can sleep, pause, impose resource limits, or use ephemeral filesystems; those behaviors and quotas change over time. Do not rely on local SQLite or local files for durable production data, and maintain verified backups for important records. This setup is intended for demonstration and evaluation unless the services and operational controls are upgraded accordingly. Résumés contain personal information; use fictional data until consent, retention, and privacy requirements are established.

Official references: [Supabase plans](https://supabase.com/pricing), [Supabase PostgreSQL connections](https://supabase.com/docs/guides/database/connecting-to-postgres), [private buckets](https://supabase.com/docs/guides/storage/buckets/fundamentals), [Render Free limitations](https://render.com/docs/free), and [Vercel Hobby plan](https://vercel.com/docs/plans/hobby).

Before deploying, validate locally:

```sh
npm run lint:frontend
npm run build:frontend
npm test
cd Back-end
.\mvnw.cmd -Pproduction -DskipTests package
```

Also verify `/actuator/health`, login and session persistence, registration/application flows, and résumé upload/download in the hosted environment. Confirm that an unauthorized student or company cannot download another user's résumé. The Docker build and real Supabase integration must be verified in the provider environment because they require Docker and external services/credentials.

## Team

- **My class:** TDS — mixed groups 6570, 6756, and 6863
- **Tech lead:** Levi (`Levi-dev6638`)
- **Me, presentation lead:** Lucas (`martinszvx`)
- **My teammate:** Giovana (`Giovana-Bernardes`)

## Links

- **Repository:** <https://github.com/Levi-dev6638/NextHub>
- **Production API:** <https://nexthub-backend.onrender.com>
- **Vercel frontend status:** Check the Vercel project dashboard

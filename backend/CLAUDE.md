# Daily Riel backend

This is the development and operations guide for the web API. The project uses Java 21, Spring Boot 3.4, Gradle Kotlin DSL, PostgreSQL 14+ and an executable WAR. The HTML prototype runs independently.

## Layout

| Module | Responsibility |
| --- | --- |
| `common/` | Shared API envelope, exception handling, trace and access filters, RSA token support, persistence and Phnom Penh date utilities |
| `backoffice-api/` | The web application, security rules, OpenAPI configuration and feature packages under `com.dailyriel.api` |
| `backoffice-api/src/main/resources/db/migration/` | PostgreSQL Flyway migrations owned by the web application |
| `deploy/` | Tomcat environment setup example |

Add web features as siblings of `auth/`. Keep controllers, transactional services, DTO records and mappers together by feature. Put entities and repositories under `com.dailyriel.common`. Assign each controller operation a stable `@ApiId`. The response contains `status`, `common.apiId`, `common.requestId` and a UTC timestamp, plus `data` on success or `error` on failure.

## Build and test

From `backend/` with a Java 21 JDK, run:

```powershell
.\gradlew.bat clean build
```

On Linux or macOS use `sh gradlew clean build`. The tests use an in-memory database and generate temporary RSA keys. The deployable artifact is `backoffice-api/build/libs/daily-riel.war`.

## Run locally

1. Create a PostgreSQL role and a database it owns. The dev defaults are role `daily_riel` and database `daily_riel_dev`.
2. Run `Copy-Item .env.example .env` (or `cp .env.example .env`) and set the database password. The Gradle run task reads configuration from the backend directory.
3. Generate the key pair using the [RSA key instructions](backoffice-api/src/main/resources/certs/README.md).
4. For a new database or an upgrade, set `SPRING_FLYWAY_ENABLED=true` in `.env`. Start the API with `.\gradlew.bat :backoffice-api:bootRun`. Flyway applies pending migrations before JPA starts. Existing installations need V2 for account setup.
5. Open [Swagger UI](http://localhost:8080/swagger-ui.html). Its OpenAPI JSON is available at `/v3/api-docs`.

Provision the first user in the application database. Generate a BCrypt hash locally with a cost of 12, for example using `htpasswd -nBC 12 owner`, which prompts for the password. In `psql`, supply the hash portion of its output starting with `$2`:

```sql
\prompt 'Email: ' account_email
\prompt 'Display name: ' account_name
\prompt 'BCrypt password hash: ' account_hash
INSERT INTO users (email, display_name, password_hash)
VALUES (lower(:'account_email'), :'account_name', :'account_hash');
```

## Authentication

| Method and route | Input | Result |
| --- | --- | --- |
| `POST /api/v1/auth/login` | JSON `email`, `password` | Access and refresh tokens |
| `POST /api/v1/auth/refresh` | JSON `refreshToken` | A new pair, invalidating the prior refresh token |
| `GET /api/v1/auth/me` | Bearer access token | User ID, email and display name |
| `POST /api/v1/auth/logout` | Bearer access token | Revokes the account’s current refresh token |

Use **Authorize** in Swagger UI to test the protected endpoints. Refresh tokens rotate under a database row lock. Each account has one current refresh token. Access tokens remain valid until expiry. The app uses RS256 and BCrypt cost 12. Database timestamps are UTC; business dates use `Asia/Phnom_Penh`.

## Account setup

The first request to settings or categories creates that user's defaults in one transaction. Paydays start at 5 and 19, the salary shortcut starts at 20,000 USD cents, and the manual exchange rate stays empty until the user saves it.

| Method and route | Result |
| --- | --- |
| `GET /api/v1/settings` | Two paydays, salary in cents, rate mode and KHR per USD |
| `PUT /api/v1/settings` | Accepts e.g. `{"paydayDays":[5,19],"salaryPresetCents":20000,"manualKhrPerUsd":4000}` and returns saved settings |
| `GET /api/v1/categories` | The signed-in user's five income and nine expense defaults, with stable IDs and display order within each kind |

Choose two distinct days from 1 through 28. The API returns them in ascending order. The salary preset is a positive whole number of cents and the manual rate is a positive whole number of riel per dollar.

## Income

Apply Flyway V3 before using Income. All endpoints below require a signed-in user. Paths are relative to `/api/v1`.

| Method | Path | Result |
| --- | --- | --- |
| GET | `/incomes?month=2026-12` | Entries newest first, total USD cents and totals by category. The month defaults to the current month in Cambodia. Optional `categoryId` filters the entries while keeping the full month's totals. |
| POST | `/incomes` | Creates an entry with the account's current rate. Supply `receivedOn`, `categoryId`, `amount`, `currency` and optional `note`. |
| PUT | `/incomes/{id}` | Revises the entry using its original rate. |
| DELETE | `/incomes/{id}` | Removes an entry from the list and totals. |
| POST | `/incomes/{id}/restore` | Undoes deletion with the original ID, rate and date. |
| POST | `/incomes/salary` | Records today's salary using the current account preset. Send a JSON object. |

Both creation endpoints accept an optional UUID `requestId` to deduplicate retries within an account. Send amounts as decimal strings for exact precision. The API returns the original amount and USD-cent totals as strings. KHR entries use whole riel and round to the nearest USD cent at the saved rate.

## Expenses and favourites

Apply Flyway V4 to add expenses and favourites. The migration gives existing accounts with the default Coffee/Drinks category a Coffee shortcut for 6,000 KHR. New accounts get the same shortcut during account setup. An expense stores its original currency, amount, category, date and exchange rate. Editing a favourite affects future taps.

| Method | Path relative to `/api/v1` | Purpose |
| --- | --- | --- |
| GET | `/expenses?month=YYYY-MM` | Monthly entries, monthly and category totals, and spending today in Cambodia. Optional `categoryId` filters the entries. |
| POST / PUT | `/expenses` / `/expenses/{id}` | Record or revise an expense with `spentOn`, `categoryId`, `amount`, `currency`, optional `note` and optional `favouriteId`. |
| DELETE / POST | `/expenses/{id}` / `/expenses/{id}/restore` | Delete or undo deletion, retaining the original rate. |
| POST | `/expenses/from-favourite/{id}` | Record the current shortcut for today. Send a JSON object. Both expense creation endpoints accept a UUID `requestId` to deduplicate retries. |
| GET / POST | `/favourites` | List or create favourite expense templates for the signed-in account. |
| PUT / DELETE | `/favourites/{id}` | Revise or remove a shortcut. |
| PUT | `/favourites/order` | Submit `{"ids":[...]}` containing all current favourite IDs in the desired order. |

## Prototype backup import

Apply Flyway V5 to enable per-account previews, restore receipts, and retention of the latest confirmed source file. The web app accepts Moto Money version 2 export envelopes with data schemas 2 through 4, up to 16 MiB. Each restored ledger entry keeps its original currency, recorded exchange rate, and stored USD cents. The import also preserves category order and visibility, favourite order, and the salary shortcut.

| Method | Path relative to `/api/v1` | Purpose |
| --- | --- | --- |
| POST | `/backup/preview` | Upload multipart field `file`. Returns the preview ID, existing and incoming counts, settings, totals, and deferred record counts. |
| POST | `/backup` | Send the same multipart `file` and `previewId` after confirmation. Replaces the signed-in account's supported finance records in one transaction. |
| GET | `/backup` | Reports whether this account has a retained source file. |
| GET | `/backup/source` | Downloads the original bytes of the latest confirmed upload. |

If the file or account changes after preview, confirmation returns HTTP 409 and the user can preview again. A repeat of the latest successful confirmation is idempotent. Older pay-period salaries and bills migrate into ledger entries. A subsequent confirmed restore replaces the retained file and the live records.

## Daily budget

Apply Flyway V6 to populate budget movements from previously confirmed backups. New imports write these movements in the same transaction as the ledger entries. The budget uses the account’s two paydays, each entry’s recorded USD cents, and the current date in Cambodia. Each payday starts a new spending period. Starting money and spending-related savings and loan movements affect the period budget. Only income and expenses contribute to calendar-month totals.

| Method | Path relative to `/api/v1` | Purpose |
| --- | --- | --- |
| GET | `/dashboard` | Monthly totals, current period, today’s allowance and spending, payday reminder, and daily chart values. |
| GET | `/periods/current` | Current period dates, budget breakdown, days left, and today's spendable amount. |
| POST | `/dashboard/preview` | Preview an income or expense draft using `kind`, `date`, `amount`, `currency`, and optional existing entry `id`. |
| PUT | `/periods/current/starting-money` | Set today’s manual opening with `date` and whole USD `amountCents`. Zero clears the manual opening for that date. |

## Deployment

Select `dev`, `sit`, `uat` or `prod` with `SPRING_PROFILES_ACTIVE`. Configure the datasource, allowed web origins and external PEM file URLs for the target environment. Production defaults to a 30-minute access token. Access logs record request metadata and omit headers and bodies that could contain credentials or financial records.

For Tomcat 10.1, copy [setenv.sh.example](deploy/setenv.sh.example) to `bin/setenv.sh`, configure the protected shell environment file, and deploy the WAR. Deploy as `ROOT.war` for the documented root URLs or prepend the Tomcat context path. Tomcat controls the deployment port.

The [backend blueprint](../docs/backend/backend-structure.md) describes the conventions. The [money tracker plan](../docs/money-tracker/money-tracker-plan.md) describes the finance features for subsequent slices.

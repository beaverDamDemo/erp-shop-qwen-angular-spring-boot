# ERP Shop + Local Qwen — Project Spec

Status: **scaffold, schema, seed data, all ERP screens, Receive delivery, the overview and the AI assistant done.** Next: polish and the recording (section 10). This file records every decision made so far. Read it before starting work.

## 1. Goal

A portfolio demo ERP for a small **computer parts shop**. It has a classic ERP UI and an **AI assistant powered by a local Qwen model** that answers plain-English questions about the shop's data.

- Runs **only on localhost**. It won't be deployed, but it is built as if it could be deployed for a real small business.
- The final result is shown through a **screen recording / screenshots**.
- Example questions the assistant must handle:
  - "Who was the customer that bought about 1 month ago 10 units of X from us?"
  - "Which of our items uses a 120 mm x 25 mm 12V fan?"
  - "Find me a white computer case that was sold in the past week."

## 2. Domain

- Computer parts shop that **also sells its own pre-built PCs**.
- Pre-built PCs have a **bill of materials** (case, fans, PSU, CPU, ...), so "which items use part X" questions have real data behind them.
- Products have **category-specific attributes** (colour, size, voltage, form factor, wattage, ...) that are searchable by the AI.
- UI and data: **English only**. Currency: **EUR**.

## 3. Tech stack

| Layer | Choice |
|---|---|
| Frontend | Angular (CLI 22.x) + **Angular Material** (layout, forms, dialogs, tabs) + **AG Grid Community** (MIT, all data tables) |
| Backend | Spring Boot (Java 25) + Spring Data JPA + Flyway + Spring Security + Spring AI |
| Database | PostgreSQL 17.9 in the **existing Docker container `pg_db_local`** (port 5432) |
| LLM | **Ollama** (already installed, port 11434), using its OpenAI-compatible API at `/v1` |
| Model | Qwen, sized for a **12 GB GPU**: `qwen3:4b` as the default (run as `erp-qwen3:4b`, the same model with a 16k context window; see section 8a); `qwen3:8b` and `qwen3:14b` as stronger options. The model is a config setting. |
| Build | **Maven** for the backend, npm/Angular CLI for the frontend |
| Auth | Spring Security with **JWT** tokens |
| Version control | Git repository at the project root, branch `main` |

- Atomic Chat is **not used**. The backend talks to Ollama directly. Keep the LLM connection OpenAI-compatible so the provider can be swapped by changing config.
- Installed versions (checked 2026-12-19): Java 25, Node 24.15, npm 12.2, Angular CLI 22.3.2, Docker 29.9, Ollama 0.40.24.
- Ollama 0.40.25 (2026-12-20) with `qwen3:4b` pulled, plus `erp-qwen3:4b` = the same weights with a 16k context (`ollama/erp-qwen3-4b.Modelfile`). Runs 100 % on the GPU (about 3–5 GB).

## 4. Naming

- Fictional shop name: **Mythic Chipworks**. It appears only in the UI and data, never in folder, package or database names.
- Project (root) folder: `erp-shop-qwen-angular-spring-boot`. The root name carries the description, so the subfolders are short.
- Names that live outside the project folder (the shared Postgres container, IDE project names) stay **long and descriptive**. The following names are confirmed:

| Part | Confirmed name |
|---|---|
| Frontend folder | `frontend/` (Angular project name: `erp-qwen-computer-parts-shop-frontend`) |
| Backend folder | `backend/` (Maven artifactId: `erp-qwen-computer-parts-shop-backend`) |
| Database | `erp_qwen_computer_parts_shop_demo` |
| Database login for the app | `erp_qwen_computer_parts_shop_app` |
| Read-only database login for the AI | `erp_qwen_computer_parts_shop_ai_readonly` |
| Java package | `com.portfolio.erpqwen.computerpartsshop` |

Database names use underscores, not dashes (dashes would need quoting), and stay within Postgres's 63-character limit.

## 5. Database

- A **separate database** inside `pg_db_local`, completely isolated from the other projects' databases. Created by `database/setup.sh` (safe to rerun).
- Its own login for the app, plus a **read-only login used only by the AI**, so AI-generated SQL can never change data.
- The AI login: `SELECT` on schema `public` only (also for future tables), `default_transaction_read_only = on`, `statement_timeout = 5s`.
- Login data (`auth.app_user`) lives in a separate **`auth` schema the AI cannot see**. Business tables go in `public`.
- Schema managed with Flyway migrations, run by the app login.
- Local-dev passwords are defaults in `application.yml` / `setup.sh`, overridable by environment variables (`ERP_DB_APP_PASSWORD`, `ERP_DB_AI_PASSWORD`, `ERP_JWT_SECRET`, `ERP_AI_MODEL`, ...).

## 5a. Login

- JWT (HS256), 8 h lifetime, issued by `POST /api/auth/login`; all other `/api` calls need `Authorization: Bearer`.
- Demo users created on first start: `manager` / `manager` (Morgan Reyes, MANAGER) and `sales` / `sales` (Sam Okafor, SALES).
- The frontend runs on **port 4300** (4200 is taken by another project); it calls `/api/...` and the Angular dev server proxies that to `localhost:8080`.

## 5b. Local machine notes

- **Avast HTTPS scanning** re-signs TLS certificates. Node already trusts it (`NODE_EXTRA_CA_CERTS`); Java/Maven needs `MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` or downloads fail with "PKIX path building failed". It is set as a Windows user environment variable (2026-12-20); an Avast URL exception alone did not help.

## 6. Seed data (generated)

| Entity | Volume |
|---|---|
| Products | ~1000, each with stock on hand; some are pre-built PCs with a bill of materials |
| Suppliers | 4 |
| Customers | ~150, generic international names, mix of businesses and individuals |
| Sales invoices | ~500 over the last 12 months, 1–6 lines each, weighted towards popular items |
| Supplier deliveries (purchases) | ~60–100, so every product has delivery history |

- **Backdated history:** the data must look like a shop that has been running for about a year. Every date (invoice dates, delivery dates, stock movements, customer "created" dates, audit timestamps) is generated going back up to ~12 months from the day the data is loaded, never left as the real insert time.
- The dates are anchored to the day of seeding, so relative-time questions ("about 1 month ago", "past week") always have data. One command wipes the data and seeds it again, which moves the history up to the current date (e.g. right before a recording).
- The seed is random but reproducible (fixed random seed), so the same products/customers come back each time; only the dates shift.
- Stock on hand must agree with the history: deliveries minus sales.
- Generated by `backend/.../seed/` (catalog in `Catalog.java`, pre-built PCs in `Prebuilts.java`, simulation in `DemoDataGenerator.java`). It seeds automatically when the database is empty. **Reseed before a recording:** `java -jar target/*.jar --erp.seed.mode=reset` (or `./mvnw spring-boot:run -Dspring-boot.run.arguments=--erp.seed.mode=reset`).
- What it produces (as of 2026-12-19): 982 products (17 pre-built PCs), 150 customers, ~540 invoices, ~75 deliveries, ~3500 stock movements. Catalog, suppliers and customers are identical every run; the sales history follows the calendar of the seeding day.
- Planted for the example questions: Kestrel Forge Studios GmbH bought 10x Noctua NF-A12x25 PWM ~31 days before seeding; a white NZXT H6 Flow case was sold 3 days before seeding.
- **Products use real brand and model names** (e.g. Noctua, AMD, Corsair, Fractal Design). The shop's own pre-built PCs get Mythic Chipworks model names.
- The fictional shop is called **Mythic Chipworks**.

## 7. Modules / screens

- **Login**: Spring Security with token auth and 2 seeded demo users (e.g. Manager, Sales). No user-management screen.
- **Home overview** (not an admin panel): today's/recent sales, low-stock warnings, recent deliveries.
- **Products / Inventory**: an AG Grid list with filtering.
- **Product detail page** (the main screen):
  - Header: name, SKU, category, price, **stock on hand**, attributes
  - **Deliveries tab**: supplier, delivery date, quantity, purchase price
  - **Sales history tab**: date, customer, quantity, price, link to the invoice
  - **Parts tab**: the parts list (for pre-built PCs) or "used in" (for parts)
- **Customers**, **Suppliers**, **Sales invoices**, **Supplier deliveries / purchases**, **Stock movements**
- **AI Assistant**: a chat panel available from anywhere in the app.
- **No separate admin panel.**
- **View only**, with one exception: a **Receive delivery** page. When a supplier brings goods, the user enters the supplier, the delivery date and lines (existing product, quantity, purchase price). Saving creates the supplier delivery and its stock movements, and stock on hand goes up. Nothing else in the UI changes data.
  - Both demo users may receive deliveries.
  - When a product is picked, the purchase price is pre-filled with the last price paid for it (editable).
  - **Quick-create product:** if the supplier brings an item the shop never stocked, a "New product" button in the form creates it (name, brand, category, SKU, retail price, reorder level, attributes) and adds it as a line.
- Overview: cards for today's and the last 7 days' sales, the latest invoices and deliveries, and a low-stock list (stock on hand at or below the product's `reorder_level`).
- Layout: left side menu (Overview, Products, Customers, Suppliers, Invoices, Deliveries, Stock movements), top bar with the user and logout, AI assistant as a slide-out panel on the right.
- Tables: AG Grid loads all rows and filters in the browser (data volumes are small).
- Theme: light Angular Material theme. Roles: manager and sales see the same screens.

## 8. AI assistant design

- **Main approach: tool calling.** The backend exposes typed functions to Qwen (e.g. `searchProducts(category, attributes)`, `searchSales(product, quantity, dateFrom, dateTo)`, `findProductsUsingComponent(spec)`). Qwen picks a tool and fills in the parameters, and the backend runs a safe query. Fuzzy dates ("about 1 month ago") become a date range with a margin.
- **Fallback: read-only text-to-SQL** (`SELECT` only) through the read-only login, for questions no tool covers.
- **The response is structured**: a text answer, plus result items as entity references (type + id), plus which tool or SQL was used.
- **The UI shows the results as clickable cards/rows**. Clicking one navigates to that entity's page (product, invoice, customer...).
- The UI also shows **which tool or SQL the assistant ran**, for transparency in the recording.
- A possible later step: the assistant can trigger **navigation and filtering only**. It **never changes data**.

### 8a. As built (2026-12-20)

- Backend package `assistant`: `POST /api/assistant/ask` (`{question, history}`) returns `{answer, results, table, steps, model, durationMs}`; `GET /api/assistant/status` says whether Ollama is reachable and the model is installed.
- Tools (`AssistantTools`, a new instance per question): `findProducts`, `findSales` (`aroundDaysAgo` adds a ±25 % / at least ±4 day margin; `withinLastDays`), `findProductsUsingComponent` (pre-built PCs whose bill of materials contains the part, cases/coolers that come with fans of the size, and pre-built PCs using those), `runSql`. The first three run fixed parameterised SQL on the app login; `runSql` runs on the read-only login through its own small pool (`ReadOnlySql`), one `SELECT`/`WITH` only, wrapped in `LIMIT 50`.
- Result cards: the records of the last tool call that found something. SQL rows become cards when they have `*_id` columns; otherwise the rows come back as a table.
- At most 6 tool calls per question. Up to 6 earlier messages are sent along for follow-ups.
- **Thinking:** `qwen3:4b` cannot really switch thinking off (`reasoning_effort: none` only moves the reasoning into the answer text). Left on: Ollama returns it separately and the answer stays clean; `<think>` and stray `<record>`-style blocks are stripped anyway. Temperature 0.6 (recommended for thinking mode).
- **Context:** Ollama defaults to 4096 tokens and silently drops half the prompt when a question needs more (seen in its log as "context shift … truncated"). The OpenAI-compatible API ignores `num_ctx`, so the model comes from a Modelfile with `num_ctx 16384`. Questions use about 4–6k prompt tokens.
- Spring AI 2.1.1's OpenAI module uses the official OpenAI Java SDK: `base-url` must end in `/v1`. Timeout 180 s, no retries.
- Tested: the three example questions (correct, 13–45 s), top customers and units per supplier (SQL fallback), a follow-up ("what else did that customer buy"), a delete request (refused), a question with no match (says so).
- UI: "Ask the assistant" in the top bar opens a 440 px side panel (stays open while navigating; the chat lives in a root service). Example questions, a seconds counter while thinking, answers with clickable cards and related links, SQL table, and an expandable "How I found this" with each tool call, its arguments and SQL.
- **Opening pages (added 2026-12-20, evening):** a fifth tool, `openPage`, opens a page on the user's screen with its filters set ("show me the unpaid invoices from the last 30 days", "open the deliveries from Gryphon"). `PageLinks` maps the model's loose wording to the filters each list keeps in its URL (category code, `stock=low`, `type`, `status`, `period`, supplier id, `kind`). It infers the page from the filters when the model leaves it out. Unknown values come back to the model as errors it can fix, and filters that don't exist on that page are reported as ignored. The response carries `navigation` (`path`, `queryParams`, `label`); the panel navigates there and shows an "Opened …" chip that reopens the page. The model doesn't see the rows, so it is told not to name or count them. The list pages read their filters only when created, and Angular reuses a page when only the query changes, so `AssistantRouteReuseStrategy` recreates the innermost page during an assistant navigation; all other navigation is unchanged.
- `runSql` loosens name matching: `name = 'Gryphon'` and wildcard-free `ILIKE 'Gryphon'` become `ILIKE '%Gryphon%'`. Before this change, the 4B model compared supplier names exactly and wrongly reported "no deliveries".

## 9. Resolved decisions

1. The names in section 4 are confirmed: short `frontend/` and `backend/` folders, long names for the database, logins, package and build metadata.
2. The fictional shop is called **Mythic Chipworks** (title only).
3. Config default model is `erp-qwen3:4b` (`qwen3:4b` with a 16k context); larger sizes via a copied Modelfile and `ERP_AI_MODEL`.
4. Angular CLI is updated to 22.3.2.
5. The UI is view only, plus the Receive delivery page (see section 7). Layout, tables, theme and roles as in section 7 (decided 2026-12-20).

## 9a. Open items (as of 2026-12-19, end of day)

- Backend JAR is 175 MB (probably Spring AI's transitive dependencies). Check later; harmless locally.
- Product specs are approximate (real names, plausible details); fine for the demo.

## 10. Next steps

1. ~~The user renames the project folder and reopens it in VS Code.~~ Done.
2. ~~Settle the remaining open questions.~~ Done (Maven, git, real brands, backdated seed, JWT).
3. ~~Scaffold the backend, frontend, database and the user/login setup.~~ Done (Spring Boot 4.2.1, Spring AI 2.1.1, Angular 22.3, Material 22.3, AG Grid 37).
4. ~~Build the schema and the seed data generator.~~ Done.
5. Build the ERP screens.
   - ~~Products read API~~ Done (`/api/products` with optional `category`, `search`, `lowStock`, `prebuilt`; `/api/products/{id}` plus `/deliveries`, `/sales`, `/parts`, `/used-in`; `/api/categories`). Reads use plain SQL (`JdbcClient`) returning records; JPA entities come with the Receive delivery write path (step 4 below), together with ID sequences (business tables have no sequences yet).
   - ~~Products list (AG Grid) and product detail page~~ Done. List filters live in the URL (`/products?stock=low&type=prebuilt&category=CASE&search=white`), so the overview can link to them.
   - ~~Customers and suppliers screens~~ Done (`/api/customers`, `/api/customers/{id}` plus `/invoices`, `/products`; `/api/suppliers`, `/api/suppliers/{id}` plus `/deliveries`, `/products`). Detail pages share `StatCard` and `ContactCard`; all grids use `listColDef` / `tabColDef` from `shared/grid.ts`.
   - ~~Invoices, deliveries and stock movements screens~~ Done (`/api/invoices`, `/api/invoices/{id}` with lines; `/api/deliveries`, `/api/deliveries/{id}` with lines; `/api/stock-movements?productId=`). Lists have a period filter (`?period=today|7d|30d|12m`) and a running total of the visible rows; the product page has a Stock movements tab. Filters are in the URL via `shared/list-state.ts`.
   - ~~Receive delivery page~~ Done (`/deliveries/new`; `POST /api/deliveries`, `POST /api/products` for quick-create). JPA entities in `domain/` (Product, SupplierDelivery + lines, StockMovement), ID sequences from `V3__id_sequences.sql` (the seeder resyncs them after seeding). Products are row-locked while stock changes; delivery numbers and SKUs are generated under an advisory lock. Validation errors come back as problem details (`detail` = readable message).
   - ~~Overview page~~ Done (`GET /api/overview`). Four figure cards that link to the filtered lists (sales today, last 7 days vs the previous 7, unpaid invoices, low stock), a 30-day sales-per-day column chart with hover/keyboard tooltips and a table view, and the latest invoices, latest deliveries and the products running lowest. "Today" is the server's date, so on a day without invoices the today card shows €0.
   - AG Grid is registered in `shared/grid.ts`, not `main.ts`, so the first download stays at ~320 kB and the production build meets its size budget.
6. ~~Integrate the AI assistant with Ollama/Qwen and test it on the example questions.~~ Done (section 8a).
7. **Next:** try `qwen3:8b` for answer quality vs speed; ~~optionally let the assistant navigate/filter lists~~ (done: `openPage`, see 8a); reseed (`--erp.seed.mode=reset`) and record the demo.

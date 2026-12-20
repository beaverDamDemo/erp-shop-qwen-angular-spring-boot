# Mythic Chipworks ERP

A demo ERP for a fictional computer parts shop, with an AI assistant powered by a local Qwen model (Ollama) that answers plain-English questions about the shop's data.

Angular + Angular Material + AG Grid · Spring Boot + Spring AI · PostgreSQL · Ollama / Qwen

> **Status: localhost only.** There is no hosted demo. The app runs on a local machine against a local PostgreSQL database (in Docker), and the AI model runs locally in Ollama. All shop data is generated demo data; the passwords and secrets in the config are local-development defaults.

![The assistant answers who bought 10 Noctua fans a month ago, and its result card opens the invoice](docs/screenshots/assistant-demo.gif)

*Asking the assistant a question in plain English. The answer links to the records it found; clicking the card opens the invoice. The model's thinking time (about 25 s here) is cut from the recording.*

## What it does

Mythic Chipworks is a made-up shop that sells computer parts and assembles its own pre-built PCs. The app is its back office:

- **Overview**: today's and this week's sales, unpaid invoices, low stock, a 30-day sales chart and the latest documents.
- **Products, customers, suppliers, sales invoices, supplier deliveries and stock movements**: searchable, filterable lists (filters are kept in the URL, so every view can be linked to) and a detail page for every record.
- **Receive delivery**: enter the goods a supplier brought in. Prices are prefilled from the last purchase, a product never stocked before can be created on the spot, and saving adds the units to stock.
- **AI assistant**: answers questions about the shop's data, such as "who bought this a month ago?" or "which of our PCs use this fan?", with links to the records it used. It can also open a list for you with the filters set ("show me the unpaid invoices from the last 30 days").

The database holds about 1,000 products and a year of generated sales and deliveries.

## Screenshots

| | |
|---|---|
| ![Overview page with key figures, a 30-day sales chart and the latest invoices, deliveries and low-stock products](docs/screenshots/overview.png) | ![Product list filtered to graphics cards](docs/screenshots/products.png) |
| **Overview.** Each figure links to the matching filtered list. | **Products.** Search, category, stock and type filters. |
| ![Pre-built PC detail page showing its specifications and the nine parts it is assembled from](docs/screenshots/product-detail.png) | ![Sales invoice with customer, payment status and invoice lines](docs/screenshots/invoice.png) |
| **A pre-built PC** and the parts it is assembled from. | **A sales invoice.** |
| ![Receive delivery form with a supplier and three products filled in](docs/screenshots/receive-delivery.png) | ![Assistant listing pre-built PCs that use a 120 mm 12 V fan, each with the fan it contains](docs/screenshots/assistant-tools.png) |
| **Receive delivery.** The last price paid is shown under each cost. | **Assistant, tool calling:** "Which products use a 120 mm 12V fan that is 25 mm thick?" |
| ![Assistant answering the top 5 customers by revenue with a table and the SQL query it wrote](docs/screenshots/assistant-sql.png) | |
| **Assistant, own SQL:** for questions the tools don't cover, the model writes a `SELECT`, which runs on a read-only login. **How I found this** shows the query. | |

## How it is built

- **Frontend:** Angular 22 (standalone components and signals), Angular Material and AG Grid.
- **Backend:** Spring Boot 4 on Java 25, JWT sign-in with two roles (manager and sales), Flyway migrations, PostgreSQL with product specifications stored as JSONB.
- **Assistant:** Spring AI talks to a Qwen 3 model that runs locally in Ollama, so no data leaves the machine. The model picks from typed tools that run fixed, parameterised SQL. When none fits, it writes its own query, which runs on a separate database login that can only read, cannot see user accounts and stops after 5 seconds.

| Folder | Contents |
|---|---|
| `frontend/` | Angular app |
| `backend/` | Spring Boot API (Maven) |
| `database/` | One-time database and login setup |
| `SPEC.md` | Design decisions |

## Running locally

Requires Java 25, Node 24, Docker with a Postgres container named `pg_db_local`, and (for the assistant) Ollama.

```sh
# 1. Database and logins (once)
sh database/setup.sh

# 2. Backend on http://localhost:8080
cd backend && ./mvnw spring-boot:run

# 3. Frontend on http://localhost:4300
cd frontend && npm install && npx ng serve

# 4. For the assistant: the model, plus a copy of it with a 16k context window
ollama pull qwen3:4b
ollama create erp-qwen3:4b -f ollama/erp-qwen3-4b.Modelfile
```

Sign in with `manager` / `manager` or `sales` / `sales`.

The backend fills an empty database with a year of generated shop history. To regenerate it so the history ends today (e.g. right before a recording):

```sh
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.arguments=--erp.seed.mode=reset
```

## The assistant

Open it with **Ask the assistant** in the top bar. It answers questions such as "Who was the customer that bought about 1 month ago 10 units of Noctua NF-A12x25 from us?", "Which of our items uses a 120 mm x 25 mm 12V fan?" or "Which 5 customers spent the most this year?".

- The model calls typed tools (`findProducts`, `findSales`, `findProductsUsingComponent`) that run fixed, parameterised SQL; for anything else it writes a `SELECT` (`runSql`) that runs on a read-only database login.
- The records it finds appear as clickable cards; **How I found this** shows every tool call, its arguments and the SQL.
- It can also open a page for you with its filters set (`openPage`): "Open the unpaid invoices from the last 30 days" switches the main screen to the invoice list filtered to unpaid invoices from the last 30 days.
- The model is set with `ERP_AI_MODEL` (default `erp-qwen3:4b`). Ollama's default context window (4096 tokens) is too small for the tools and their results and silently drops half the conversation, hence the Modelfile. For another size, copy the Modelfile, change `FROM` (e.g. `qwen3:8b`) and set `ERP_AI_MODEL` to the new name.
- Answers take about 10–45 seconds on a 12 GB GPU: Qwen 3 thinks before each tool call.

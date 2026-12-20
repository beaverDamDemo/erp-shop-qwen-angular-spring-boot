# Mythic Chipworks ERP

A demo ERP for a fictional computer parts shop, with an AI assistant powered by a local Qwen model (Ollama) that answers plain-English questions about the shop's data.

Angular + Angular Material + AG Grid · Spring Boot + Spring AI · PostgreSQL · Ollama / Qwen

> **Status: localhost only.** There is no hosted demo. The app runs on a local machine against a local PostgreSQL database (in Docker), and the AI model runs locally in Ollama. All shop data is generated demo data; the passwords and secrets in the config are local-development defaults.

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
- The model is set with `ERP_AI_MODEL` (default `erp-qwen3:4b`). Ollama's default context window (4096 tokens) is too small for the tools and their results and silently drops half the conversation, hence the Modelfile. For another size, copy the Modelfile, change `FROM` (e.g. `qwen3:8b`) and set `ERP_AI_MODEL` to the new name.
- Answers take about 10–45 seconds on a 12 GB GPU: Qwen 3 thinks before each tool call.

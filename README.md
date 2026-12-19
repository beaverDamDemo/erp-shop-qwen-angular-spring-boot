# Mythic Chipworks ERP

A demo ERP for a fictional computer parts shop, with an AI assistant powered by a local Qwen model (Ollama) that answers plain-English questions about the shop's data.

Angular + Angular Material + AG Grid · Spring Boot + Spring AI · PostgreSQL · Ollama / Qwen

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

# 4. For the assistant
ollama pull qwen3:4b
```

Sign in with `manager` / `manager` or `sales` / `sales`.

The backend fills an empty database with a year of generated shop history. To regenerate it so the history ends today (e.g. right before a recording):

```sh
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.arguments=--erp.seed.mode=reset
```

The model is set with `ERP_AI_MODEL` (default `qwen3:4b`; e.g. `qwen3:8b`, `qwen3:14b`).

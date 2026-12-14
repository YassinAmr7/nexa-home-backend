# Nexa Home: Smart Home Automation & Energy Management

Design Patterns Projects 2026, Project 1. React + Spring Boot, with 10 GoF patterns implemented by hand.

## Run it

**Backend** (needs JDK 21 or newer; Maven is not needed because the wrapper downloads it):

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
./mvnw test                   # run all tests
```

- API: http://localhost:8080/api/v1 (see [docs/api.md](docs/api.md))
- Swagger UI: http://localhost:8080/swagger-ui.html (log in via `POST /api/v1/auth/login`, then click **Authorize** and paste the token)
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/nexahome`, user `sa`, no password)
- To reset to seed data: stop the app and delete `backend/data/`.

**Frontend**: `cd frontend && npm install && npm run dev` (http://localhost:5173). The React app is still to be set up (M1).

### Seed users (password `password123`)

| User | Email | Role in "Maadi Apartment" |
|---|---|---|
| Omar | omar@nexa.home | OWNER |
| Mona | mona@nexa.home | MEMBER |
| Cleaner | cleaner@nexa.home | GUEST (Kitchen + Living lights, every day 07:00 to 23:59) |

## Patterns

| # | Pattern | Category | Owner | Where |
|---|---|---|---|---|
| 1 | Proxy | Structural | M1 Adam | `proxy/` |
| 2 | Abstract Factory | Creational | M2 Yassin | `factory/` |
| 3 | Adapter | Structural | M2 Yassin | `adapter/` + `vendor/` |
| 4 | State (bonus) | Behavioral | M5 Sorour | `state/` |
| 5 | Composite | Structural | M3 Nejar | `composite/` |
| 6 | Command | Behavioral | M3 Nejar | `command/` |
| 7 | Observer | Behavioral | M4 Basma | `observer/` |
| 8 | Builder (bonus) | Creational | M4 Basma | `builder/` |
| 9 | Strategy | Behavioral | M5 Sorour | `strategy/` |
| 10 | Chain of Responsibility (bonus) | Behavioral | M5 Sorour | `chain/` |

## Team

| Member | Area |
|---|---|
| M1 Adam | Whole frontend + Proxy |
| M2 Yassin | Backend skeleton, accounts, devices + Abstract Factory, Adapter |
| M3 Nejar | Rooms, groups, scenes + Composite, Command |
| M4 Basma | Rules, schedules, monitoring + Observer, Builder |
| M5 Sorour | Alerts, energy, device status + Strategy, CoR, State; docs/UML merge |

## Git workflow

`main` always runs; `dev` is the integration branch. Branch `feature/m<n>-<topic>` from `dev`, and open a PR into `dev` with one review from another member. Commit style: `feat(device): add LumaX adapter`.

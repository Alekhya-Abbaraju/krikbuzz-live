# 🏏 Krikbuzz Live

A real-time cricket match centre with ball-by-ball updates, over predictions, fan chat and AI features.
A built-in simulator keeps a demo match running forever.

**Live demo:** https://YOUR-APP.onrender.com

## Features

- **Live scoreboard:** runs, wickets, overs and run rate, pushed over WebSockets
- **Reconnect replay:** a returning client receives every missed ball, in order
- **Predictions:** pick the runs range for the next over (10 points if right, 3 for a neighbouring range)
- **Fan chat:** 5 messages per 10 seconds, with abuse moderation
- **AI commentary:** each ball is queued for a separate background Gemini request; AI work does not block scoring or live ball delivery
- **Ask the match:** answers calculated from stored balls; unsupported questions are refused
- **Innings summary:** a short recap with three highlights
- **Roles:** FAN and ADMIN, enforced on the server

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Backend | Java 21, Spring Boot, Spring Security (JWT) |
| Database | PostgreSQL |
| Realtime | Native WebSockets, optional Redis pub/sub |
| AI | Google Gemini |

## Run locally

**You need:** Java 21+, Maven, Node.js 22+ and PostgreSQL with a krikbuzz database.

Copy backend/.env.example to backend/.env (or export the variables in your shell) and set:

| Variable | Required | Description |
|---|---|---|
| DB_URL | No | Defaults to jdbc:postgresql://localhost:5432/krikbuzz |
| DB_USERNAME, DB_PASSWORD | Yes | Database login |
| JWT_SECRET | Yes | Base64 value of at least 32 bytes |
| GEMINI_API_KEY | Recommended | Enables Gemini commentary, AI moderation and AI-assisted features; without it, configured fallback behaviour is used |
| GEMINI_MODEL | No | Overrides the default model |
| ADMIN_EMAIL, ADMIN_PASSWORD | No | Bootstraps an admin account on startup; password must be 12–72 characters |
| REDIS_ENABLED | No | Set to true to enable Redis coordination/pub-sub |
| REDIS_URL | No | Redis connection URL, e.g. redis://localhost:6379 |

The Redis variables above match application.yml. Do not use REDIS_HOST or REDIS_PORT.

~~~bash
# Terminal 1
cd backend
mvn spring-boot:run

# Terminal 2
cd frontend
npm install
npm run dev
~~~

Open http://localhost:5173.

## Evaluator accounts and roles

- **Create a FAN account:** open the app and use Sign up, or call POST /api/auth/signup with this JSON:

~~~json
{ "name": "Demo Fan", "email": "fan@example.com", "password": "FanPass123!" }
~~~

Public signup always assigns the FAN role. The signup response includes a JWT and the created user.

- **Configure the ADMIN account:** set ADMIN_EMAIL and ADMIN_PASSWORD in the backend deployment environment (or local environment) before starting the backend. Use a password between 12 and 72 characters. AdminBootstrap creates the account with the ADMIN role on startup and synchronizes its configured password on subsequent starts. If that email already belongs to a non-admin user, startup fails rather than silently elevating the account.

- **Log in:** use the same Sign in form for either account. The server returns a JWT; admin-only actions are checked by backend role authorization.

For a deployed evaluator instance, configure admin credentials in the hosting provider's private environment settings. Share credentials with evaluators only through the submission's private/approved channel if required. Never commit real passwords, JWT secrets, database credentials or Gemini API keys to this repository. Values in .env.example are placeholders, not working logins.

## Tests

~~~bash
cd backend && mvn test
cd frontend && npm test
~~~

GitHub Actions runs both on every push.

## API

| Method | Path | Access |
|---|---|---|
| GET | /api/health | Public |
| POST | /api/auth/signup, /api/auth/login | Public |
| GET | /api/matches, /api/matches/demo | Public |
| GET | /api/matches/demo/balls?since=<seq> | Public |
| GET | /api/matches/demo/leaderboard | Public |
| GET | /api/matches/demo/chat, /api/matches/demo/summary | Public |
| POST | /api/matches/demo/predictions | Signed in |
| POST | /api/matches/demo/chat, /api/matches/demo/ask | Signed in |
| POST | /api/matches/demo/simulate | Admin |
| WebSocket | /ws?matchId=demo&since=<seq> | Public |

Protected routes need the header Authorization: Bearer <token>.

## Deployment

The Dockerfile builds one image that serves the web app, API and WebSocket from the same origin. It needs a PostgreSQL database and the environment variables above. Add GEMINI_API_KEY in the hosting provider's secret/environment settings to enable Gemini-powered features; do not put the key in the frontend or repository. Set ADMIN_EMAIL and ADMIN_PASSWORD there if evaluator admin access is needed.

## Limitations

- Gemini commentary is processed asynchronously, one ball per request. Delivery can be delayed by model latency, rate limits or provider outages; the stored template commentary remains available as a fallback.
- If GEMINI_API_KEY is not configured or Gemini is unavailable, AI commentary and other Gemini-dependent behaviour cannot be guaranteed.
- Redis multi-instance coordination is implemented but has not been load-tested with two live instances.

See ARCHITECTURE.md for design decisions.

## AI usage

## AI Usage

I used Claude as an AI development assistant throughout this project to help implement few backend functionalities, debug issues, and improve documentation. I reviewed and refined the generated code, integrated the components, configured the database and Gemini API, and tested the application locally. I also used AI assistance to understand implementation decisions and improve the overall solution.

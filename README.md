# 🏏 Krikbuzz Live

A real-time cricket match centre with ball-by-ball updates, over predictions, fan chat and AI features.
A built-in simulator keeps a `demo` match running forever.

**Live demo:** https://YOUR-APP.onrender.com

## Features

- **Live scoreboard:** runs, wickets, overs and run rate, pushed over WebSockets
- **Reconnect replay:** a returning client receives every missed ball, in order
- **Predictions:** pick the runs range for the next over (10 points if right, 3 for a neighbouring range)
- **Fan chat:** 5 messages per 10 seconds, with abuse moderation
- **AI commentary:** generated from ball data only, without delaying the live feed
- **Ask the match:** answers calculated from stored balls; unsupported questions are refused
- **Innings summary:** a short recap with three highlights
- **Roles:** `FAN` and `ADMIN`, enforced on the server

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Backend | Java 21, Spring Boot, Spring Security (JWT) |
| Database | PostgreSQL |
| Realtime | Native WebSockets, optional Redis pub/sub |
| AI | Google Gemini |

## Run locally

**You need:** Java 21+, Maven, Node.js 22+ and PostgreSQL with a `krikbuzz` database.

Set these environment variables for the backend:

| Variable | Required | Description |
|---|---|---|
| `DB_URL` | No | Defaults to `jdbc:postgresql://localhost:5432/krikbuzz` |
| `DB_USERNAME`, `DB_PASSWORD` | Yes | Database login |
| `JWT_SECRET` | Yes | Base64 value of at least 32 bytes |
| `GEMINI_API_KEY` | No | Enables AI features |
| `GEMINI_MODEL` | No | Overrides the default model |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | No | Creates an admin (password 12+ characters) |
| `REDIS_ENABLED`, `REDIS_URL` | No | For running several instances |

```bash
# Terminal 1
cd backend
mvn spring-boot:run

# Terminal 2
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

## Tests

```bash
cd backend && mvn test
cd frontend && npm test
```

GitHub Actions runs both on every push.

## API

| Method | Path | Access |
|---|---|---|
| GET | `/api/health` | Public |
| POST | `/api/auth/signup`, `/api/auth/login` | Public |
| GET | `/api/matches`, `/api/matches/demo` | Public |
| GET | `/api/matches/demo/balls?since=<seq>` | Public |
| GET | `/api/matches/demo/leaderboard` | Public |
| GET | `/api/matches/demo/chat`, `/api/matches/demo/summary` | Public |
| POST | `/api/matches/demo/predictions` | Signed in |
| POST | `/api/matches/demo/chat`, `/api/matches/demo/ask` | Signed in |
| POST | `/api/matches/demo/simulate` | Admin |
| WebSocket | `/ws?matchId=demo&since=<seq>` | Public |

Protected routes need the header `Authorization: Bearer <token>`.

## Deployment

The `Dockerfile` builds one image that serves the web app, API and WebSocket from the same origin.
It needs a PostgreSQL database and the environment variables above.

## Limitations

- AI commentary is requested in batches, so it can arrive several seconds after the ball.
- Balls keep a plain template line if nobody is watching or the AI limit is reached.
- Without a Gemini key, moderation uses a word list and Ask relies on keywords.
- Redis scaling has not been tested with two live instances.

See [ARCHITECTURE.md](ARCHITECTURE.md) for design decisions.

## AI usage

An AI assistant (Claude) reviewed the first version and wrote most of the current backend,
the frontend integration and this README. I applied the changes, configured the database and
Gemini key, and ran the app locally.

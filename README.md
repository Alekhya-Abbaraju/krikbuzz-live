# Krikbuzz Live
A live cricket match centre: ball-by-ball feed, predictions, leaderboard, fan chat and "Ask the match".

Stack: React + Vite + Tailwind, Java 21 + Spring Boot, PostgreSQL, native WebSockets, Gemini.

## Run locally
Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 32`) and optionally
`GEMINI_API_KEY`, `GEMINI_MODEL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` (12+ characters).

    cd backend && mvn spring-boot:run
    cd frontend && npm install && npm run dev

Tests: `cd backend && mvn test`

## Deploy
The `Dockerfile` builds one image that serves the web client, API and WebSocket from the same origin.
Use any Docker host that stays awake, with PostgreSQL. `DB_URL` must start with `jdbc:postgresql://`.

## Choices and limits
- A neighbouring bucket earns 3 points.
- Single instance: rate limits and WebSocket clients are held in memory.
- Without a Gemini key, commentary uses templates, moderation uses a word list and Ask uses keywords.

## AI usage
An AI assistant (Claude) reviewed the first version and wrote most of the current backend and web client.
TODO: add what you reviewed, tested and changed.

# Krikbuzz Live

A full-stack live cricket match centre built for the Round 2 project.

## Stack
- Frontend: React, TypeScript, Vite, Tailwind CSS 4
- Backend: Java 21, Spring Boot, Spring Web, Spring Security, Spring Data JPA
- Database: PostgreSQL
- Realtime: Spring WebSocket
- AI: Gemini API (to be integrated)
- Cache/pub-sub: Redis (to be integrated)

## Project structure
- `frontend/` — responsive web client
- `backend/` — Spring Boot API and WebSocket server

## Prerequisites
- Java 21
- Node.js 20+
- npm
- Maven (or use the Maven wrapper after generating it)

## Run the backend
The backend uses Maven. If Maven is installed:

```bash
cd backend
mvn spring-boot:run
```

The health endpoint is:
`http://localhost:8080/api/health`

Expected response:

```json
{"status":"ok"}
```

## Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (usually `http://localhost:5173`).

The frontend reads `VITE_API_BASE_URL`. Copy `.env.example` to `.env` if needed.

## Environment variables
See `.env.example` in each application folder. Never commit real secrets.

## Current scaffold status
- [x] React + TypeScript + Vite starter
- [x] Spring Boot starter
- [x] Health endpoint
- [x] Development CORS configuration
- [ ] Signup/login and server-enforced roles
- [ ] PostgreSQL entities and migrations
- [ ] Ball simulator and sequenced persistence
- [ ] WebSocket live fan-out and reconnect replay
- [ ] Predictions and leaderboard
- [ ] Realtime chat and moderation
- [ ] Grounded AI commentary and Ask the Match
- [ ] Deployment and contract tests

## AI usage log
Record the AI tools used, what they helped generate, and what you reviewed or changed before submission.

## Important
The security configuration in this initial scaffold is intentionally permissive for local development. It is **not production-ready**. Replace it with JWT authentication and server-side role enforcement before deploying the assessed application.

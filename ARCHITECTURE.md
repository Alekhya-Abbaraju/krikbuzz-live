# Krikbuzz Live — Architecture

## Initial architecture

```text
React + TypeScript (Vite)
        |
        | HTTP REST + WebSocket
        v
Spring Boot application
  |       |        |
  |       |        +-- AI integration (asynchronous)
  |       +----------- WebSocket hub
  +------------------- REST controllers/services
        |
        v
PostgreSQL

Redis (planned: pub/sub and shared rate limiting)
Ball simulator (planned: generates the always-live `demo` match)
```

## Design approach
Start with a modular monolith to keep the six-day build manageable. Keep authentication, matches, ball simulation, predictions, chat, AI, and WebSocket delivery in separate packages/modules. The simulator must persist each ball and assign a monotonically increasing sequence number before publishing it.

## Reconnect contract
A client reconnects with its last received sequence number (`since`). The server must replay persisted balls with `seq > since` in ascending order, then safely transition to live events without a replay/live race or missing deliveries.

## Score calculation
Store delivery legality and extras explicitly. Overs count legal deliveries only; wides and no-balls do not increment the legal-ball count. Derive scorecard values from persisted deliveries or maintain a transactionally updated innings aggregate.

## AI safety
AI commentary is generated asynchronously from the current ball data and must never delay ball persistence or WebSocket fan-out. Ask the Match should retrieve facts from stored match data first; the model may phrase those facts but must not invent unavailable statistics.

## Planned data model
- User: id, name, email, password_hash, role
- Match: id, status, teams, current_innings
- Ball: id, match_id, innings, seq, over_number, ball_number, runs, extras, is_legal, wickets, created_at
- Prediction: id, user_id, match_id, innings, over_number, bucket, points
- ChatMessage: id, user_id, match_id, text, moderation_status, created_at

Add migrations/constraints before implementing the corresponding features.

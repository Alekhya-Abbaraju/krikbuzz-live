# Architecture
                  ┌─────────────────────────┐
                  │      React Client       │
                  │   TypeScript + Vite     │
                  └────────────┬────────────┘
                               │
                     REST API + WebSocket
                               │
                  ┌────────────▼────────────┐
                  │      Spring Boot        │
                  │      Backend API        │
                  ├─────────────────────────┤
                  │ Authentication (JWT)    │
                  │ Match & Score Services  │
                  │ Prediction & Leaderboard│
                  │ Fan Chat & AI Services  │
                  └──────┬──────────┬───────┘
                         │          │
              ┌──────────▼───┐  ┌───▼──────────────┐
              │ PostgreSQL   │  │  Gemini API      │
              │              │  │                  │
              │ Matches      │  │ AI Commentary    │
              │ Ball Events  │  │ Chat Moderation  │
              │ Predictions  │  │ Question Routing │
              │ Chat & Stats │  │                  │
              └──────────────┘  └──────────────────┘
                         ▲
                         │
              ┌──────────┴──────────┐
              │  Match Simulator    │
              │  One ball / 2.5 sec │
              │  Continuous loop    │
              └─────────────────────┘

                  Redis
          (Pub/Sub & coordination
             across instances)

## Ball flow
`GameService.bowl()` stores the ball with the next `seq` and its score snapshot, publishes it, scores a
finished over, then queues AI commentary on a separate thread.

## Reconnect
The client connects with `since=<last seq>`. `Hub.join` replays the backlog, then, while publishing is
blocked, sends anything newer and adds the client. Each client ignores a `seq` it has already queued.

## Predictions
Only the next unstarted over is open. `predict()` and `bowl()` share a lock, and a primary key stops
double predictions.

## Grounded AI
Gemini only classifies a question. Java computes every number from stored balls and refuses the rest.
Commentary gets only that ball's facts; lines with numbers not in those facts are discarded.

## Two instances (REDIS_ENABLED=true)
Events go through Redis pub/sub. One instance holds a lease and runs the simulator. Bowling and predictions
share a Redis lock, and the chat limit is kept in Redis. Pub/sub does not store messages, so a client only
recovers a lost one if it reconnects from an earlier seq.

## Innings summary
Java computes the score and three highlights. Gemini writes the prose; output with new numbers is discarded.

## At 100,000 fans
A single instance breaks first: open sockets, memory for per-client queues, and a publish loop over
every client. Next: several instances behind a load balancer with Redis pub/sub, shared rate limits,
a single simulator instance, and cached replay of recent balls.

## Data model

The application uses PostgreSQL for durable user, delivery, prediction, chat and innings-summary data. The demo match is represented by the fixed match identifier `demo`; there is no separate match table in the current implementation.

### Tables and keys

| Table | Primary key | Important fields and purpose |
|---|---|---|
| `app_users` | `id` | `name`, unique `email`, password hash, `role`, `created_at`. Stores FAN and ADMIN accounts. |
| `kb_ball` | `(match_id, seq)` | Innings/over/ball sequence, batter, bowler, runs, extras, wicket, score snapshot, target and commentary. Indexed by `(match_id, innings, over_no)`. |
| `kb_prediction` | `(user_id, match_id, innings, over_no)` | One prediction per user for a match innings/over; stores the selected runs bucket and awarded points. |
| `kb_chat` | `id` | Match, sender user ID, display name and message text. |
| `kb_summary` | `(match_id, innings)` | AI-assisted innings summary and three computed highlights. |

### Relationships

- One user can create many predictions; each prediction is associated with one user and one match innings/over.
- One user can send many chat messages; each chat row records its sender's user ID.
- One match has many ball records, ordered by `seq`, and may have one summary per innings.
- Predictions and chat messages are scoped by `match_id`; the current demo uses the fixed ID `demo`.
- The current SQL schema uses logical user references in `kb_prediction.user_id` and `kb_chat.user_id`; it does not declare database-level foreign-key constraints for those columns.

The JPA-managed `app_users` table is defined by the `AppUser` entity. The `kb_*` tables are created by `schema.sql` and accessed with JDBC.

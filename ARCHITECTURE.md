# Architecture
    React client --REST + WebSocket--> Spring Boot --> PostgreSQL
                                        |-- simulator (one ball every 2.5 s, loops forever)
                                        `-- Gemini (commentary, moderation, question routing)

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

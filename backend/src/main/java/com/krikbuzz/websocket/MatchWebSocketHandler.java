
package com.krikbuzz.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.dto.LiveBallEvent;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.InningsRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final BallRepository ballRepository;
    private final InningsRepository inningsRepository;

    private final Map<Long, Set<WebSocketSession>> matchSessions =
            new ConcurrentHashMap<>();

    public MatchWebSocketHandler(
            ObjectMapper objectMapper,
            BallRepository ballRepository,
            InningsRepository inningsRepository
    ) {
        this.objectMapper = objectMapper;
        this.ballRepository = ballRepository;
        this.inningsRepository = inningsRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        URI uri = session.getUri();

        if (uri == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        Map<String, String> params = parseQuery(uri.getQuery());

        try {
            Long matchId = Long.parseLong(params.get("matchId"));
            int since = Integer.parseInt(params.getOrDefault("since", "0"));

            if (matchId <= 0 || since < 0) {
                session.close(CloseStatus.BAD_DATA);
                return;
            }

            session.getAttributes().put("matchId", matchId);

            matchSessions
                    .computeIfAbsent(matchId, id -> ConcurrentHashMap.newKeySet())
                    .add(session);

            session.sendMessage(new TextMessage(
                    objectMapper.writeValueAsString(
                            Map.of(
                                    "type", "CONNECTED",
                                    "matchId", matchId,
                                    "since", since
                            )
                    )
            ));

            replayBalls(session, matchId, since);

        } catch (NumberFormatException | NullPointerException exception) {
            session.close(CloseStatus.BAD_DATA);
        }
    }

    private void replayBalls(
            WebSocketSession session,
            Long matchId,
            int since
    ) throws Exception {

        List<Innings> inningsList =
                inningsRepository.findByMatchId(matchId);

        inningsList.sort(
                Comparator.comparing(Innings::getInningsNumber)
        );

        for (Innings innings : inningsList) {

            List<Ball> balls =
                    ballRepository.findByInningsIdOrderBySequenceNumberAsc(
                            innings.getId()
                    );

            int totalRuns = 0;
            int wickets = 0;
            int legalBalls = 0;

            for (Ball ball : balls) {

                totalRuns += ball.getRuns() + ball.getExtraRuns();

                if (Boolean.TRUE.equals(ball.getWicket())) {
                    wickets++;
                }

                if (Boolean.TRUE.equals(ball.getLegalDelivery())) {
                    legalBalls++;
                }

                if (ball.getSequenceNumber() > since) {

                    int completedOvers = legalBalls / 6;
                    int ballsInCurrentOver = legalBalls % 6;

                    String overs =
                            completedOvers + "." + ballsInCurrentOver;

                    double runRate = legalBalls == 0
                            ? 0.0
                            : (totalRuns * 6.0) / legalBalls;

                    LiveBallEvent event = new LiveBallEvent(
                            "BALL_REPLAY",
                            matchId,
                            innings.getId(),
                            ball.getSequenceNumber(),
                            ball.getBatter(),
                            ball.getBowler(),
                            ball.getRuns(),
                            ball.getExtraRuns(),
                            ball.getExtraType(),
                            ball.getWicket(),
                            ball.getWicketType(),
                            ball.getDismissedBatter(),
                            ball.getLegalDelivery(),
                            ball.getCommentary(),
                            totalRuns,
                            wickets,
                            legalBalls,
                            overs,
                            Math.round(runRate * 100.0) / 100.0
                    );

                    sendEvent(session, event);
                }
            }
        }
    }

    public void broadcast(Long matchId, LiveBallEvent event) {

        Set<WebSocketSession> sessions = matchSessions.get(matchId);

        if (sessions == null) {
            return;
        }

        for (WebSocketSession session : sessions) {

            if (session.isOpen()) {
                try {
                    sendEvent(session, event);
                } catch (Exception exception) {
                    try {
                        session.close();
                    } catch (Exception ignored) {
                        // Session is already unavailable.
                    }

                    sessions.remove(session);
                }
            }
        }
    }

    private void sendEvent(
            WebSocketSession session,
            LiveBallEvent event
    ) throws Exception {

        String json = objectMapper.writeValueAsString(event);

        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(json));
            }
        }
    }

    private Map<String, String> parseQuery(String query) {

        Map<String, String> params = new ConcurrentHashMap<>();

        if (query == null || query.isBlank()) {
            return params;
        }

        for (String pair : query.split("&")) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                params.put(parts[0], parts[1]);
            }
        }

        return params;
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {

        Object matchIdValue = session.getAttributes().get("matchId");

        if (matchIdValue instanceof Long matchId) {

            Set<WebSocketSession> sessions = matchSessions.get(matchId);

            if (sessions != null) {
                sessions.remove(session);

                if (sessions.isEmpty()) {
                    matchSessions.remove(matchId, sessions);
                }
            }
        }
    }
}

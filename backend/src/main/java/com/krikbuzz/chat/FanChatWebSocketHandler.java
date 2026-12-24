package com.krikbuzz.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.chat.dto.ChatMessageResponse;
import com.krikbuzz.entity.AppUser;
import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.entity.UserRole;
import com.krikbuzz.repository.AppUserRepository;
import com.krikbuzz.repository.ChatMessageRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.AppUserDetailsService;
import com.krikbuzz.service.JwtService;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class FanChatWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;
    private final AppUserRepository userRepository;
    private final MatchRepository matchRepository;
    private final ChatMessageRepository chatRepository;

    private final ConcurrentHashMap<Long, Set<WebSocketSession>> rooms =
            new ConcurrentHashMap<>();

    public FanChatWebSocketHandler(
            ObjectMapper objectMapper,
            JwtService jwtService,
            AppUserDetailsService userDetailsService,
            AppUserRepository userRepository,
            MatchRepository matchRepository,
            ChatMessageRepository chatRepository
    ) {
        this.objectMapper = objectMapper;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.chatRepository = chatRepository;
    }

    @Override
    protected void handleTextMessage(
            WebSocketSession session,
            TextMessage message
    ) throws Exception {

        try {
            JsonNode payload = objectMapper.readTree(message.getPayload());

            String type = payload.path("type").asText("");

            // First message must authenticate the connection.
            if (!Boolean.TRUE.equals(session.getAttributes().get("authenticated"))) {

                if (!"AUTH".equals(type)) {
                    closeSession(session, "Authentication required");
                    return;
                }

                authenticateSession(session, payload);
                return;
            }

            if ("CHAT".equals(type)) {
                handleChatMessage(session, payload);
            } else {
                sendError(session, "Unsupported message type");
            }

        } catch (Exception exception) {
            if (session.isOpen()) {
                sendError(session, "Invalid chat request");
            }
        }
    }

    private void authenticateSession(
            WebSocketSession session,
            JsonNode payload
    ) throws Exception {

        String token = payload.path("token").asText("");
        long matchId = payload.path("matchId").asLong(-1);

        if (token.isBlank() || matchId <= 0) {
            closeSession(session, "Invalid authentication request");
            return;
        }

        String email = jwtService.extractUsername(token);

        var userDetails = userDetailsService.loadUserByUsername(email);

        if (!jwtService.isTokenValid(token, userDetails)) {
            closeSession(session, "Invalid or expired token");
            return;
        }

        AppUser user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != UserRole.FAN) {
            closeSession(session, "Only FAN accounts can use match chat");
            return;
        }

        if (!matchRepository.existsById(matchId)) {
            closeSession(session, "Match not found");
            return;
        }

        session.getAttributes().put("authenticated", true);
        session.getAttributes().put("userId", user.getId());
        session.getAttributes().put("email", user.getEmail());
        session.getAttributes().put("matchId", matchId);

        rooms.computeIfAbsent(matchId, id -> ConcurrentHashMap.newKeySet())
                .add(session);

        sendJson(session, objectMapper.createObjectNode()
                .put("type", "AUTHENTICATED")
                .put("matchId", matchId));

        sendHistory(session, matchId);
    }

    private void sendHistory(
            WebSocketSession session,
            Long matchId
    ) throws Exception {

        List<ChatMessage> messages =
                chatRepository.findTop50ByMatchIdOrderByCreatedAtDesc(matchId);

        List<ChatMessageResponse> history = new ArrayList<>();

        for (int i = messages.size() - 1; i >= 0; i--) {
            history.add(ChatMessageResponse.from(messages.get(i)));
        }

        var response = objectMapper.createObjectNode();
        response.put("type", "HISTORY");
        response.set("messages", objectMapper.valueToTree(history));

        sendJson(session, response);
    }

    private void handleChatMessage(
            WebSocketSession session,
            JsonNode payload
    ) throws Exception {

        String content = payload.path("content").asText("").trim();

        if (content.isBlank()) {
            sendError(session, "Message cannot be empty");
            return;
        }

        if (content.length() > 500) {
            sendError(session, "Message cannot exceed 500 characters");
            return;
        }

        // Sender details are taken from the authenticated session.
        Long senderId = (Long) session.getAttributes().get("userId");
        String email = (String) session.getAttributes().get("email");
        Long matchId = (Long) session.getAttributes().get("matchId");

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setMatchId(matchId);
        chatMessage.setSenderId(senderId);
        chatMessage.setSenderEmail(email);
        chatMessage.setContent(content);

        ChatMessage saved = chatRepository.save(chatMessage);

        var response = objectMapper.createObjectNode();
        response.put("type", "MESSAGE");
        response.set(
                "message",
                objectMapper.valueToTree(ChatMessageResponse.from(saved))
        );

        broadcast(matchId, response);
    }

    private void broadcast(
            Long matchId,
            JsonNode payload
    ) throws Exception {

        Set<WebSocketSession> sessions = rooms.get(matchId);

        if (sessions == null) {
            return;
        }

        String json = objectMapper.writeValueAsString(payload);

        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    synchronized (session) {
                        session.sendMessage(new TextMessage(json));
                    }
                } catch (Exception exception) {
                    removeSession(session);
                }
            }
        }
    }

    private void sendJson(
            WebSocketSession session,
            JsonNode payload
    ) throws Exception {

        if (session.isOpen()) {
            synchronized (session) {
                session.sendMessage(
                        new TextMessage(objectMapper.writeValueAsString(payload))
                );
            }
        }
    }

    private void sendError(
            WebSocketSession session,
            String error
    ) throws Exception {

        var response = objectMapper.createObjectNode();
        response.put("type", "ERROR");
        response.put("message", error);

        sendJson(session, response);
    }

    private void closeSession(
            WebSocketSession session,
            String reason
    ) throws Exception {

        if (session.isOpen()) {
            session.close(
                    new CloseStatus(CloseStatus.POLICY_VIOLATION.getCode(), reason)
            );
        }
    }

    private void removeSession(WebSocketSession session) {

        Object matchValue = session.getAttributes().get("matchId");

        if (!(matchValue instanceof Long matchId)) {
            return;
        }

        Set<WebSocketSession> sessions = rooms.get(matchId);

        if (sessions != null) {
            sessions.remove(session);

            if (sessions.isEmpty()) {
                rooms.remove(matchId, sessions);
            }
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {
        removeSession(session);
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception
    ) throws Exception {

        removeSession(session);

        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        System.out.println("FAN CHAT CONNECTED: " + session.getId());
    }
}
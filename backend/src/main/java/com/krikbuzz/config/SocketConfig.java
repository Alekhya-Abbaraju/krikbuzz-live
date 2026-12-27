package com.krikbuzz.config;

import com.krikbuzz.live.GameService;
import com.krikbuzz.live.Hub;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Configuration
@EnableWebSocket
public class SocketConfig implements WebSocketConfigurer {
    private final Hub hub;
    private final GameService game;

    public SocketConfig(Hub hub, GameService game) {
        this.hub = hub;
        this.game = game;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new TextWebSocketHandler() {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                var params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
                String since = params.getFirst("since");
                if (!GameService.MATCH.equals(params.getFirst("matchId")) || (since != null && !since.matches("\\d{1,18}"))) {
                    session.close(CloseStatus.BAD_DATA);
                    return;
                }
                hub.join(session, since == null ? game.lastSeq() : Long.parseLong(since), game::messagesAfter);
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
                hub.leave(session);
            }
        }, "/ws").setAllowedOriginPatterns("*"); // the feed is public and read-only
    }
}

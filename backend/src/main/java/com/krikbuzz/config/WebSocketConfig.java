
package com.krikbuzz.config;

import com.krikbuzz.websocket.MatchWebSocketHandler;
import com.krikbuzz.chat.FanChatWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchWebSocketHandler matchWebSocketHandler;
    private final FanChatWebSocketHandler fanChatWebSocketHandler;

    public WebSocketConfig(
            MatchWebSocketHandler matchWebSocketHandler,
            FanChatWebSocketHandler fanChatWebSocketHandler
    ) {
        this.matchWebSocketHandler = matchWebSocketHandler;
        this.fanChatWebSocketHandler = fanChatWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(matchWebSocketHandler, "/ws")
                .setAllowedOrigins("http://localhost:5173", "http://127.0.0.1:5173");
        registry.addHandler(fanChatWebSocketHandler, "/ws/chat")
                .setAllowedOrigins("http://localhost:5173", "http://127.0.0.1:5173");
    }
}

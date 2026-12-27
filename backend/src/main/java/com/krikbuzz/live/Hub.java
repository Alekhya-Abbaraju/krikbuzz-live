package com.krikbuzz.live;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.LongFunction;

/** WebSocket fan-out. Each client has its own queue and writer, so a slow phone delays nobody else. */
@Component
public class Hub {
    private final ObjectMapper mapper;
    private final Map<String, Client> clients = new ConcurrentHashMap<>();

    public Hub(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    private static final class Client {
        final LinkedBlockingQueue<String> queue = new LinkedBlockingQueue<>();
        long lastSeq;
        Thread writer;

        synchronized void offer(long seq, String json) {
            if (seq > 0) { // balls are never sent twice or out of order
                if (seq <= lastSeq) return;
                lastSeq = seq;
            }
            queue.add(json);
        }
    }

    public void join(WebSocketSession session, long since, LongFunction<List<Map<String, Object>>> ballsAfter) {
        Client client = new Client();
        client.lastSeq = since;
        client.writer = Thread.ofVirtual().start(() -> {
            try {
                while (session.isOpen()) session.sendMessage(new TextMessage(client.queue.take()));
            } catch (Exception e) {
                leave(session);
            }
        });
        // 1. replay most of the backlog without blocking live traffic
        ballsAfter.apply(since).forEach(b -> client.offer((long) b.get("seq"), json(b)));
        // 2. while publish() is blocked, send what arrived meanwhile, then go live
        synchronized (this) {
            ballsAfter.apply(client.lastSeq).forEach(b -> client.offer((long) b.get("seq"), json(b)));
            clients.put(session.getId(), client);
        }
    }

    public synchronized void publish(long seq, Object message) {
        String json = json(message);
        clients.values().forEach(c -> c.offer(seq, json));
    }

    public void leave(WebSocketSession session) {
        Client client = clients.remove(session.getId());
        if (client != null) client.writer.interrupt();
    }

    private String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}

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

    private final Cluster cluster;

    public Hub(ObjectMapper mapper, Cluster cluster) {
        this.mapper = mapper;
        this.cluster = cluster;
        if (cluster.enabled()) {
            cluster.subscribe(event -> {
                int split = event.indexOf('\n');
                deliver(Long.parseLong(event.substring(0, split)), event.substring(split + 1));
            });
        }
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

    /** With Redis, every instance (this one too) receives the event and serves its own clients. */
    public void publish(long seq, Object message) {
        if (cluster.enabled()) cluster.publish(seq + "\n" + json(message));
        else deliver(seq, json(message));
    }

    private synchronized void deliver(long seq, String json) {
        clients.values().forEach(c -> c.offer(seq, json));
    }

    public boolean hasClients() {
        return !clients.isEmpty();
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

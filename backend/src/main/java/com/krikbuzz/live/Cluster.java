package com.krikbuzz.live;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Everything that must be shared between instances. With REDIS_ENABLED=false it is never called into Redis. */
@Component
public class Cluster {
    private static final String CHANNEL = "kb:events";
    private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>(
            "if redis.call('get',KEYS[1])==ARGV[1] then return redis.call('del',KEYS[1]) end return 0", Long.class);
    // sliding window: drop entries older than 10 s, allow if fewer than 5 remain
    private static final DefaultRedisScript<Long> LIMIT = new DefaultRedisScript<>(
            "redis.call('zremrangebyscore',KEYS[1],0,ARGV[1]-10000) "
                    + "if redis.call('zcard',KEYS[1])>=5 then return 0 end "
                    + "redis.call('zadd',KEYS[1],ARGV[1],ARGV[2]) redis.call('pexpire',KEYS[1],10000) return 1", Long.class);

    private final boolean enabled;
    private final StringRedisTemplate redis;
    private final RedisConnectionFactory factory;
    private final String id = UUID.randomUUID().toString();

    public Cluster(@Value("${app.redis:false}") boolean enabled, StringRedisTemplate redis, RedisConnectionFactory factory) {
        this.enabled = enabled;
        this.redis = redis;
        this.factory = factory;
    }

    public boolean enabled() {
        return enabled;
    }

    public void subscribe(Consumer<String> listener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.setTaskExecutor(new SyncTaskExecutor()); // deliver in the order Redis sends
        container.addMessageListener((message, pattern) ->
                listener.accept(new String(message.getBody(), StandardCharsets.UTF_8)), new ChannelTopic(CHANNEL));
        container.afterPropertiesSet();
        container.start();
    }

    public void publish(String message) {
        redis.convertAndSend(CHANNEL, message);
    }

    /** Only one instance runs the simulator; if it dies another takes over within 6 seconds. */
    public boolean isLeader() {
        if (!enabled) return true;
        Duration lease = Duration.ofSeconds(6);
        if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent("kb:leader", id, lease))) return true;
        if (!id.equals(redis.opsForValue().get("kb:leader"))) return false;
        redis.expire("kb:leader", lease);
        return true;
    }

    /** A lock across instances, so an over cannot start while a prediction is being accepted. */
    public <T> T locked(Supplier<T> work) {
        if (!enabled) return work.get();
        String token = UUID.randomUUID().toString();
        long deadline = System.currentTimeMillis() + 5000;
        while (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent("kb:lock", token, Duration.ofSeconds(10)))) {
            if (System.currentTimeMillis() > deadline) throw new IllegalStateException("Server busy, try again");
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        try {
            return work.get();
        } finally {
            redis.execute(UNLOCK, List.of("kb:lock"), token);
        }
    }

    public boolean allowChat(long userId) {
        Long ok = redis.execute(LIMIT, List.of("kb:chat:" + userId),
                String.valueOf(System.currentTimeMillis()), UUID.randomUUID().toString());
        return Long.valueOf(1).equals(ok);
    }
}

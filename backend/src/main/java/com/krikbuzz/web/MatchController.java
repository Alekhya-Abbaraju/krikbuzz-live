package com.krikbuzz.web;

import com.krikbuzz.ai.AskService;
import com.krikbuzz.ai.Moderator;
import com.krikbuzz.entity.AppUser;
import com.krikbuzz.live.Cluster;
import com.krikbuzz.live.GameService;
import com.krikbuzz.live.Hub;
import com.krikbuzz.repository.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api")
public class MatchController {
    public record Prediction(@NotNull Integer innings, @NotNull Integer over, @NotBlank String bucket) {}
    public record Chat(@NotBlank @Size(max = 500) String text) {}
    public record Question(@NotBlank @Size(max = 300) String question) {}

    private final GameService game;
    private final AskService askService;
    private final Moderator moderator;
    private final Hub hub;
    private final JdbcTemplate jdbc;
    private final AppUserRepository users;
    private final Cluster cluster;
    private final Map<Long, Deque<Long>> sent = new ConcurrentHashMap<>();

    public MatchController(GameService game, AskService askService, Moderator moderator, Hub hub,
                           JdbcTemplate jdbc, AppUserRepository users, Cluster cluster) {
        this.cluster = cluster;
        this.game = game;
        this.askService = askService;
        this.moderator = moderator;
        this.hub = hub;
        this.jdbc = jdbc;
        this.users = users;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/matches")
    public List<Map<String, Object>> matches() {
        return List.of(match(GameService.MATCH));
    }

    @GetMapping("/matches/{id}")
    public Map<String, Object> match(@PathVariable String id) {
        check(id);
        return Map.of("id", id, "team1", GameService.TEAMS[0], "team2", GameService.TEAMS[1],
                "status", "LIVE", "lastSeq", game.lastSeq(), "openOver", game.openOver());
    }

    @GetMapping("/matches/{id}/balls")
    public Map<String, Object> balls(@PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        check(id);
        return Map.of("balls", game.messagesAfter(since));
    }

    @PostMapping("/matches/{id}/simulate") // ADMIN only, see SecurityConfig
    public Map<String, Object> simulate(@PathVariable String id) {
        check(id);
        return game.bowl();
    }

    @PostMapping("/matches/{id}/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public Prediction predict(@PathVariable String id, @Valid @RequestBody Prediction p, Authentication auth) {
        check(id);
        game.predict(user(auth).getId(), p.innings(), p.over(), p.bucket());
        return p;
    }

    @GetMapping("/matches/{id}/leaderboard")
    public List<Map<String, Object>> leaderboard(@PathVariable String id) {
        check(id);
        return game.leaderboard();
    }

    @GetMapping("/matches/{id}/summary")
    public Map<String, Object> summary(@PathVariable String id) {
        check(id);
        return game.latestSummary();
    }

    @GetMapping("/matches/{id}/chat")
    public List<Map<String, Object>> chatHistory(@PathVariable String id) {
        check(id);
        List<Map<String, Object>> latest = new ArrayList<>(jdbc.query(
                "select id,name,message from kb_chat where match_id=? order by id desc limit 50",
                (rs, i) -> Map.<String, Object>of("id", rs.getLong("id"), "name", rs.getString("name"),
                        "text", rs.getString("message")), id));
        Collections.reverse(latest);
        return latest;
    }

    @PostMapping("/matches/{id}/chat")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> chat(@PathVariable String id, @Valid @RequestBody Chat chat, Authentication auth) {
        check(id);
        AppUser user = user(auth);
        limit(user.getId());
        if (moderator.isAbusive(chat.text())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Message blocked by moderation");
        }
        String name = user.getName() == null ? "Fan" : user.getName();
        jdbc.update("insert into kb_chat(match_id,user_id,name,message) values (?,?,?,?)",
                id, user.getId(), name, chat.text());
        Long messageId = jdbc.queryForObject("select max(id) from kb_chat where user_id=?", Long.class, user.getId());
        Map<String, Object> message = Map.of("type", "chat", "id", messageId, "name", name, "text", chat.text());
        hub.publish(0, message);
        return message;
    }

    @PostMapping("/matches/{id}/ask")
    public Map<String, String> ask(@PathVariable String id, @Valid @RequestBody Question q) {
        check(id);
        return Map.of("answer", askService.answer(q.question()));
    }

    /** Sliding window: 5 messages per 10 seconds per user (in Redis when there are several instances). */
    private void limit(long userId) {
        if (cluster.enabled()) {
            if (!cluster.allowChat(userId)) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: 5 messages per 10 seconds");
            }
            return;
        }
        Deque<Long> times = sent.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (times) {
            long now = System.currentTimeMillis();
            while (!times.isEmpty() && now - times.peekFirst() >= 10_000) times.pollFirst();
            if (times.size() >= 5) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: 5 messages per 10 seconds");
            }
            times.addLast(now);
        }
    }

    private AppUser user(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private static void check(String id) {
        if (!GameService.MATCH.equals(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown match");
        }
    }
}

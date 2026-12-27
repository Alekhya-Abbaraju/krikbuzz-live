package com.krikbuzz.live;

import com.krikbuzz.ai.Llm;
import com.krikbuzz.live.Rules.Delivery;
import com.krikbuzz.live.Rules.State;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** The always-live "demo" match: simulator, ball storage and predictions. */
@Service
public class GameService implements ApplicationRunner {
    public static final String MATCH = "demo";
    public static final String[] TEAMS = {"Hyderabad Hawks", "Mumbai Mariners"};
    private static final String[][] SQUADS = {
            {"A. Rao", "K. Mehta", "S. Iyer", "R. Khan", "V. Nair", "D. Singh", "P. Das", "M. Ali", "J. Reddy", "T. Bose", "N. Jain"},
            {"R. Sharma", "I. Gill", "H. Patel", "Y. Verma", "L. Pillai", "C. Shetty", "B. Kulkarni", "F. Sheikh", "G. Menon", "O. Dutta", "U. Saxena"}};
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private final JdbcTemplate jdbc;
    private final Hub hub;
    private final Llm llm;
    private final boolean auto;
    private volatile boolean ready; // true once stored balls are loaded
    private final Cluster cluster;
    private final ExecutorService summariser = Executors.newSingleThreadExecutor();
    private final Random random = new Random();
    // AI commentary is requested in batches to stay within the model's rate limit
    private final Queue<String[]> pending = new ConcurrentLinkedQueue<>();
    private ScheduledExecutorService writer;

    private State state = State.start(1, null);
    private long seq;
    private int lastOver; // over of the latest ball in this innings, 0 before the first

    public GameService(JdbcTemplate jdbc, Hub hub, Llm llm, Cluster cluster,
                       @Value("${sim.enabled:true}") boolean auto) {
        this.cluster = cluster;
        this.jdbc = jdbc;
        this.hub = hub;
        this.llm = llm;
        this.auto = auto;
    }

    /** After a restart, rebuild the current innings from stored balls. */
    @Override
    public synchronized void run(ApplicationArguments args) {
        load();
        ready = true;
    }

    /** Another instance may have bowled, so re-read the state from the database. */
    private void sync() {
        if (cluster.enabled()) load();
    }

    private void load() {
        lastOver = 0;
        seq = lastSeq();
        if (seq == 0) return;
        int innings = jdbc.queryForObject("select max(innings) from kb_ball where match_id=?", Integer.class, MATCH);
        state = State.start(innings, targetFor(innings));
        jdbc.query("select * from kb_ball where match_id=? and innings=? order by seq", rs -> {
            state = state.apply(new Delivery(rs.getInt("runs"), rs.getInt("extras"),
                    rs.getString("extra_type"), rs.getBoolean("wicket")));
            lastOver = rs.getInt("over_no");
        }, MATCH, innings);
    }

    /** Even innings chase the previous one. */
    private Integer targetFor(int innings) {
        if (innings % 2 == 1) return null;
        return jdbc.queryForObject("select coalesce(sum(runs+extras),0)+1 from kb_ball where match_id=? and innings=?",
                Integer.class, MATCH, innings - 1);
    }

    @Scheduled(fixedDelayString = "${sim.delay-ms:2500}")
    public void tick() {
        if (auto && ready && cluster.isLeader()) bowl();
    }

    public synchronized Map<String, Object> bowl() {
        return cluster.locked(() -> {
            sync();
            return bowlNext();
        });
    }

    private Map<String, Object> bowlNext() {
        if (state.complete()) {
            int next = state.innings() + 1;
            state = State.start(next, targetFor(next));
            lastOver = 0;
        }
        State before = state;
        int over = before.legalBalls() / 6 + 1;
        int ball = before.legalBalls() % 6 + 1;
        int batting = (before.innings() - 1) % 2;
        String batter = SQUADS[batting][before.striker()];
        String bowler = SQUADS[1 - batting][10 - (over - 1) % 5];
        Delivery d = randomDelivery();
        State after = before.apply(d);

        jdbc.update("insert into kb_ball(match_id,seq,innings,over_no,ball_no,batter,bowler,runs,extras,extra_type,"
                        + "wicket,total,wickets,legal_balls,target,commentary) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                MATCH, seq + 1, before.innings(), over, ball, batter, bowler, d.runs(), d.extras(), d.extraType(),
                d.wicket(), after.runs(), after.wickets(), after.legalBalls(), after.target(),
                template(batter, bowler, d));
        seq++;
        state = after;
        lastOver = over;

        Map<String, Object> message = messagesAfter(seq - 1).get(0);
        hub.publish(seq, message);
        if ((d.legal() && after.legalBalls() % 6 == 0) || after.complete()) score(after.innings(), over);
        comment(seq, batter, bowler, d);
        if (after.complete()) {
            int finished = after.innings();
            summariser.execute(() -> summarise(finished));
        }
        return message;
    }

    private Delivery randomDelivery() {
        int r = random.nextInt(100);
        if (r < 4) return new Delivery(0, 1, "WIDE", false);
        if (r < 6) return new Delivery(random.nextInt(3), 1, "NO_BALL", false);
        if (r < 8) return new Delivery(0, 1, "LEG_BYE", false);
        if (r < 14) return new Delivery(0, 0, null, true);
        int[] runs = {0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 3, 4, 4, 6};
        return new Delivery(runs[random.nextInt(runs.length)], 0, null, false);
    }

    private static String template(String batter, String bowler, Delivery d) {
        String result = d.wicket() ? "OUT!" : d.extraType() != null
                ? d.extraType().replace('_', ' ').toLowerCase()
                : d.runs() == 4 ? "FOUR!" : d.runs() == 6 ? "SIX!" : d.runs() == 0 ? "no run" : d.runs() + " run(s)";
        return bowler + " to " + batter + ", " + result;
    }

    /** Queues the ball. The template line has already gone out; the AI line replaces it later. */
    private void comment(long ballSeq, String batter, String bowler, Delivery d) {
        // Keep the live feed independent from Gemini. If AI is configured, queue every ball.
        if (!llm.enabled()) return;
        pending.add(new String[]{String.valueOf(ballSeq), "bowler=" + bowler + "; batter=" + batter
                + "; runs off bat=" + d.runs() + "; extra runs=" + d.extras()
                + "; extra type=" + d.extraType() + "; wicket=" + d.wicket()});
        if (writer == null) {
            writer = Executors.newSingleThreadScheduledExecutor();
            writer.scheduleWithFixedDelay(this::writeCommentary, 0, 1, TimeUnit.SECONDS);
        }
    }

    /** Process one queued ball per request; never discard work because nobody is watching. */
    private void writeCommentary() {
        if (!llm.enabled()) return;
        String[] ball = pending.poll();
        if (ball == null) return;
        Map<String, String> factsById = Map.of(ball[0], ball[1]);
        String data = ball[0] + "|" + ball[1];
        try {
            var reply = llm.ask("Write one short cricket commentary line for this ball using only its facts. "
                    + "Reply in the exact format id|commentary. Do not mention scores, totals or other numbers. "
                    + "Do not say how a batter got out or describe shots or fielders.", data);
            boolean saved = reply.map(line -> line.lines().anyMatch(row -> save(row, factsById))).orElse(false);
            if (!saved) pending.add(ball); // retry on transient API errors or unusable model output
        } catch (Exception e) {
            pending.add(ball);
            System.out.println("Commentary failed; queued ball will be retried: " + e);
        }
    }

    private boolean save(String row, Map<String, String> factsById) {
        int bar = row.indexOf('|');
        if (bar < 0) return false;
        String id = row.substring(0, bar).trim();
        String text = row.substring(bar + 1).trim();
        String facts = factsById.get(id); // unknown or repeated ids are ignored
        if (facts == null || text.isEmpty() || text.length() > 250
                || !NUMBER.matcher(text).results().allMatch(m -> facts.contains(m.group()))) return false;
        long ballSeq = Long.parseLong(id);
        jdbc.update("update kb_ball set commentary=? where match_id=? and seq=?", text, MATCH, ballSeq);
        hub.publish(0, Map.of("type", "commentary", "seq", ballSeq, "text", text));
        return true;
    }

    public long lastSeq() {
        return jdbc.queryForObject("select coalesce(max(seq),0) from kb_ball where match_id=?", Long.class, MATCH);
    }

    public List<Map<String, Object>> messagesAfter(long since) {
        return jdbc.query("select * from kb_ball where match_id=? and seq>? order by seq",
                (rs, i) -> toMessage(rs), MATCH, since);
    }

    private Map<String, Object> toMessage(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "ball");
        m.put("seq", rs.getLong("seq"));
        m.put("matchId", MATCH);
        m.put("innings", rs.getInt("innings"));
        m.put("over", rs.getInt("over_no"));
        m.put("ball", rs.getInt("ball_no"));
        m.put("batter", rs.getString("batter"));
        m.put("bowler", rs.getString("bowler"));
        m.put("runs", rs.getInt("runs"));
        m.put("extraRuns", rs.getInt("extras"));
        m.put("extraType", rs.getString("extra_type"));
        m.put("wicket", rs.getBoolean("wicket"));
        m.put("commentary", rs.getString("commentary"));
        int total = rs.getInt("total"), legal = rs.getInt("legal_balls");
        Map<String, Object> score = new LinkedHashMap<>();
        score.put("battingTeam", TEAMS[(rs.getInt("innings") - 1) % 2]);
        score.put("runs", total);
        score.put("wickets", rs.getInt("wickets"));
        score.put("overs", Rules.overs(legal));
        score.put("runRate", Rules.runRate(total, legal));
        score.put("target", rs.getObject("target"));
        m.put("score", score);
        return m;
    }

    /** The only over open for predictions: the next one that has not started. */
    public synchronized Map<String, Integer> openOver() {
        sync();
        return nextOver();
    }

    private Map<String, Integer> nextOver() {
        if (state.complete() || lastOver >= Rules.MAX_OVERS) {
            return Map.of("innings", state.innings() + 1, "over", 1);
        }
        return Map.of("innings", state.innings(), "over", lastOver + 1);
    }

    /** synchronized with bowl(), so an over cannot start between the check and the insert. */
    public synchronized void predict(long userId, int innings, int over, String bucket) {
        cluster.locked(() -> {
            sync();
            accept(userId, innings, over, bucket);
            return null;
        });
    }

    private void accept(long userId, int innings, int over, String bucket) {
        if (!Rules.BUCKETS.contains(bucket)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bucket must be 0-5, 6-10 or 11+");
        }
        Map<String, Integer> open = nextOver();
        if (innings != open.get("innings") || over != open.get("over")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Predictions are closed for that over");
        }
        try {
            jdbc.update("insert into kb_prediction(user_id,match_id,innings,over_no,bucket) values (?,?,?,?,?)",
                    userId, MATCH, innings, over, bucket);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already predicted this over");
        }
    }

    private void score(int innings, int over) {
        int runs = jdbc.queryForObject(
                "select coalesce(sum(runs+extras),0) from kb_ball where match_id=? and innings=? and over_no=?",
                Integer.class, MATCH, innings, over);
        for (String bucket : Rules.BUCKETS) {
            jdbc.update("update kb_prediction set points=? where match_id=? and innings=? and over_no=? and bucket=?",
                    Rules.points(bucket, runs), MATCH, innings, over, bucket);
        }
    }

    public List<Map<String, Object>> leaderboard() {
        return jdbc.query(
                "select coalesce(u.name,'Fan') as name, sum(p.points) as points from kb_prediction p "
                        + "join app_users u on u.id=p.user_id where p.match_id=? and p.points is not null "
                        + "group by u.id, u.name order by points desc, u.id limit 20",
                (rs, i) -> Map.<String, Object>of("rank", i + 1, "name", rs.getString("name"),
                        "points", rs.getInt("points")), MATCH);
    }

    /** End of innings: three highlights computed here; the model only writes the prose around them. */
    private void summarise(int innings) {
        List<Map<String, Object>> balls = messagesAfter(0).stream()
                .filter(b -> (int) b.get("innings") == innings).toList();
        if (balls.isEmpty()) return;
        Map<String, Integer> batters = new java.util.TreeMap<>();
        Map<String, Integer> bowlers = new java.util.TreeMap<>();
        Map<Integer, Integer> overs = new java.util.TreeMap<>();
        for (Map<String, Object> b : balls) {
            batters.merge((String) b.get("batter"), (int) b.get("runs"), Integer::sum);
            if ((boolean) b.get("wicket")) bowlers.merge((String) b.get("bowler"), 1, Integer::sum);
            overs.merge((int) b.get("over"), (int) b.get("runs") + (int) b.get("extraRuns"), Integer::sum);
        }
        var batter = batters.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
        var over = overs.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
        String first = "Top scorer: " + batter.getKey() + " with " + batter.getValue() + " runs";
        String second = bowlers.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(e -> "Most wickets: " + e.getKey() + " with " + e.getValue())
                .orElse("No wickets fell in this innings");
        String third = "Biggest over: over " + over.getKey() + " went for " + over.getValue() + " runs";
        @SuppressWarnings("unchecked")
        Map<String, Object> score = (Map<String, Object>) balls.get(balls.size() - 1).get("score");
        String total = score.get("battingTeam") + " finished on " + score.get("runs") + "/" + score.get("wickets")
                + " in " + score.get("overs") + " overs.";
        String facts = total + " " + first + ". " + second + ". " + third + ".";

        java.util.Set<String> allowed = NUMBER.matcher(facts).results()
                .map(java.util.regex.MatchResult::group).collect(java.util.stream.Collectors.toSet());
        String text = llm.ask("Write a two sentence cricket innings summary using only these facts. "
                        + "Do not add any number or event that is not in them.", facts)
                .filter(s -> s.length() <= 600 && NUMBER.matcher(s).results().allMatch(m -> allowed.contains(m.group())))
                .orElse(total);
        jdbc.update("insert into kb_summary(match_id,innings,summary,highlight1,highlight2,highlight3) "
                + "values (?,?,?,?,?,?)", MATCH, innings, text, first, second, third);
        hub.publish(0, Map.of("type", "summary", "innings", innings, "summary", text,
                "highlights", List.of(first, second, third)));
    }

    public Map<String, Object> latestSummary() {
        return jdbc.query("select * from kb_summary where match_id=? order by innings desc limit 1",
                        (rs, i) -> Map.<String, Object>of("innings", rs.getInt("innings"),
                                "summary", rs.getString("summary"), "highlights", List.of(rs.getString("highlight1"),
                                        rs.getString("highlight2"), rs.getString("highlight3"))), MATCH)
                .stream().findFirst().orElse(Map.of());
    }

    public List<Map<String, Object>> currentMatchBalls() {
        int innings = currentInnings();
        int firstInnings = innings % 2 == 0 ? innings - 1 : innings;
        long first = jdbc.queryForObject("select coalesce(min(seq),1) from kb_ball where match_id=? and innings>=?",
                Long.class, MATCH, firstInnings);
        return messagesAfter(first - 1);
    }

    public synchronized int currentInnings() {
        sync();
        return state.innings();
    }
}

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
import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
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
    private final Random random = new Random();
    // one commentary worker; if the model is slow the oldest job is dropped and the feed never waits
    private final ExecutorService commentator = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(3), new ThreadPoolExecutor.DiscardOldestPolicy());

    private State state = State.start(1, null);
    private long seq;
    private int lastOver; // over of the latest ball in this innings, 0 before the first

    public GameService(JdbcTemplate jdbc, Hub hub, Llm llm, @Value("${sim.enabled:true}") boolean auto) {
        this.jdbc = jdbc;
        this.hub = hub;
        this.llm = llm;
        this.auto = auto;
    }

    /** After a restart, rebuild the current innings from stored balls. */
    @Override
    public synchronized void run(ApplicationArguments args) {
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
        if (auto) bowl();
    }

    public synchronized Map<String, Object> bowl() {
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

    /** Replaces the template line with an AI line after the ball has already gone out. */
    private void comment(long ballSeq, String batter, String bowler, Delivery d) {
        commentator.execute(() -> {
            String facts = "bowler=" + bowler + "; batter=" + batter + "; runs off bat=" + d.runs()
                    + "; extra runs=" + d.extras() + "; extra type=" + d.extraType() + "; wicket=" + d.wicket();
            llm.ask("Write one short line of cricket commentary using only these facts. "
                            + "Do not mention scores, totals or any other number.", facts)
                    .filter(line -> line.length() <= 250 && NUMBER.matcher(line).results()
                            .allMatch(m -> facts.contains(m.group())))
                    .ifPresent(line -> {
                        jdbc.update("update kb_ball set commentary=? where match_id=? and seq=?", line, MATCH, ballSeq);
                        hub.publish(0, Map.of("type", "commentary", "seq", ballSeq, "text", line));
                    });
        });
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
        if (state.complete() || lastOver >= Rules.MAX_OVERS) {
            return Map.of("innings", state.innings() + 1, "over", 1);
        }
        return Map.of("innings", state.innings(), "over", lastOver + 1);
    }

    /** synchronized with bowl(), so an over cannot start between the check and the insert. */
    public synchronized void predict(long userId, int innings, int over, String bucket) {
        if (!Rules.BUCKETS.contains(bucket)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bucket must be 0-5, 6-10 or 11+");
        }
        Map<String, Integer> open = openOver();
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

    /** Balls of the current match, meaning the current pair of innings. */
    public List<Map<String, Object>> currentMatchBalls() {
        int innings = currentInnings();
        int firstInnings = innings % 2 == 0 ? innings - 1 : innings;
        long first = jdbc.queryForObject("select coalesce(min(seq),1) from kb_ball where match_id=? and innings>=?",
                Long.class, MATCH, firstInnings);
        return messagesAfter(first - 1);
    }

    public synchronized int currentInnings() {
        return state.innings();
    }
}

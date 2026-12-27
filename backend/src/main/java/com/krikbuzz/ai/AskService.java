package com.krikbuzz.ai;

import com.krikbuzz.live.GameService;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Predicate;

/**
 * "Ask the match". The model only ever picks WHICH question was asked; every
 * number in the answer is computed here from stored balls, so it cannot be invented.
 */
@Service
public class AskService {
    static final String REFUSAL = "I can't answer that from this match's data. Try: score, top scorer, "
            + "top wicket taker, run rate, sixes, fours, last wicket or target.";
    private static final List<String> INTENTS = List.of("SCORE", "TOP_SCORER", "TOP_BOWLER", "RUN_RATE",
            "SIXES", "FOURS", "LAST_WICKET", "TARGET");

    private final GameService game;
    private final Llm llm;

    public AskService(GameService game, Llm llm) {
        this.game = game;
        this.llm = llm;
    }

    public String answer(String question) {
        String q = question.toLowerCase();
        // predictions, history and opinions are not in the data
        if (q.matches("(?s).*\\b(will|predict|win|yesterday|career|average|ever|previous|last match|weather)\\b.*")) {
            return REFUSAL;
        }
        List<Map<String, Object>> balls = game.currentMatchBalls();
        if (balls.isEmpty()) return "No balls have been bowled yet.";

        for (Map<String, Object> b : balls) {
            for (String role : List.of("batter", "bowler")) {
                String name = (String) b.get(role);
                String surname = name.substring(name.indexOf(' ') + 1).toLowerCase();
                if (!q.matches("(?s).*\\b" + surname + "\\b.*")) continue;
                if (q.contains("wicket") && role.equals("bowler")) {
                    return name + " has " + count(balls, x -> name.equals(x.get("bowler")) && wicket(x)) + " wicket(s).";
                }
                if (q.matches("(?s).*\\b(runs?|score[ds]?)\\b.*") && role.equals("batter")) {
                    return name + " has scored " + totals(balls, "batter").get(name) + " run(s).";
                }
            }
        }
        String intent = byKeyword(q);
        if (intent == null) {
            intent = llm.ask("Classify the cricket question. Reply with exactly one of " + INTENTS
                    + " or UNKNOWN. Reply UNKNOWN if none matches exactly.", question)
                    .filter(INTENTS::contains).orElse(null);
        }
        return intent == null ? REFUSAL : build(intent, balls);
    }

    static String byKeyword(String q) {
        if (q.matches("(?s).*(top scorer|most runs|highest scorer).*")) return "TOP_SCORER";
        if (q.matches("(?s).*(most wickets|top wicket|best bowler).*")) return "TOP_BOWLER";
        if (q.contains("run rate")) return "RUN_RATE";
        if (q.matches("(?s).*how many six(es)?.*")) return "SIXES";
        if (q.matches("(?s).*how many fours?.*")) return "FOURS";
        if (q.matches("(?s).*(last wicket|who got out|who was out).*")) return "LAST_WICKET";
        if (q.contains("target")) return "TARGET";
        if (q.matches("(?s).*(what is|what's|whats|current|the) (the )?score\\b.*") || q.strip().matches("score\\??")) return "SCORE";
        return null;
    }

    @SuppressWarnings("unchecked")
    private String build(String intent, List<Map<String, Object>> balls) {
        Map<String, Object> last = balls.get(balls.size() - 1);
        Map<String, Object> score = (Map<String, Object>) last.get("score");
        String team = (String) score.get("battingTeam");
        return switch (intent) {
            case "SCORE" -> team + " are " + score.get("runs") + "/" + score.get("wickets") + " after " + score.get("overs") + " overs.";
            case "RUN_RATE" -> team + "'s run rate is " + score.get("runRate") + ".";
            case "TARGET" -> score.get("target") == null ? "There is no target yet: this is the first innings."
                    : team + " need " + score.get("target") + " to win.";
            case "TOP_SCORER" -> leader(totals(balls, "batter"), "Top scorer", "run(s)");
            case "TOP_BOWLER" -> {
                Map<String, Integer> wickets = new TreeMap<>();
                balls.stream().filter(AskService::wicket)
                        .forEach(b -> wickets.merge((String) b.get("bowler"), 1, Integer::sum));
                yield wickets.isEmpty() ? "No wickets have fallen yet." : leader(wickets, "Most wickets", "wicket(s)");
            }
            case "SIXES" -> "Sixes in this match: " + count(balls, b -> (int) b.get("runs") == 6) + ".";
            case "FOURS" -> "Fours in this match: " + count(balls, b -> (int) b.get("runs") == 4) + ".";
            case "LAST_WICKET" -> balls.stream().filter(AskService::wicket).reduce((a, b) -> b)
                    .map(b -> "Last wicket: " + b.get("batter") + ", bowled by " + b.get("bowler") + ".")
                    .orElse("No wickets have fallen yet.");
            default -> REFUSAL;
        };
    }

    private static Map<String, Integer> totals(List<Map<String, Object>> balls, String key) {
        Map<String, Integer> totals = new TreeMap<>();
        balls.forEach(b -> totals.merge((String) b.get(key), (int) b.get("runs"), Integer::sum));
        return totals;
    }

    private static String leader(Map<String, Integer> totals, String label, String unit) {
        int best = Collections.max(totals.values());
        String names = String.join(" and ", totals.keySet().stream().filter(n -> totals.get(n) == best).toList());
        return label + ": " + names + " with " + best + " " + unit + ".";
    }

    private static boolean wicket(Map<String, Object> ball) {
        return (boolean) ball.get("wicket");
    }

    private static long count(List<Map<String, Object>> balls, Predicate<Map<String, Object>> test) {
        return balls.stream().filter(test).count();
    }
}

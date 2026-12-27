package com.krikbuzz.live;

import java.util.List;

/** Pure cricket and scoring rules: no database, no Spring, easy to unit test. */
public final class Rules {
    public static final int MAX_OVERS = 20;
    public static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    /** runs = off the bat; extras = wides, no-balls, byes, leg byes. */
    public record Delivery(int runs, int extras, String extraType, boolean wicket) {
        public boolean legal() {
            return !"WIDE".equals(extraType) && !"NO_BALL".equals(extraType);
        }
    }

    /** striker, nonStriker and nextBatter are positions in the batting order. */
    public record State(int innings, int runs, int wickets, int legalBalls,
                        int striker, int nonStriker, int nextBatter, Integer target) {
        public static State start(int innings, Integer target) {
            return new State(innings, 0, 0, 0, 0, 1, 2, target);
        }

        public State apply(Delivery d) {
            int on = striker, off = nonStriker, next = nextBatter;
            int ran = d.runs();
            if ("BYE".equals(d.extraType()) || "LEG_BYE".equals(d.extraType())) ran = d.extras();
            if ("WIDE".equals(d.extraType())) ran = d.extras() - 1;
            if (ran % 2 == 1) { int t = on; on = off; off = t; }
            if (d.wicket()) on = next++;
            int legal = legalBalls + (d.legal() ? 1 : 0);
            if (d.legal() && legal % 6 == 0) { int t = on; on = off; off = t; }
            return new State(innings, runs + d.runs() + d.extras(), wickets + (d.wicket() ? 1 : 0),
                    legal, on, off, next, target);
        }

        public boolean complete() {
            return wickets >= 10 || legalBalls >= MAX_OVERS * 6 || (target != null && runs >= target);
        }
    }

    public static String overs(int legalBalls) {
        return legalBalls / 6 + "." + legalBalls % 6;
    }

    public static double runRate(int runs, int legalBalls) {
        return legalBalls == 0 ? 0 : Math.round(runs * 600.0 / legalBalls) / 100.0;
    }

    public static String bucket(int runs) {
        return runs <= 5 ? "0-5" : runs <= 10 ? "6-10" : "11+";
    }

    /** 10 for the right bucket, 3 for a neighbouring bucket. */
    public static int points(String predicted, int actualRuns) {
        int gap = Math.abs(BUCKETS.indexOf(predicted) - BUCKETS.indexOf(bucket(actualRuns)));
        return gap == 0 ? 10 : gap == 1 ? 3 : 0;
    }

    private Rules() {}
}

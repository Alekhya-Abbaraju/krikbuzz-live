package com.krikbuzz;

import com.krikbuzz.live.Rules;
import com.krikbuzz.live.Rules.Delivery;
import com.krikbuzz.live.Rules.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RulesTest {
    @Test
    void widesDoNotCountAsBalls() {
        State s = State.start(1, null).apply(new Delivery(0, 1, "WIDE", false));
        assertEquals(1, s.runs());
        assertEquals("0.0", Rules.overs(s.legalBalls()));
    }

    @Test
    void oddRunsRotateStrike() {
        assertEquals(1, State.start(1, null).apply(new Delivery(1, 0, null, false)).striker());
    }

    @Test
    void predictionPoints() {
        assertEquals(10, Rules.points("6-10", 8));
        assertEquals(3, Rules.points("0-5", 6));
        assertEquals(0, Rules.points("0-5", 11));
    }
}

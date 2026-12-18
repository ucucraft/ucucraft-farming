package net.ucucraft.farming;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class GrowthTest {
    static final Crop RICE = new Crop("rice", "rice_seeds", "rice", new int[]{2, 4}, .5, 5,
        new Growth.Curve(12, 22, 32, 40), 2, Set.of("verdhollow"), Set.of("subtropical", "tropical"),
        false, true, false, 1, .8);
    static final Growth.Rules RULES = new Growth.Rules(.25, 0, .35, .15);

    @Test void curveIsFlatAcrossTheOptimumAndZeroAtTheLimits() {
        var c = RICE.curve();
        assertEquals(0, c.factor(12), 1e-9);
        assertEquals(.5, c.factor(17), 1e-9);
        assertEquals(1, c.factor(27), 1e-9);
        assertEquals(.5, c.factor(36), 1e-9);
        assertEquals(0, c.factor(40), 1e-9);
        assertEquals(0, c.factor(Double.NaN), 1e-9);
    }

    @Test void placeFollowsTheNaturalResourcesRule() {
        assertEquals(Growth.Place.HOME, Growth.place(RICE, "verdhollow", "tropical"));
        assertEquals(Growth.Place.KINDRED, Growth.place(RICE, "emberleaf", "tropical"));
        assertEquals(Growth.Place.FOREIGN, Growth.place(RICE, "glacier", "polar"));
        assertEquals(Growth.Place.ANYWHERE, Growth.place(RICE, null, null));
    }

    @Test void rateMultipliesTemperatureLandWaterAndLight() {
        var ideal = new Growth.Conditions(25, Growth.Place.HOME, true, true, true, false);
        assertEquals(1, Growth.rate(RICE, ideal, RULES), 1e-9);
        assertEquals(.25, Growth.rate(RICE, new Growth.Conditions(25, Growth.Place.KINDRED, true, true, true, false), RULES), 1e-9);
        assertEquals(0, Growth.rate(RICE, new Growth.Conditions(25, Growth.Place.FOREIGN, true, true, true, false), RULES), 1e-9);
        assertEquals(0, Growth.rate(RICE, new Growth.Conditions(25, Growth.Place.HOME, false, true, true, false), RULES), 1e-9);
        assertEquals(.35, Growth.rate(RICE, new Growth.Conditions(25, Growth.Place.HOME, true, false, true, false), RULES), 1e-9);
        // A paddy crop without water beside it.
        assertEquals(.15, Growth.rate(RICE, new Growth.Conditions(25, Growth.Place.HOME, true, true, false, false), RULES), 1e-9);
    }

    @Test void stagesAndGain() {
        assertEquals(0, Growth.stage(0));
        assertEquals(1, Growth.stage(.4));
        assertEquals(2, Growth.stage(.99));
        assertEquals(3, Growth.stage(1));
        assertEquals(2, Growth.stage(Growth.REGROW));
        assertEquals(1, Growth.gain(RICE, 1, 5), 1e-9);       // five ideal days ripen rice
        assertEquals(.05, Growth.gain(RICE, .25, 1), 1e-9);
    }
}

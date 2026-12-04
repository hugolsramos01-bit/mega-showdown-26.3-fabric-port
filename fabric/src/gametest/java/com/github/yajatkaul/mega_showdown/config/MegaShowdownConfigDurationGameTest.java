package com.github.yajatkaul.mega_showdown.config;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class MegaShowdownConfigDurationGameTest {
    @GameTest
    public void pendantDurationConfigRoundTripsAsSeconds(GameTestHelper context) {
        for (int seconds : new int[] { 0, 1, 100, 3_600 }) {
            int ticks = MegaShowdownConfig.durationTicksFromSeconds(seconds);
            if (ticks != seconds * 20 || MegaShowdownConfig.durationSecondsFromTicks(ticks) != seconds) {
                throw new AssertionError("Pendant duration did not round-trip from " + seconds + " seconds to ticks and back");
            }
        }
        if (MegaShowdownConfig.durationTicksFromSeconds(Integer.MAX_VALUE) != (Integer.MAX_VALUE / 20) * 20) {
            throw new AssertionError("Oversized Pendant duration was not clamped safely");
        }
        context.succeed();
    }
}

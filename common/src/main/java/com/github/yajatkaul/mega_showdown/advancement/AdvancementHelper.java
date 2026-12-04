package com.github.yajatkaul.mega_showdown.advancement;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class AdvancementHelper {
    public static void grantAdvancement(ServerPlayer player, String advancementId) {
        Identifier advancementLocation = Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "mega_showdown/" + advancementId);

        if (player == null || player.level().getServer() == null) {
            return;
        }
        AdvancementHolder advancementHolder = player.level().getServer().getAdvancements().get(advancementLocation);

        if (advancementHolder == null) {
            MegaShowdown.LOGGER.info("No advancement found: {}", advancementId);
            return;
        }

        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancementHolder);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(advancementHolder, criterion);
            }
        }
    }
}

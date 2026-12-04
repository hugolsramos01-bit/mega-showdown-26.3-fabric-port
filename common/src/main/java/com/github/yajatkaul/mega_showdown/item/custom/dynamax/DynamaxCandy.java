package com.github.yajatkaul.mega_showdown.item.custom.dynamax;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.advancement.AdvancementHelper;
import com.github.yajatkaul.mega_showdown.item.custom.MSDPokemonSelectingItem;
import com.github.yajatkaul.mega_showdown.utils.ParticlesList;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DynamaxCandy extends MSDPokemonSelectingItem {
    public DynamaxCandy(Item.Properties arg) {
        super(arg);
    }

    @Nullable
    @Override
    public InteractionResult applyToPokemon(@NotNull ServerPlayer player, @NotNull ItemStack itemStack, @NotNull Pokemon pokemon) {
        if (!canUseOnPokemon(itemStack, pokemon)) {
            return CobblemonInteractionResults.INSTANCE.fail(itemStack);
        }

        if (pokemon.getDmaxLevel() < Cobblemon.config.getMaxDynamaxLevel()) {
            pokemon.setDmaxLevel(pokemon.getDmaxLevel() + 1);

            player.sendOverlayMessage(Component.translatable("message.mega_showdown.dmax_level_up", pokemon.getDisplayName(false), pokemon.getDmaxLevel())
                    .withStyle(ChatFormatting.GREEN));

            if (pokemon.getDmaxLevel() == Cobblemon.config.getMaxDynamaxLevel()) {
                AdvancementHelper.grantAdvancement(pokemon.getOwnerPlayer(), "dynamax/dynamax_candy_max");
            }

            if (pokemon.getSpecies().getName().equals("Calyrex")) {
                ParticlesList.calyrexDynamaxLevelUpParticles.apply(pokemon.getEntity());
            } else {
                ParticlesList.otherDynamaxLevelUpParticles.apply(pokemon.getEntity());
            }
            itemStack.consume(1, player);

            return CobblemonInteractionResults.INSTANCE.success(itemStack);
        } else {
            player.sendOverlayMessage(Component.translatable("message.mega_showdown.dmax_level_cap")
                    .withStyle(ChatFormatting.RED));
        }
        return CobblemonInteractionResults.INSTANCE.pass(itemStack);
    }

    @Override
    public boolean canUseOnPokemon(@NotNull ItemStack stack, @NotNull Pokemon pokemon) {
        return pokemon.getDmaxLevel() < Cobblemon.config.getMaxDynamaxLevel() && !pokemon.getSpecies().getDynamaxBlocked();
    }
}

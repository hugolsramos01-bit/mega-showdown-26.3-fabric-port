package com.github.yajatkaul.mega_showdown.item.custom.dynamax;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.item.custom.MSDPokemonSelectingItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class MaxSoup extends MSDPokemonSelectingItem {
    public MaxSoup(Properties arg) {
        super(arg);
    }

    @Override
    public @Nullable InteractionResult applyToPokemon(@NotNull ServerPlayer player, @NotNull ItemStack itemStack, @NotNull Pokemon pokemon) {
        if (!canUseOnPokemon(itemStack, pokemon)) {
            return CobblemonInteractionResults.INSTANCE.fail(itemStack);
        }

        PokemonEntity pokemonEntity = pokemon.getEntity();
        Vec3 pos;
        pos = Objects.requireNonNullElse(pokemonEntity, player).position();

        if (pokemon.getGmaxFactor()) {
            pokemon.setGmaxFactor(false);

            if (!player.isCreative()) {
                itemStack.shrink(1);
                player.addItem(new ItemStack(Items.BOWL));
            }

            player.level().playSound(
                    null, pos.x, pos.y, pos.z,
                    SoundEvents.GENERIC_DRINK,
                    SoundSource.PLAYERS, 0.4f, 0.5f + (float) Math.random() * 0.5f
            );

            player.sendOverlayMessage(Component.translatable("message.mega_showdown.gmax_not_possible")
                    .withColor(0xFFFFFF));
        } else {
            pokemon.setGmaxFactor(true);

            if (!player.isCreative()) {
                itemStack.shrink(1);
                player.addItem(new ItemStack(Items.BOWL));
            }

            player.level().playSound(
                    null, pos.x, pos.y, pos.z,
                    SoundEvents.GENERIC_DRINK,
                    SoundSource.PLAYERS, 0.4f, 0.5f + (float) Math.random() * 0.5f
            );

            player.sendOverlayMessage(Component.translatable("message.mega_showdown.gmax_possible")
                    .withColor(0xFFFFFF));
        }
        return CobblemonInteractionResults.INSTANCE.success(itemStack);
    }

    @Override
    public boolean canUseOnPokemon(@NotNull ItemStack stack, @NotNull Pokemon pokemon) {
        return pokemon.getSpecies().getForms().stream().anyMatch(formData -> formData.getLabels().contains("gmax")) && !pokemon.getSpecies().getName().equals("Urshifu");
    }
}

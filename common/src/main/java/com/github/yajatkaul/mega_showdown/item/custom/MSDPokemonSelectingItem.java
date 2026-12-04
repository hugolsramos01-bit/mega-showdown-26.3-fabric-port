package com.github.yajatkaul.mega_showdown.item.custom;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.item.PokemonSelectingItem;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.item.battle.BagItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class MSDPokemonSelectingItem extends ToolTipItem implements PokemonSelectingItem {
    public MSDPokemonSelectingItem(Properties settings) {
        super(settings);
    }

    @Nullable
    @Override
    public BagItem getBagItem() {
        return null;
    }

    @Override
    public @NotNull InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer serverPlayer) {
            return this.use(serverPlayer, user.getItemInHand(hand), true);
        }
        return CobblemonInteractionResults.INSTANCE.success(user.getItemInHand(hand));
    }

    @Override
    public boolean canUseOnBattlePokemon(@NotNull ItemStack stack, @NotNull BattlePokemon battlePokemon) {
        return false;
    }

    @NotNull
    @Override
    public InteractionResult interactWithSpecificBattle(@NotNull ServerPlayer player, @NotNull ItemStack itemStack, @NotNull BattlePokemon battlePokemon) {
        return CobblemonInteractionResults.INSTANCE.fail(itemStack);
    }

    @NotNull
    @Override
    public InteractionResult interactGeneralBattle(@NotNull ServerPlayer player, @NotNull ItemStack itemStack, @NotNull BattleActor battleActor) {
        return CobblemonInteractionResults.INSTANCE.fail(itemStack);
    }
}

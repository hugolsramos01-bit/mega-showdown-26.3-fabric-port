package com.github.yajatkaul.mega_showdown.item.custom;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.item.battle.BagItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class PokemonSelectingBlockItem extends ToolTipBlockItem implements com.cobblemon.mod.common.api.item.PokemonSelectingItem {
    public PokemonSelectingBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public BagItem getBagItem() {
        return null;
    }

    @Override
    public @NotNull InteractionResult use(
            Level world,
            Player user,
            InteractionHand hand
    ) {
        ItemStack stack = user.getItemInHand(hand);

        if (!world.isClientSide() && user instanceof ServerPlayer serverPlayer) {
            return this.use(serverPlayer, stack, true);
        }

        return CobblemonInteractionResults.INSTANCE.success(stack);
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

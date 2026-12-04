package com.github.yajatkaul.mega_showdown.item.custom;

import com.github.yajatkaul.mega_showdown.screen.custom.handler.TeraPouchScreenHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class TeraPouch extends Item {
    public TeraPouch(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack stack = player.getItemInHand(interactionHand);

        if (player.level().isClientSide() || player.isCrouching()) {
            return CobblemonInteractionResults.INSTANCE.pass(stack);
        }

        player.openMenu(
                new SimpleMenuProvider(
                        (id, playerInventory, playerEntity) ->
                                new TeraPouchScreenHandler(id, playerInventory, stack, level),
                        Component.translatable("menu.tera_pouch")
                )
        );
        return CobblemonInteractionResults.INSTANCE.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext tooltipContext, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.accept(Component.translatable("tooltip.mega_showdown.tera_pouch.tooltip"));
        super.appendHoverText(itemStack, tooltipContext, tooltipDisplay, tooltipComponents, tooltipFlag);
    }
}

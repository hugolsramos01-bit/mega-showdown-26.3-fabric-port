package com.github.yajatkaul.mega_showdown.plugin;

import com.github.yajatkaul.mega_showdown.block.block_entity.ReassemblyUnitBlockEntity;
import com.github.yajatkaul.mega_showdown.block.custom.ReassemblyUnitBlock;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;

public enum ReassemblyComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip iTooltip, BlockAccessor blockAccessor, IPluginConfig iPluginConfig) {
        if (blockAccessor.getBlock() instanceof ReassemblyUnitBlock reassemblyUnitBlock) {
            ReassemblyUnitBlockEntity blockEntity = reassemblyUnitBlock.getMainPart(blockAccessor.getBlockState(), blockAccessor.getPosition(), blockAccessor.getLevel());

            if (blockEntity != null) {
                int cookTime = blockAccessor.getServerData().getIntOr("cookTime", 0);
                int maxCookTime = blockAccessor.getServerData().getIntOr("maxCookTime", 0);
                int state = blockAccessor.getServerData().getIntOr("state", 0);

                int remainingTicks = maxCookTime - cookTime;

                Element icon = JadeUI.item(new ItemStack(MegaShowdownItems.ZYGARDE_CUBE.get()), 0.5f)
                        .size(10, 10)
                        .offset(0, -1);
                iTooltip.add(icon);
                if (state == 0) {
                    iTooltip.append(Component.translatable("ui.mega_showdown.idle"));
                } else if (state == 1) {
                    iTooltip.append(Component.literal(formatTime(remainingTicks)));
                } else {
                    iTooltip.append(Component.translatable("ui.mega_showdown.ready"));
                }
            }
        }
    }

    private static String formatTime(int ticks) {
        int seconds = ticks / 20;

        int days = seconds / 86400;
        seconds %= 86400;

        int hours = seconds / 3600;
        seconds %= 3600;

        int minutes = seconds / 60;
        seconds %= 60;

        StringBuilder time = new StringBuilder();

        if (days > 0) time.append(days).append("d ");
        if (hours > 0) time.append(hours).append("h ");
        if (minutes > 0) time.append(minutes).append("m ");
        if (seconds > 0 || time.isEmpty()) time.append(seconds).append("s");

        return time.toString();
    }

    @Override
    public Identifier getUid() {
        return JadePlugin.JADE;
    }

}

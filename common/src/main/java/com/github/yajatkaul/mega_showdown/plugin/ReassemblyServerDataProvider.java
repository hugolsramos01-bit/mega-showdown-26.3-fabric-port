package com.github.yajatkaul.mega_showdown.plugin;

import com.github.yajatkaul.mega_showdown.block.block_entity.ReassemblyUnitBlockEntity;
import com.github.yajatkaul.mega_showdown.block.custom.ReassemblyUnitBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

public enum ReassemblyServerDataProvider implements IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlock() instanceof ReassemblyUnitBlock block) {
            ReassemblyUnitBlockEntity blockEntity = block.getMainPart(
                    accessor.getBlockState(), accessor.getPosition(), accessor.getLevel());

            if (blockEntity != null) {
                data.putInt("cookTime", blockEntity.getCookTime());
                data.putInt("maxCookTime", blockEntity.getMaxCookTime());
                data.putInt("state", blockEntity.getState());
            }
        }
    }

    @Override
    public Identifier getUid() {
        return JadePlugin.JADE;
    }
}

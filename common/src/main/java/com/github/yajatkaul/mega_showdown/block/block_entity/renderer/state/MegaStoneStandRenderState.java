package com.github.yajatkaul.mega_showdown.block.block_entity.renderer.state;

import com.cobblemon.mod.common.client.render.block.FrozenModelGeometry;
import com.cobblemon.mod.common.client.render.block.FrozenModelLayer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

import java.util.List;

public class MegaStoneStandRenderState extends BlockEntityRenderState {
    public FrozenModelGeometry geometry = new FrozenModelGeometry(List.of());
    public List<FrozenModelLayer> layers = List.of();
    public Identifier texture;
}

package com.github.yajatkaul.mega_showdown.block.block_entity.renderer;

import com.github.yajatkaul.mega_showdown.block.block_entity.PedestalBlockEntity;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.state.PedestalRenderState;
import com.github.yajatkaul.mega_showdown.block.custom.PedestalBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public class PedestalBlockEntityRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalRenderState> {
    private final ItemModelResolver itemModelResolver;

    public PedestalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public PedestalRenderState createRenderState() {
        return new PedestalRenderState();
    }

    @Override
    public void extractRenderState(PedestalBlockEntity blockEntity, PedestalRenderState renderState, float tickDelta,
                                   Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, renderState, tickDelta, cameraPosition, breakProgress);

        Direction facing = blockEntity.getBlockState().getValue(PedestalBlock.FACING);
        renderState.facingRotation = switch (facing) {
            case NORTH -> 0f;
            case EAST -> 270f;
            case WEST -> 90f;
            default -> 180f;
        };

        ItemOwner owner = new ItemOwner() {
            @Override
            public net.minecraft.world.level.Level level() {
                return blockEntity.getLevel();
            }

            @Override
            public Vec3 position() {
                return Vec3.atCenterOf(blockEntity.getBlockPos());
            }

            @Override
            public float getVisualRotationYInDegrees() {
                return blockEntity.getBlockState().getValue(PedestalBlock.FACING).toYRot();
            }
        };
        itemModelResolver.updateForTopItem(
                renderState.item,
                blockEntity.inventory.getItem(0),
                ItemDisplayContext.FIXED,
                blockEntity.getLevel(),
                owner,
                0
        );
    }

    @Override
    public void submit(PedestalRenderState renderState, PoseStack pose, SubmitNodeCollector collector,
                       CameraRenderState cameraState) {
        if (renderState.item.isEmpty()) return;

        pose.pushPose();
        pose.translate(0.5, 1.15, 0.5);
        pose.scale(0.5f, 0.5f, 0.5f);
        pose.rotateDegrees(com.mojang.math.Axis.YP, renderState.facingRotation);
        renderState.item.submit(pose, collector, renderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}

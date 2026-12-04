package com.github.yajatkaul.mega_showdown.block.block_entity.renderer;

import com.cobblemon.mod.common.client.render.block.FrozenModelGeometry;
import com.cobblemon.mod.common.client.render.block.FrozenModelLayer;
import com.cobblemon.mod.common.client.render.block.LayerGeometryCapture;
import com.cobblemon.mod.common.client.render.block.ModelGeometryCapture;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.RenderContext;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.VaryingModelRepository;
import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.block.block_entity.MegaStoneStandEntity;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.state.MegaStoneStandRenderState;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.state.MegaStoneStandState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kotlin.Unit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Set;

public class MegaStoneStandRenderer implements BlockEntityRenderer<MegaStoneStandEntity, MegaStoneStandRenderState> {
    private final RenderContext context = new RenderContext();
    private final Identifier poserId = Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "mega_stone_stand");

    public MegaStoneStandRenderer(BlockEntityRendererProvider.Context context) {
        this.context.put(RenderContext.Companion.getRENDER_STATE(), RenderContext.RenderState.BLOCK);
        this.context.put(RenderContext.Companion.getDO_QUIRKS(), true);
    }

    @Override
    public MegaStoneStandRenderState createRenderState() {
        return new MegaStoneStandRenderState();
    }

    @Override
    public void extractRenderState(MegaStoneStandEntity blockEntity, MegaStoneStandRenderState renderState, float tickDelta,
                                   Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, renderState, tickDelta, cameraPosition, breakProgress);

        Set<String> aspects = Collections.emptySet();
        MegaStoneStandState state = blockEntity.state;
        state.setCurrentAspects(aspects);
        state.updatePartialTicks(tickDelta);

        PosableModel model = VaryingModelRepository.INSTANCE.getPoser(poserId, state);
        model.context = context;
        var texture = VaryingModelRepository.INSTANCE.getTexture(poserId, state);
        renderState.texture = texture;
        state.setCurrentModel(model);

        context.put(RenderContext.Companion.getASPECTS(), aspects);
        context.put(RenderContext.Companion.getTEXTURE(), texture);
        context.put(RenderContext.Companion.getSPECIES(), poserId);
        context.put(RenderContext.Companion.getPOSABLE_STATE(), state);

        PoseStack pose = new PoseStack();
        pose.translate(0.5, 0, 0.5);
        pose.rotate(Axis.ZP, (float) Math.PI);
        pose.rotate(Axis.YP, (float) Math.PI);
        Direction facing = blockEntity.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        pose.rotate(Axis.YP, (float) Math.toRadians(facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);
        pose.translate(1.0, 0, 0);

        model.applyAnimations(null, state, 0f, 0f, state.getAnimationSeconds() * 20, 0f, 0f);
        ModelGeometryCapture geometry = new ModelGeometryCapture();
        LayerGeometryCapture layerCapture = new LayerGeometryCapture();
        model.withLayerContext(layerCapture, state, VaryingModelRepository.INSTANCE.getLayers(poserId, state), () -> {
            model.render(context, pose, geometry, renderState.lightCoords, OverlayTexture.NO_OVERLAY, -1);
            return Unit.INSTANCE;
        });
        renderState.geometry = geometry.freeze();
        renderState.layers = layerCapture.freeze();
        model.setDefault();
    }

    @Override
    public void submit(MegaStoneStandRenderState renderState, PoseStack pose, SubmitNodeCollector collector,
                       CameraRenderState cameraState) {
        FrozenModelGeometry geometry = renderState.geometry;
        if (!geometry.isEmpty() && renderState.texture != null) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(renderState.texture),
                    (capturedPose, consumer) -> geometry.draw(capturedPose, consumer));
        }
        for (FrozenModelLayer layer : renderState.layers) {
            layer.submit(pose, collector);
        }
    }
}

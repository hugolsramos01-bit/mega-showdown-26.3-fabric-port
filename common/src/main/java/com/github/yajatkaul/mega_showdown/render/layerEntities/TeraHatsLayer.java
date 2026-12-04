package com.github.yajatkaul.mega_showdown.render.layerEntities;

import com.cobblemon.mod.common.client.entity.PokemonClientDelegate;
import com.cobblemon.mod.common.client.render.MatrixWrapper;
import com.cobblemon.mod.common.client.render.block.LayerGeometryCapture;
import com.cobblemon.mod.common.client.render.block.ModelGeometryCapture;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.RenderContext;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.VaryingModelRepository;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.api.codec.sizer.LayerCodec;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.render.LayerDataLoader;
import com.github.yajatkaul.mega_showdown.render.layerEntities.states.TeraHatState;
import com.github.yajatkaul.mega_showdown.render.renderTypes.MSDRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kotlin.Unit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.Set;

public class TeraHatsLayer extends LayerEntity {
    private final Identifier poserId = Identifier.fromNamespaceAndPath("cobblemon", "tera_hat");

    public TeraHatsLayer() {
        super(new TeraHatState());
    }

    public void submit(String aspect, RenderContext context, PokemonClientDelegate clientDelegate, PokemonEntity entity, Pokemon pokemon, float partialTicks, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        if (pokemon.getSpecies().getName().equals("Terapagos")) return;

        updateAnimTime();
        state.setCurrentAspects(Set.of(aspect));

        Map<String, MatrixWrapper> locatorStates = clientDelegate.getLocatorStates();
        MatrixWrapper headLocator = locatorStates.get("head");
        if (headLocator == null) return;

        // Get model and texture
        PosableModel model = VaryingModelRepository.INSTANCE.getPoser(poserId, state);
        Identifier texture = VaryingModelRepository.INSTANCE.getTexture(poserId, state);

        model.context = context;
        state.setCurrentModel(model);

        // Setup context
        context.put(RenderContext.Companion.getASPECTS(), Set.of(aspect));
        context.put(RenderContext.Companion.getTEXTURE(), texture);
        context.put(RenderContext.Companion.getSPECIES(), poserId);
        context.put(RenderContext.Companion.getPOSABLE_STATE(), state);

        LayerCodec.Settings settings = LayerDataLoader.getSettings(pokemon, aspect);

        poseStack.pushPose();

        poseStack.mulPose(headLocator.getMatrix());
        poseStack.mulPose(Axis.XP.rotationDegrees(180).get(new Matrix4f()));
        poseStack.mulPose(Axis.YP.rotationDegrees(180).get(new Matrix4f()));

        if (settings != null) {
            settings.translate().ifPresent((translate) -> {
                poseStack.translate(translate.get(0), translate.get(1), translate.get(2));
            });

            settings.rotation().ifPresent((rotation) -> {
                poseStack.mulPose(Axis.XP.rotationDegrees(rotation.get(0)).get(new Matrix4f()));
                poseStack.mulPose(Axis.YP.rotationDegrees(rotation.get(1)).get(new Matrix4f()));
                poseStack.mulPose(Axis.ZP.rotationDegrees(rotation.get(2)).get(new Matrix4f()));
            });

            settings.scale().ifPresent((scale) -> {
                poseStack.scale(scale.get(0), scale.get(1), scale.get(2));
            });
        }

        // Apply animations
        model.applyAnimations(
                null,
                state,
                0F,
                0F,
                ticks,
                0F,
                0F
        );

        ModelGeometryCapture geometry = new ModelGeometryCapture();
        LayerGeometryCapture layerCapture = new LayerGeometryCapture();
        model.withLayerContext(
                layerCapture,
                state,
                VaryingModelRepository.INSTANCE.getLayers(poserId, state),
                () -> {
                    model.render(context, new PoseStack(), geometry, packedLight, OverlayTexture.NO_OVERLAY, -0x1);
                    return Unit.INSTANCE;
                }
        );
        RenderType renderType = MegaShowdownConfig.legacyTeraEffect
                ? RenderTypes.entityCutout(texture)
                : MSDRenderTypes.pokemonShader(texture, aspect);
        var frozenGeometry = geometry.freeze();
        collector.submitCustomGeometry(poseStack, renderType, (capturedPose, consumer) -> frozenGeometry.draw(capturedPose, consumer));
        layerCapture.freeze().forEach(layer -> layer.submit(poseStack, collector));
        model.setDefault();
        poseStack.popPose();
    }
}

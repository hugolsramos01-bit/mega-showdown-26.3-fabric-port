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
import com.github.yajatkaul.mega_showdown.render.LayerDataLoader;
import com.github.yajatkaul.mega_showdown.render.layerEntities.states.DmaxHatState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kotlin.Unit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class DynamaxCloudsLayer extends LayerEntity {
    private final Identifier poserId = Identifier.fromNamespaceAndPath("cobblemon", "dmax_clouds");
    private final Set<String> aspects = new HashSet<>();

    public DynamaxCloudsLayer() {
        super(new DmaxHatState());
    }

    public void submit(RenderContext context, PokemonClientDelegate clientDelegate, PokemonEntity entity, Pokemon pokemon, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        updateAnimTime();

        if (entity.getPokemon().getSpecies().getName().equals("Calyrex")) {
            aspects.add("blue");
        } else {
            aspects.remove("blue");
        }

        state.setCurrentAspects(aspects);

        Map<String, MatrixWrapper> locatorStates = clientDelegate.getLocatorStates();

        MatrixWrapper headLocator;
        if (locatorStates.containsKey("clouds_loc")) {
            headLocator = locatorStates.get("clouds_loc");
        } else {
            headLocator = locatorStates.get("head");
        }

        if (headLocator == null) return;

        // Get model and texture
        PosableModel model = VaryingModelRepository.INSTANCE.getPoser(poserId, state);
        model.context = context;
        Identifier texture = VaryingModelRepository.INSTANCE.getTexture(poserId, state);

        state.setCurrentModel(model);

        // Setup context
        context.put(RenderContext.Companion.getASPECTS(), aspects);
        context.put(RenderContext.Companion.getTEXTURE(), texture);
        context.put(RenderContext.Companion.getSPECIES(), poserId);
        context.put(RenderContext.Companion.getPOSABLE_STATE(), state);

        LayerCodec.Settings settings = LayerDataLoader.getSettings(pokemon, "msd:dmax");

        poseStack.pushPose();

        poseStack.mulPose(headLocator.getMatrix());
        poseStack.mulPose(Axis.XP.rotationDegrees(180).get(new Matrix4f()));
        poseStack.mulPose(Axis.YP.rotationDegrees(180).get(new Matrix4f()));

        poseStack.translate(0.08, 0.0, 0.0);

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
        var frozenGeometry = geometry.freeze();
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture),
                (capturedPose, consumer) -> frozenGeometry.draw(capturedPose, consumer));
        layerCapture.freeze().forEach(layer -> layer.submit(poseStack, collector));
        model.setDefault();
        poseStack.popPose();
    }
}

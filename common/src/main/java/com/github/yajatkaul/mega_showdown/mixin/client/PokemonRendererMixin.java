package com.github.yajatkaul.mega_showdown.mixin.client;

import com.cobblemon.mod.common.client.entity.PokemonClientDelegate;
import com.cobblemon.mod.common.client.render.MatrixWrapper;
import com.cobblemon.mod.common.client.render.block.LayerGeometryCapture;
import com.cobblemon.mod.common.client.render.block.ModelGeometryCapture;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockActiveAnimation;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationRepository;
import com.cobblemon.mod.common.client.render.models.blockbench.pokemon.PokemonRenderState;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.RenderContext;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.VaryingModelRepository;
import com.cobblemon.mod.common.client.render.pokemon.PokemonRenderer;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.api.codec.sizer.LayerCodec;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.render.LayerDataLoader;
import com.github.yajatkaul.mega_showdown.render.layerEntities.DynamaxCloudsLayer;
import com.github.yajatkaul.mega_showdown.render.layerEntities.TeraHatsLayer;
import com.github.yajatkaul.mega_showdown.render.layerEntities.states.TeraCrystalState;
import com.github.yajatkaul.mega_showdown.utils.duck.cobblemon.interfaces.PokemonEntityDuck;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import kotlin.Unit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/*
IK this code is shit but im bored doing this so ill fix it later
 */
@Mixin(value = PokemonRenderer.class)
public class PokemonRendererMixin {
    @Unique
    private final RenderContext mega_showdown$context = new RenderContext();
    //Tera crystal
    @Unique
    private final Identifier mega_showdown$teraCrystalPoserId = Identifier.fromNamespaceAndPath("cobblemon", "terastal_transformation");
    @Unique
    private final Set<String> mega_showdown$teraCrystalAspects = new HashSet<>();
    @Unique
    private final DynamaxCloudsLayer mega_showdown$dynamaxCloudsLayer = new DynamaxCloudsLayer();
    @Unique
    private final TeraHatsLayer mega_showdown$teraHatsLayer = new TeraHatsLayer();
    //

    @Inject(method = "<init>", at = @At(value = "RETURN"))
    public void init(EntityRendererProvider.Context context, CallbackInfo ci) {
        this.mega_showdown$context.put(RenderContext.Companion.getRENDER_STATE(), RenderContext.RenderState.WORLD);
        this.mega_showdown$context.put(RenderContext.Companion.getDO_QUIRKS(), true);
    }

    @Inject(method = "submit", at = @At(value = "TAIL"))
    public void render(PokemonRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        PokemonEntity entity = renderState.getPokemonEntity();
        if (entity == null) return;
        PokemonClientDelegate clientDelegate = (PokemonClientDelegate) entity.getDelegate();

        Pokemon pokemon = entity.getPokemon();
        boolean tera_play = pokemon.getAspects().contains("play_tera");
        Optional<String> aspect = pokemon.getAspects().stream()
                .filter(a -> a.startsWith("msd:tera_")).findFirst();

        boolean mega_showdown$teraCrystalPlayed = ((PokemonEntityDuck) entity).mega_showdown$isTeraCrystalPlayed();
        boolean mega_showdown$teraCrystalPass = ((PokemonEntityDuck) entity).mega_showdown$isTeraCrystalPass();
        if (tera_play && (!mega_showdown$teraCrystalPlayed || mega_showdown$teraCrystalPass)) {
            mega_showdown$renderTeraCrystals(
                    entity,
                    pokemon,
                    clientDelegate,
                    poseStack,
                    collector,
                    renderState.lightCoords
            );
            if (!mega_showdown$teraCrystalPass) {
                return;
            }
        }

        boolean dmax_aspect = pokemon.getAspects().contains("msd:dmax") || pokemon.getAspects().contains("gmax");

        if (aspect.isPresent()) {
            if (MegaShowdownConfig.teraHats) {
                mega_showdown$teraHatsLayer.submit(aspect.get(), mega_showdown$context, clientDelegate, entity, pokemon, renderState.getPartialTicks(), poseStack, collector, renderState.lightCoords);
            }
        }

        if (dmax_aspect) {
            mega_showdown$dynamaxCloudsLayer.submit(mega_showdown$context, clientDelegate, entity, pokemon, poseStack, collector, renderState.lightCoords);
        }
    }

    @Unique
    private void mega_showdown$renderTeraCrystals(PokemonEntity entity, Pokemon pokemon, PokemonClientDelegate clientDelegate, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        PokemonEntityDuck duck = ((PokemonEntityDuck) entity);
        long mega_showdown$lastCrystalTimeNs = duck.mega_showdown$getLastCrystalTimeNs();
        double mega_showdown$animCrystalSeconds = duck.mega_showdown$getAnimCrystalSeconds();

        if (!Minecraft.getInstance().isPaused()) {
            long now = System.nanoTime();

            if (mega_showdown$lastCrystalTimeNs != -1L) {
                double deltaSeconds = (now - mega_showdown$lastCrystalTimeNs) / 1_000_000_000.0;
                duck.mega_showdown$setAnimCrystalSeconds(mega_showdown$animCrystalSeconds + deltaSeconds);
            }

            duck.mega_showdown$setLastCrystalTimeNs(now);
        } else {
            duck.mega_showdown$setLastCrystalTimeNs(System.nanoTime());
        }

        float mega_showdown$teraCrystalDuration = new BedrockActiveAnimation(
                BedrockAnimationRepository.INSTANCE.getAnimation("terastal_transformation", "animation.terastal_transformation.transform")
        ).getDuration();

        TeraCrystalState mega_showdown$teraCrystalState = ((PokemonEntityDuck) entity).mega_showdown$getTeraCrystalState();

        if (mega_showdown$teraCrystalState.getAnimationSeconds() >= mega_showdown$teraCrystalDuration) {
            duck.mega_showdown$setTeraCrystalPlayed(true);
            duck.mega_showdown$setTeraCrystalPass(false);
            duck.mega_showdown$setAnimCrystalSeconds(0.0);
            duck.mega_showdown$setLastCrystalTimeNs(-1L);
            mega_showdown$teraCrystalState.resetAnimation();
            entity.after(3f, () -> {
                duck.mega_showdown$setTeraCrystalPlayed(false);
                return Unit.INSTANCE;
            });
            return;
        } else if (mega_showdown$teraCrystalState.getAnimationSeconds() >= mega_showdown$teraCrystalDuration - 0.3) {
            duck.mega_showdown$setTeraCrystalPass(true);
        }

        float ticks = (float) (mega_showdown$animCrystalSeconds * 20f);

        int age = (int) ticks;
        float pt = ticks - age;

        mega_showdown$teraCrystalState.updateAge(age);
        mega_showdown$teraCrystalState.updatePartialTicks(pt);

        mega_showdown$teraCrystalState.setCurrentAspects(mega_showdown$teraCrystalAspects);

        Map<String, MatrixWrapper> locatorStates = clientDelegate.getLocatorStates();
        MatrixWrapper rootLocator = locatorStates.get("root");

        if (rootLocator == null) return;

        // Get model and texture
        PosableModel model = VaryingModelRepository.INSTANCE.getPoser(mega_showdown$teraCrystalPoserId, mega_showdown$teraCrystalState);
        model.context = mega_showdown$context;
        Identifier texture = VaryingModelRepository.INSTANCE.getTexture(mega_showdown$teraCrystalPoserId, mega_showdown$teraCrystalState);

        mega_showdown$teraCrystalState.setCurrentModel(model);

        // Setup context
        mega_showdown$context.put(RenderContext.Companion.getASPECTS(), mega_showdown$teraCrystalAspects);
        mega_showdown$context.put(RenderContext.Companion.getTEXTURE(), texture);
        mega_showdown$context.put(RenderContext.Companion.getSPECIES(), mega_showdown$teraCrystalPoserId);
        mega_showdown$context.put(RenderContext.Companion.getPOSABLE_STATE(), mega_showdown$teraCrystalState);

        LayerCodec.Settings settings = LayerDataLoader.getSettings(pokemon, "msd:tera_crystal");

        poseStack.pushPose();

        poseStack.mulPose(rootLocator.getMatrix());
        poseStack.mulPose(Axis.XP.rotationDegrees(180).get(new Matrix4f()));
        poseStack.mulPose(Axis.YP.rotationDegrees(180).get(new Matrix4f()));
        poseStack.translate(0.08, 0.0, 0.0);

        if (settings != null) {
            settings.translate().ifPresent((translate) -> {
                poseStack.translate(translate.get(0), translate.get(1), translate.get(2));
            });
        }

        poseStack.scale(1.5f, 1.5f, 1.5f);

        if (settings != null) {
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
                mega_showdown$teraCrystalState,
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
                mega_showdown$teraCrystalState,
                VaryingModelRepository.INSTANCE.getLayers(mega_showdown$teraCrystalPoserId, mega_showdown$teraCrystalState),
                () -> {
                    model.render(mega_showdown$context, new PoseStack(), geometry, packedLight, OverlayTexture.NO_OVERLAY, -0x1);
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

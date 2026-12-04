package com.github.yajatkaul.mega_showdown.render.renderTypes;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.render.TeraMapLoader;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;

public final class MSDRenderTypes {
    private static boolean warnedAboutIrisHook;
    private static final Map<String, RenderPipeline> TERA_PIPELINES = Map.ofEntries(
            Map.entry("red", createTeraPipeline("fire")),
            Map.entry("blue", createTeraPipeline("water")),
            Map.entry("green", createTeraPipeline("grass")),
            Map.entry("yellow", createTeraPipeline("electric")),
            Map.entry("brown", createTeraPipeline("ground")),
            Map.entry("light_blue", createTeraPipeline("flying")),
            Map.entry("purple", createTeraPipeline("dragon")),
            Map.entry("pink", createTeraPipeline("fairy")),
            Map.entry("black", createTeraPipeline("dark")),
            Map.entry("gray", createTeraPipeline("steel")),
            Map.entry("light_grey", createTeraPipeline("ice")),
            Map.entry("orange", createTeraPipeline("fighting")),
            Map.entry("lime", createTeraPipeline("bug")),
            Map.entry("teal", createTeraPipeline("poison")),
            Map.entry("indigo", createTeraPipeline("ghost")),
            Map.entry("magenta", createTeraPipeline("psychic")),
            Map.entry("tan", createTeraPipeline("rock")),
            Map.entry("navy", createTeraPipeline("normal")),
            Map.entry("white", createTeraPipeline("stellar"))
    );

    private MSDRenderTypes() {}

    public static RenderPipeline teraPipeline(String color) {
        if (color == null) {
            MegaShowdown.LOGGER.warn("Missing tera shader color; using stellar");
            return TERA_PIPELINES.get("white");
        }
        RenderPipeline pipeline = TERA_PIPELINES.get(color);
        if (pipeline == null) {
            MegaShowdown.LOGGER.error("Unknown tera shader color '{}'; using stellar", color);
            return TERA_PIPELINES.get("white");
        }
        return pipeline;
    }

    public static RenderType pokemonShader(Identifier texture, String teraAspect) {
        RenderPipeline pipeline = TeraMapLoader.getColorShaderMap(TeraMapLoader.REGISTRY.get(teraAspect));
        return RenderType.create(
                "tera_crystal_" + teraAspect,
                RenderSetup.builder(pipeline)
                        .withTexture("Sampler0", texture, () ->
                                RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST, false))
                        .useLightmap()
                        .useOverlay()
                        .affectsCrumbling()
                        .sortOnUpload()
                        .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                        .createRenderSetup()
        );
    }

    private static RenderPipeline createTeraPipeline(String color) {
        RenderPipeline source = RenderPipelines.ENTITY_TRANSLUCENT;
        RenderPipeline.Snippet snippet = new RenderPipeline.Snippet(
                source.getShaders(),
                Optional.of(source.getShaderDefines()),
                Optional.of(source.getBindGroupLayouts()),
                source.getColorTargetStates().toArray(com.mojang.renderpearl.api.pipeline.ColorTargetState[]::new),
                source.getColorTargetStates().size(),
                Optional.ofNullable(source.getDepthStencilState()),
                Optional.ofNullable(source.getPolygonMode()),
                Optional.of(source.isCull()),
                source.getVertexFormatBindings().toArray(VertexFormat[]::new),
                Optional.of(source.getPrimitiveTopology()),
                source.pushConstantSize()
        );

        RenderPipeline pipeline = RenderPipeline.builder(snippet)
                .withLocation(Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "pipeline/tera_crystal_" + color))
                .withVertexShader(Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "tera_crystal"))
                .withFragmentShader(Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "tera_crystal_" + color))
                .build();
        registerIrisCompatibility(pipeline);
        return pipeline;
    }

    /**
     * Iris routes custom pipelines through its entity-translucent shader mapping when shader
     * packs are active. Keep that routing optional so Iris is not a hard dependency.
     */
    private static void registerIrisCompatibility(RenderPipeline pipeline) {
        try {
            Class<?> irisPipelines = Class.forName("net.irisshaders.iris.pipeline.IrisPipelines");
            for (Method method : irisPipelines.getMethods()) {
                if (method.getName().equals("copyPipeline")
                        && method.getParameterCount() == 2
                        && method.getParameterTypes()[0].isInstance(RenderPipelines.ENTITY_TRANSLUCENT)
                        && method.getParameterTypes()[1].isInstance(pipeline)) {
                    method.invoke(null, RenderPipelines.ENTITY_TRANSLUCENT, pipeline);
                    return;
                }
            }
            warnAboutIrisHook(null);
        } catch (ClassNotFoundException ignored) {
            // Iris is optional.
        } catch (ReflectiveOperationException | LinkageError exception) {
            warnAboutIrisHook(exception);
        }
    }

    private static void warnAboutIrisHook(Throwable exception) {
        if (warnedAboutIrisHook) return;
        warnedAboutIrisHook = true;
        if (exception == null) {
            MegaShowdown.LOGGER.warn("Iris is present but does not expose a compatible pipeline-copy hook; Tera shaders may be replaced by the active shader pack");
        } else {
            MegaShowdown.LOGGER.warn("Could not register the Tera pipeline with Iris; Tera shaders may be replaced by the active shader pack", exception);
        }
    }
}

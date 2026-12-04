package com.github.yajatkaul.mega_showdown.render;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.render.renderTypes.MSDRenderTypes;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.NotNull;

import java.io.InputStreamReader;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class TeraMapLoader implements ResourceManagerReloadListener {
    public static final HashMap<String, String> REGISTRY = new HashMap<>();
    private static final String DIRECTORY = "mega_showdown/tera_map";

    public static void load() {
        load(Minecraft.getInstance().getResourceManager());
    }

    private static void load(ResourceManager rm) {

        REGISTRY.clear();

        Collection<Identifier> resources =
                rm.listResources(DIRECTORY, path -> path.getPath().endsWith(".json")).keySet();

        for (Identifier id : resources) {
            try (var stream = rm.getResource(id).get().open()) {
                TeraMap codec = TeraMap.CODEC.parse(
                        JsonOps.INSTANCE,
                        JsonParser.parseReader(new InputStreamReader(stream))
                ).result().orElseThrow();

                REGISTRY.putAll(codec.colorMap);
            } catch (Exception e) {
                MegaShowdown.LOGGER.error("Failed loading tera map JSON: {}", id, e);
            }
        }

        MegaShowdown.LOGGER.info("Loaded {} custom tera map", REGISTRY.size());
    }

    public static RenderPipeline getColorShaderMap(String color) {
        return MSDRenderTypes.teraPipeline(color);
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        load(resourceManager);
    }

    @Override
    public @NotNull String getName() {
        return "mega_showdown";
    }

    public record TeraMap(Map<String, String> colorMap) {
        public static Codec<TeraMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("aspectShaderMap").forGetter(TeraMap::colorMap)
        ).apply(instance, TeraMap::new));
    }
}

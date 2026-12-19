package com.github.yajatkaul.mega_showdown.fabric.gametest;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.Species;
import com.github.yajatkaul.mega_showdown.datapack.MegaShowdownDatapackRegister;
import com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Checks Mega forms, datapack mappings, and the model resources they resolve to. */
public final class MegaShowdownDataGameTest implements CustomTestMethodInvoker {
    private static final String ASSET_ROOT = "assets/cobblemon/bedrock/pokemon/";

    @GameTest
    public void wishingWealdCrystalUsesValidProperties(GameTestHelper context) throws IOException {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("mega_showdown").orElseThrow();
        var path = mod.findPath("data/mega_showdown/structure/wishing_weald/wishing_weald.nbt").orElseThrow();
        var structure = net.minecraft.nbt.NbtIo.readCompressed(path, net.minecraft.nbt.NbtAccounter.create(32L * 1024 * 1024));
        int matches = 0;
        for (var tag : structure.getListOrEmpty("palette")) {
            if (!(tag instanceof net.minecraft.nbt.CompoundTag state)) continue;
            if (!state.getStringOr("Name", "").equals("mega_showdown:wishing_star_crystal")) continue;
            matches++;
            var properties = state.getCompoundOrEmpty("Properties");
            if (!properties.getStringOr("facing", "").equals("north") || properties.contains("waterlogged"))
                throw new AssertionError("Wishing Weald crystal must use valid horizontal facing and no waterlogged property");
        }
        if (matches != 1) throw new AssertionError("Expected exactly one Wishing Star palette entry, found " + matches);
        context.succeed();
    }

    @GameTest
    public void publicSoundMappingsDoNotReferencePrivateVoices(GameTestHelper context) throws IOException {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("mega_showdown").orElseThrow();
        var path = mod.findPath("assets/cobblemon/sounds.json").orElseThrow();
        String data = java.nio.file.Files.readString(path, StandardCharsets.UTF_8);
        if (data.contains("private_voices/")) throw new AssertionError("Public sound mappings contain private voice references");
        var megaSounds = JsonParser.parseString(data).getAsJsonObject();
        if (!megaSounds.has("pokemon.gengar_mega.cry"))
            throw new AssertionError("Mega-specific cry was removed");
        var cobblemon = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("cobblemon").orElseThrow();
        var basePath = cobblemon.findPath("assets/cobblemon/sounds.json").orElseThrow();
        var baseSounds = JsonParser.parseString(java.nio.file.Files.readString(basePath, StandardCharsets.UTF_8)).getAsJsonObject();
        var duplicate = new java.util.ArrayList<String>();
        for (var entry : megaSounds.entrySet()) {
            if (baseSounds.has(entry.getKey())) duplicate.add(entry.getKey());
        }
        if (!duplicate.isEmpty()) throw new AssertionError("Mega redundantly redefines Cobblemon sound events: " + duplicate);
        context.succeed();
    }

    @GameTest
    public void registeredItemsHaveEnglishNames(GameTestHelper context) throws IOException {
        var missing = new java.util.ArrayList<String>();
        try (var stream = MegaShowdownDataGameTest.class.getClassLoader()
                .getResourceAsStream("assets/mega_showdown/lang/en_us.json")) {
            if (stream == null) throw new AssertionError("Mega Showdown English translation is missing");
            var names = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var item : BuiltInRegistries.ITEM) {
                var id = BuiltInRegistries.ITEM.getKey(item);
                if (id != null && id.getNamespace().equals("mega_showdown")
                        && !names.has(item.getDescriptionId())) {
                    missing.add(id + " -> " + item.getDescriptionId());
                }
            }
        }
        if (!missing.isEmpty()) throw new AssertionError("Untranslated Mega Showdown item names: " + missing);
        context.succeed();
    }

    @GameTest
    public void megaFormsResolveToCompleteAssets(GameTestHelper context) throws IOException {
        assertFormAndResolver("charizard", "Mega-X", "mega_x", "0006_charizard",
                "0006_charizard/2_charizard_mega_x.json", "cobblemon:charizard_mega_x.geo", null);
        assertFormAndResolver("charizard", "Mega-Y", "mega_y", "0006_charizard",
                "0006_charizard/1_charizard_mega_y.json", "cobblemon:charizard_mega_y.geo", "charizard_mega_y");
        assertFormAndResolver("mewtwo", "Mega-X", "mega_x", "0150_mewtwo",
                "0150_mewtwo/2_mewtwo_mega_x.json", "cobblemon:mewtwo_x.geo", "mewtwo_x");
        assertFormAndResolver("mewtwo", "Mega-Y", "mega_y", "0150_mewtwo",
                "0150_mewtwo/3_mewtwo_mega_y.json", "cobblemon:mewtwo_y.geo", "mewtwo_y");
        assertFormAndResolver("rayquaza", "Mega", "mega", "0384_rayquaza",
                "0384_rayquaza/1_rayquaza_mega.json", "cobblemon:megarayquaza.geo", "megarayquaza");

        var dragonAscent = com.cobblemon.mod.common.api.moves.Moves.INSTANCE.getByName("dragonascent");
        if (dragonAscent == null) {
            throw new AssertionError("Rayquaza's special Mega path requires the Cobblemon move dragonascent, but it is not registered");
        }
        context.succeed();
    }

    @GameTest
    public void megaStoneRegistriesAndMappingsAreLoaded(GameTestHelper context) {
        var megaRegistry = context.getLevel().registryAccess()
                .lookupOrThrow(MegaShowdownDatapackRegister.MEGA_REGISTRY_KEY);
        assertMegaStoneMapping(megaRegistry.getValue(Identifier.parse("mega_showdown:charizardite_x")),
                "charizarditex", "Charizard", "mega_evolution=mega_x");
        assertMegaStoneMapping(megaRegistry.getValue(Identifier.parse("mega_showdown:charizardite_y")),
                "charizarditey", "Charizard", "mega_evolution=mega_y");
        assertMegaStoneMapping(megaRegistry.getValue(Identifier.parse("mega_showdown:mewtwonite_x")),
                "mewtwonitex", "Mewtwo", "mega_evolution=mega_x");
        assertMegaStoneMapping(megaRegistry.getValue(Identifier.parse("mega_showdown:mewtwonite_y")),
                "mewtwonitey", "Mewtwo", "mega_evolution=mega_y");

        for (String item : List.of("charizardite_x", "charizardite_y", "mewtwonite_x", "mewtwonite_y")) {
            var itemId = Identifier.parse("mega_showdown:" + item);
            if (BuiltInRegistries.ITEM.getValue(itemId) == Items.AIR) {
                throw new AssertionError("Mega mapping exists without its registered stone item: " + itemId);
            }
        }
        context.succeed();
    }

    private static void assertMegaStoneMapping(MegaGimmick mapping, String showdownId, String species, String aspect) {
        if (mapping == null) {
            throw new AssertionError("Missing Mega stone mapping in mega_showdown:mega registry for " + showdownId);
        }
        if (!showdownId.equals(mapping.showdown_id())) {
            throw new AssertionError("Mega stone mapping showdown id mismatch: expected " + showdownId
                    + ", found " + mapping.showdown_id());
        }
        if (!mapping.pokemons().contains(species)) {
            throw new AssertionError("Mega stone mapping " + showdownId + " does not allow species " + species
                    + "; allowed=" + mapping.pokemons());
        }
        var aspects = mapping.aspect_conditions().aspectApply().aspects();
        if (!aspects.contains(aspect)) {
            throw new AssertionError("Mega stone mapping " + showdownId + " must apply aspect " + aspect
                    + "; found " + aspects);
        }
    }

    private static void assertFormAndResolver(String speciesName, String formName, String aspect,
            String speciesDirectory, String resolverRelativePath, String expectedModel, String expectedPoser)
            throws IOException {
        Species species = PokemonSpecies.getByName(speciesName);
        if (species == null) {
            throw new AssertionError("Cobblemon species registry is missing " + speciesName
                    + "; Mega form check cannot proceed");
        }
        var form = species.getForms().stream().filter(candidate -> candidate.getName().equals(formName)).findFirst()
                .orElseThrow(() -> new AssertionError("Species " + speciesName + " is missing form " + formName));
        if (!form.getAspects().contains(aspect)) {
            throw new AssertionError("Form " + speciesName + "/" + formName + " is missing expected aspect "
                    + aspect + "; found " + form.getAspects());
        }

        String resolverPath = ASSET_ROOT + "resolvers/" + resolverRelativePath;
        JsonObject resolver = readJsonObject(resolverPath);
        String expectedSpeciesId = "cobblemon:" + speciesName;
        if (!expectedSpeciesId.equals(resolver.get("species").getAsString())) {
            throw new AssertionError("Resolver " + resolverPath + " targets " + resolver.get("species")
                    + " instead of " + expectedSpeciesId);
        }
        JsonObject variation = findVariation(resolver, aspect, resolverPath);

        String modelId = requiredString(variation, "model", resolverPath + " variation " + aspect);
        if (!expectedModel.equals(modelId)) {
            throw new AssertionError("Resolver " + resolverPath + " maps " + aspect + " to model " + modelId
                    + "; expected " + expectedModel);
        }
        assertResourceExists(modelResourcePath(modelId, speciesDirectory), resolverPath + " model reference");

        if (expectedPoser != null) {
            String poserId = requiredString(variation, "poser", resolverPath + " variation " + aspect);
            if (!expectedPoser.equals(pathOf(poserId))) {
                throw new AssertionError("Resolver " + resolverPath + " maps " + aspect + " to poser " + poserId
                        + "; expected cobblemon:" + expectedPoser);
            }
            assertResourceExists(ASSET_ROOT + "posers/" + speciesDirectory + "/" + expectedPoser + ".json",
                    resolverPath + " poser reference");
        }

        for (String textureId : textureReferences(variation)) {
            assertResourceExists(textureResourcePath(textureId), resolverPath + " texture reference for " + aspect);
        }
    }

    private static JsonObject findVariation(JsonObject resolver, String aspect, String resolverPath) {
        JsonArray variations = resolver.getAsJsonArray("variations");
        if (variations == null) {
            throw new AssertionError("Resolver has no variations array: " + resolverPath);
        }
        for (JsonElement element : variations) {
            if (!element.isJsonObject()) continue;
            JsonArray aspects = element.getAsJsonObject().getAsJsonArray("aspects");
            if (aspects != null && aspects.asList().stream().anyMatch(value -> value.getAsString().equals(aspect))) {
                return element.getAsJsonObject();
            }
        }
        throw new AssertionError("Resolver " + resolverPath + " has no variation for form aspect " + aspect);
    }

    private static List<String> textureReferences(JsonElement element) {
        var references = new java.util.ArrayList<String>();
        collectTextureReferences(element, references);
        return references.stream().distinct().toList();
    }

    private static void collectTextureReferences(JsonElement element, List<String> references) {
        if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                collectTextureReferences(entry.getValue(), references);
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) collectTextureReferences(child, references);
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String value = element.getAsString();
            if (value.startsWith("cobblemon:textures/")) references.add(value);
        }
    }

    private static String modelResourcePath(String modelId, String speciesDirectory) {
        String modelName = pathOf(modelId);
        if (modelName.endsWith(".geo")) modelName = modelName.substring(0, modelName.length() - 4);
        return ASSET_ROOT + "models/" + speciesDirectory + "/" + modelName + ".geo.json";
    }

    private static String textureResourcePath(String textureId) {
        String resourcePath = "assets/" + namespaceOf(textureId) + "/" + pathOf(textureId);
        return resourcePath.endsWith(".png") ? resourcePath : resourcePath + ".png";
    }

    private static String namespaceOf(String resourceId) {
        int separator = resourceId.indexOf(':');
        return separator < 0 ? "minecraft" : resourceId.substring(0, separator);
    }

    private static String pathOf(String resourceId) {
        int separator = resourceId.indexOf(':');
        return separator < 0 ? resourceId : resourceId.substring(separator + 1);
    }

    private static String requiredString(JsonObject object, String key, String context) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive() || !object.getAsJsonPrimitive(key).isString()) {
            throw new AssertionError("Missing string field '" + key + "' in " + context);
        }
        return object.get(key).getAsString();
    }

    private static JsonObject readJsonObject(String resourcePath) throws IOException {
        try (InputStream stream = MegaShowdownDataGameTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) throw new AssertionError("Missing Mega form resource " + resourcePath);
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonElement json = JsonParser.parseReader(reader);
                if (!json.isJsonObject()) throw new AssertionError("Expected JSON object at " + resourcePath);
                return json.getAsJsonObject();
            }
        }
    }

    private static void assertResourceExists(String resourcePath, String referenceContext) {
        try (InputStream stream = MegaShowdownDataGameTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new AssertionError("Missing asset " + resourcePath + " referenced by " + referenceContext);
            }
        } catch (IOException exception) {
            throw new AssertionError("Could not read asset " + resourcePath + " referenced by " + referenceContext,
                    exception);
        }
    }

    @Override
    public void invokeTestMethod(GameTestHelper context, Method method) throws ReflectiveOperationException {
        method.invoke(this, context);
    }
}

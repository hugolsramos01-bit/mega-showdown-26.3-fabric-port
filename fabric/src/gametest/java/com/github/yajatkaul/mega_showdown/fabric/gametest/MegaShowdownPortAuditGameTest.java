package com.github.yajatkaul.mega_showdown.fabric.gametest;

import com.github.yajatkaul.mega_showdown.block.MegaShowdownBlocks;
import com.github.yajatkaul.mega_showdown.block.custom.MaxMushroomBlock;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.components.MegaShowdownDataComponents;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import com.github.yajatkaul.mega_showdown.item.custom.tera.LikosPendant;
import com.github.yajatkaul.mega_showdown.utils.ShowdownPatcher;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/** Runtime regression coverage for the four fixes recorded in the 26.3 port audit. */
public final class MegaShowdownPortAuditGameTest {
    @GameTest
    public void migratedLootPreservesSilkTouchAndMushroomStages(GameTestHelper context) {
        BlockPos pos = BlockPos.ZERO;
        BlockState keyOre = MegaShowdownBlocks.KEYSTONE_ORE.get().defaultBlockState();
        assertSingleDrop(context, "mega_showdown:blocks/keystone_ore", keyOre, ItemStack.EMPTY, pos,
                "mega_showdown:keystone", 1);

        ItemStack silkTouchPick = new ItemStack(Items.DIAMOND_PICKAXE);
        silkTouchPick.enchant(context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        assertSingleDrop(context, "mega_showdown:blocks/keystone_ore", keyOre, silkTouchPick, pos,
                "mega_showdown:keystone_ore", 1);

        BlockState fireOre = MegaShowdownBlocks.MEGA_METEORID_FIRE_ORE.get().defaultBlockState();
        assertSingleDrop(context, "mega_showdown:blocks/mega_meteorid_fire_ore", fireOre,
                new ItemStack(Items.DIAMOND_PICKAXE), pos, "cobblemon:fire_stone", 1);

        for (int age : List.of(0, 1)) {
            var drops = drops(context, "mega_showdown:blocks/max_mushroom",
                    MegaShowdownBlocks.MAX_MUSHROOM.get().defaultBlockState().setValue(MaxMushroomBlock.AGE, age),
                    ItemStack.EMPTY, pos);
            if (!drops.isEmpty()) throw new AssertionError("Max Mushroom age " + age + " must not drop an item: " + drops);
        }
        assertSingleDrop(context, "mega_showdown:blocks/max_mushroom",
                MegaShowdownBlocks.MAX_MUSHROOM.get().defaultBlockState().setValue(MaxMushroomBlock.AGE, 2),
                ItemStack.EMPTY, pos, "mega_showdown:max_mushroom", 1);
        assertSingleDrop(context, "mega_showdown:blocks/max_mushroom",
                MegaShowdownBlocks.MAX_MUSHROOM.get().defaultBlockState().setValue(MaxMushroomBlock.AGE, 3),
                ItemStack.EMPTY, pos, "mega_showdown:max_mushroom", 3);
        context.succeed();
    }

    @GameTest
    public void maxMushroomWorldgenRetainsPatchSpreadAndAirFilter(GameTestHelper context) throws IOException {
        JsonObject feature = readJson("data/mega_showdown/worldgen/feature/max_mushroom.json");
        if (!"minecraft:simple_block".equals(feature.get("type").getAsString())
                || !"mega_showdown:max_mushroom".equals(feature.getAsJsonObject("to_place").get("id").getAsString())) {
            throw new AssertionError("Max Mushroom feature is not configured to place the mushroom block: " + feature);
        }
        JsonObject placedFeature = readJson("data/mega_showdown/worldgen/placed_feature/max_mushroom_placed_key.json");
        var placements = placedFeature.getAsJsonArray("placement");
        JsonObject retries = placements.asList().stream().map(element -> element.getAsJsonObject())
                .filter(element -> "minecraft:count".equals(element.get("type").getAsString())
                        && element.get("count").getAsInt() == 6)
                .findFirst().orElseThrow(() -> new AssertionError("Max Mushroom feature must make six attempts per origin"));
        JsonObject offset = placements.asList().stream().map(element -> element.getAsJsonObject())
                .filter(element -> "minecraft:offset".equals(element.get("type").getAsString()))
                .findFirst().orElseThrow(() -> new AssertionError("Max Mushroom feature lost its local offset spread"));
        if (retries == null || offset.getAsJsonObject("x").get("min_inclusive").getAsInt() != -3
                || offset.getAsJsonObject("x").get("max_inclusive").getAsInt() != 3
                || offset.getAsJsonObject("y").get("min_inclusive").getAsInt() != -2
                || offset.getAsJsonObject("y").get("max_inclusive").getAsInt() != 2
                || offset.getAsJsonObject("z").get("min_inclusive").getAsInt() != -3
                || offset.getAsJsonObject("z").get("max_inclusive").getAsInt() != 3) {
            throw new AssertionError("Max Mushroom attempts must retain the original xz±3/y±2 spread: " + placedFeature);
        }
        JsonObject filter = placements.asList().stream().map(element -> element.getAsJsonObject())
                .filter(element -> "minecraft:block_predicate_filter".equals(element.get("type").getAsString()))
                .map(element -> element.getAsJsonObject("predicate"))
                .findFirst().orElseThrow(() -> new AssertionError("Max Mushroom placements need an air-only filter"));
        if (!"minecraft:matching_blocks".equals(filter.get("type").getAsString())
                || !"minecraft:air".equals(filter.get("blocks").getAsString())) {
            throw new AssertionError("Max Mushroom placement must be restricted to air: " + placedFeature);
        }
        context.succeed();
    }

    @GameTest
    public void showdownPatchIsReappliedForUpdatedBaseOrChangedPatchedFiles(GameTestHelper context) throws IOException {
        boolean previousAutoUpdate = MegaShowdownConfig.msdPatchAutoUpdate;
        Path testRoot = Files.createTempDirectory("mega-showdown-patcher-test-");
        try {
            MegaShowdownConfig.msdPatchAutoUpdate = true;
            Files.createDirectories(testRoot.resolve("sim"));
            Files.writeString(testRoot.resolve("showdown.json"), "{\"showdownVersion\":18}", StandardCharsets.UTF_8);
            Files.writeString(testRoot.resolve("MSDPatch.json"), "{\"version\":\"1.3.3\"}", StandardCharsets.UTF_8);
            Path patchedBattleActions = testRoot.resolve("sim/battle-actions.js");
            Files.writeString(patchedBattleActions, "unpatched base script", StandardCharsets.UTF_8);

            ShowdownPatcher.patch(testRoot);
            assertPatchedResource(patchedBattleActions, "/assets/mega_showdown/showdown/battle-actions.js");

            Files.writeString(testRoot.resolve("showdown.json"), "{\"showdownVersion\":19}", StandardCharsets.UTF_8);
            Files.writeString(patchedBattleActions, "new base version script", StandardCharsets.UTF_8);
            ShowdownPatcher.patch(testRoot);
            assertPatchedResource(patchedBattleActions, "/assets/mega_showdown/showdown/battle-actions.js");
            JsonObject marker = JsonParser.parseString(Files.readString(testRoot.resolve("MSDPatch.json"))).getAsJsonObject();
            if (!"19".equals(marker.get("showdownVersion").getAsString())) {
                throw new AssertionError("Patch marker did not record the updated embedded Showdown version: " + marker);
            }

            Files.writeString(patchedBattleActions, "modified patched file", StandardCharsets.UTF_8);
            ShowdownPatcher.patch(testRoot);
            assertPatchedResource(patchedBattleActions, "/assets/mega_showdown/showdown/battle-actions.js");
        } finally {
            MegaShowdownConfig.msdPatchAutoUpdate = previousAutoUpdate;
            deleteTree(testRoot);
        }
        context.succeed();
    }

    @GameTest
    public void showdownPatchFailureRollsBackEveryInstalledFile(GameTestHelper context) throws IOException {
        boolean previousAutoUpdate = MegaShowdownConfig.msdPatchAutoUpdate;
        Path testRoot = Files.createTempDirectory("mega-showdown-patcher-rollback-");
        try {
            MegaShowdownConfig.msdPatchAutoUpdate = true;
            Files.createDirectories(testRoot.resolve("sim"));
            Files.createDirectories(testRoot.resolve("data/mods"));
            Files.writeString(testRoot.resolve("showdown.json"), "{\"showdownVersion\":18}", StandardCharsets.UTF_8);
            Path originalMoves = testRoot.resolve("data/moves.js");
            Path originalActions = testRoot.resolve("sim/battle-actions.js");
            Files.writeString(originalMoves, "preexisting moves", StandardCharsets.UTF_8);
            Files.writeString(originalActions, "preexisting battle actions", StandardCharsets.UTF_8);
            Files.writeString(testRoot.resolve("data/mods/cobblemon"), "not a directory", StandardCharsets.UTF_8);

            boolean failedClearly = false;
            try {
                ShowdownPatcher.patch(testRoot);
            } catch (IllegalStateException expected) {
                failedClearly = expected.getMessage().contains("battle startup is blocked");
            }
            if (!failedClearly) throw new AssertionError("Patch failure did not block startup with a clear diagnostic");
            if (!"preexisting moves".equals(Files.readString(originalMoves))
                    || !"preexisting battle actions".equals(Files.readString(originalActions))) {
                throw new AssertionError("Failed patch installation left a mixed set of scripts");
            }
            if (Files.exists(testRoot.resolve("MSDPatch.json"))) {
                throw new AssertionError("Failed patch installation wrote a success marker");
            }
        } finally {
            MegaShowdownConfig.msdPatchAutoUpdate = previousAutoUpdate;
            deleteTree(testRoot);
        }
        context.succeed();
    }

    @GameTest
    public void likosPendantUsesConfiguredSecondsAndKeepsSpentTime(GameTestHelper context) {
        int previousDuration = MegaShowdownConfig.likoPendentDuration;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        LikosPendant pendant = (LikosPendant) MegaShowdownItems.LIKOS_PENDANT.get();
        var durationComponent = MegaShowdownDataComponents.LIKO_PENDANT_TICK_COMPONENT.get();
        try {
            MegaShowdownConfig.likoPendentDuration = 2_000;

            ItemStack newPendant = new ItemStack(pendant);
            pendant.inventoryTick(newPendant, context.getLevel(), player, EquipmentSlot.MAINHAND);
            if (newPendant.get(durationComponent) != 1_999) {
                throw new AssertionError("New Pendant should start from configured 100 seconds; remaining ticks="
                        + newPendant.get(durationComponent));
            }

            ItemStack oldDefaultPendant = new ItemStack(pendant);
            oldDefaultPendant.set(durationComponent, 72_000);
            pendant.inventoryTick(oldDefaultPendant, context.getLevel(), player, EquipmentSlot.MAINHAND);
            if (oldDefaultPendant.get(durationComponent) != 1_999) {
                throw new AssertionError("Unspent legacy default Pendant should adopt the loaded duration");
            }

            ItemStack spentPendant = new ItemStack(pendant);
            spentPendant.set(durationComponent, 1_500);
            pendant.inventoryTick(spentPendant, context.getLevel(), player, EquipmentSlot.MAINHAND);
            if (spentPendant.get(durationComponent) != 1_499) {
                throw new AssertionError("Changing the config must preserve a Pendant's remaining stored time");
            }
        } finally {
            MegaShowdownConfig.likoPendentDuration = previousDuration;
        }
        context.succeed();
    }

    private static void assertSingleDrop(GameTestHelper context, String tableId, BlockState state, ItemStack tool,
            BlockPos pos, String expectedItemId, int expectedCount) {
        List<ItemStack> drops = drops(context, tableId, state, tool, pos);
        int matchingCount = drops.stream()
                .filter(stack -> expectedItemId.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))
                .mapToInt(ItemStack::getCount).sum();
        if (drops.size() != 1 || matchingCount != expectedCount) {
            throw new AssertionError("Expected " + expectedCount + " x " + expectedItemId + " from " + tableId + ", got " + drops);
        }
    }

    private static List<ItemStack> drops(GameTestHelper context, String tableId, BlockState state, ItemStack tool, BlockPos pos) {
        LootParams params = new LootParams.Builder(context.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool)
                .create(LootContextParamSets.BLOCK);
        var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(tableId));
        LootTable table = context.getLevel().getServer().reloadableRegistries().getLootTable(key);
        return table.getRandomItems(params);
    }

    private static JsonObject readJson(String path) throws IOException {
        try (InputStream input = MegaShowdownPortAuditGameTest.class.getClassLoader().getResourceAsStream(path)) {
            if (input == null) throw new AssertionError("Missing resource " + path);
            return JsonParser.parseReader(new java.io.InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void assertPatchedResource(Path target, String resourcePath) throws IOException {
        try (InputStream input = MegaShowdownPortAuditGameTest.class.getResourceAsStream(resourcePath)) {
            if (input == null) throw new AssertionError("Missing packaged patch resource " + resourcePath);
            byte[] expected = input.readAllBytes();
            if (!java.util.Arrays.equals(expected, Files.readAllBytes(target))) {
                throw new AssertionError("Patch target does not match the packaged file: " + target);
            }
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}

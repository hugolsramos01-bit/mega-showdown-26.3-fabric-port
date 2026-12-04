package com.github.yajatkaul.mega_showdown.fabric.gametest;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class MegaShowdownItemModelsClientGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        if (!System.getProperty("mega_showdown.clientFocus", "").equals("items")) return;
        context.waitForScreen(TitleScreen.class);
        try (var world = context.worldBuilder().create()) {
        context.runOnClient(client -> {
            var missing = client.getModelManager().getItemModel(Identifier.parse("mega_showdown:missing_audit_item"));
            var failures = new ArrayList<String>();
            int count = 0;
            for (var item : BuiltInRegistries.ITEM) {
                var id = BuiltInRegistries.ITEM.getKey(item);
                if (!id.getNamespace().equals("mega_showdown")) continue;
                count++;
                var model = item.getDefaultInstance().get(DataComponents.ITEM_MODEL);
                if (model == null || client.getModelManager().getItemModel(model) == missing) failures.add(id.toString());
            }
            if (!failures.isEmpty()) throw new AssertionError("Registered Mega Showdown items without baked models: " + failures);
            System.out.println("[Mega item test] all " + count + " registered item models baked without missing-model fallback");
        });
            var server = world.getServer();
            server.runCommand("gamemode creative @a");
            server.runCommand("give @a mega_showdown:mewtwonite_x");
            server.runCommand("give @a mega_showdown:soul_dew");
            server.runCommand("give @a mega_showdown:mewtwonite_y");
            server.runCommand("give @a mega_showdown:abomasite");
            context.waitFor(client -> client.player != null && !client.player.getInventory().getItem(3).isEmpty(), 400);
            context.waitTicks(30);
            context.takeScreenshot("mega-itemfix1-hotbar-and-hand");
            server.runCommand("gamemode survival @a");
            context.waitTicks(5);
            context.runOnClient(client -> client.setScreenAndShow(new InventoryScreen(client.player)));
            context.waitTicks(20);
            context.takeScreenshot("mega-itemfix1-inventory");
            context.runOnClient(client -> client.gui.setScreen(null));
        }
        System.out.println("[Mega item test] reported items rendered in hand, hotbar and inventory");
    }
}

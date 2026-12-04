package com.github.yajatkaul.mega_showdown.fabric;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.MegaShowdownClient;
import com.github.yajatkaul.mega_showdown.block.MegaShowdownBlockEntities;
import com.github.yajatkaul.mega_showdown.block.MegaShowdownBlocks;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.MegaStoneStandRenderer;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.PedestalBlockEntityRenderer;
import com.github.yajatkaul.mega_showdown.block.block_entity.renderer.WishingStarRenderer;
import com.github.yajatkaul.mega_showdown.render.ItemRenderingLoader;
import com.github.yajatkaul.mega_showdown.render.LayerDataLoader;
import com.github.yajatkaul.mega_showdown.render.TeraMapLoader;
import com.github.yajatkaul.mega_showdown.screen.MegaShowdownMenuTypes;
import com.github.yajatkaul.mega_showdown.screen.custom.screen.TeraPouchScreen;
import com.github.yajatkaul.mega_showdown.screen.custom.screen.ZygardeCubeScreen;
import dev.architectury.registry.ReloadListenerRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public final class MegaShowdownFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new ItemRenderingLoader(),
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "item_rendering"));
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new LayerDataLoader(),
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "layer_data"));
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new TeraMapLoader(),
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "tera_map"));

        MenuScreens.register(MegaShowdownMenuTypes.ZYGARDE_CUBE_MENU.get(), ZygardeCubeScreen::new);
        MenuScreens.register(MegaShowdownMenuTypes.TERA_POUCH_MENU.get(), TeraPouchScreen::new);

        MegaShowdownClient.init();

        ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "gyaradosjumpingmega"),
                FabricLoader.getInstance().getModContainer(MegaShowdown.MOD_ID).orElseThrow(),
                Component.translatable("message.mega_showdown.gyrados_jump_mega"),
                ResourcePackActivationType.NORMAL
        );

        ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "regionbiasmsd"),
                FabricLoader.getInstance().getModContainer(MegaShowdown.MOD_ID).orElseThrow(),
                Component.translatable("message.mega_showdown.region_bias_msd"),
                ResourcePackActivationType.NORMAL
        );

        BlockEntityRenderers.register(MegaShowdownBlockEntities.PEDESTAL_BLOCK_ENTITY.get(), PedestalBlockEntityRenderer::new);
        BlockEntityRenderers.register(MegaShowdownBlockEntities.MEGA_STONE_STAND_BLOCK_ENTITY.get(), MegaStoneStandRenderer::new);
        BlockEntityRenderers.register(MegaShowdownBlockEntities.WISHINGSTAR_BLOCK_ENTITY.get(), WishingStarRenderer::new);

    }
}

package com.github.yajatkaul.mega_showdown.item;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import dev.architectury.extensions.injected.InjectedItemPropertiesExtension;
import dev.architectury.registry.registries.DeferredSupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public final class MegaShowdownItemProperties {
    private static final ThreadLocal<ResourceKey<Item>> CURRENT_ITEM_ID = new ThreadLocal<>();

    private MegaShowdownItemProperties() {
    }

    public static Item.Properties withTab(
            Item.Properties properties,
            DeferredSupplier<CreativeModeTab> tab
    ) {
        ResourceKey<Item> itemId = CURRENT_ITEM_ID.get();
        if (itemId != null) {
            properties.setId(itemId);
        }
        return ((InjectedItemPropertiesExtension) (Object) properties).arch$tab(tab);
    }

    public static Item.Properties forItem(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, name)));
    }

    public static <T> T withCurrentItemId(String name, Supplier<T> factory) {
        ResourceKey<Item> previous = CURRENT_ITEM_ID.get();
        CURRENT_ITEM_ID.set(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, name)));
        try {
            return factory.get();
        } finally {
            if (previous == null) {
                CURRENT_ITEM_ID.remove();
            } else {
                CURRENT_ITEM_ID.set(previous);
            }
        }
    }
}

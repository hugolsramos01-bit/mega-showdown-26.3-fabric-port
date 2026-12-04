package com.github.yajatkaul.mega_showdown.screen;

import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.screen.custom.handler.TeraPouchScreenHandler;
import com.github.yajatkaul.mega_showdown.screen.custom.handler.ZygardeCubesScreenHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.BiFunction;
import java.util.function.Supplier;

public class MegaShowdownMenuTypes {
    private static <T extends AbstractContainerMenu> Supplier<MenuType<T>> registerMenuType(
            String name,
            BiFunction<Integer, Inventory, T> factory
    ) {
        MenuType<T> menuType = MenuType.register(
                MegaShowdown.MOD_ID + ":" + name,
                (syncId, inventory) -> factory.apply(syncId, inventory)
        );
        return () -> menuType;
    }

    public static void register() {
        // Loading this class registers its menu types through MenuType.register.
    }

    public static final Supplier<MenuType<ZygardeCubesScreenHandler>> ZYGARDE_CUBE_MENU =
            registerMenuType("zygade_menu", ZygardeCubesScreenHandler::new);

    public static final Supplier<MenuType<TeraPouchScreenHandler>> TERA_POUCH_MENU =
            registerMenuType("tera_pouch", TeraPouchScreenHandler::new);
}

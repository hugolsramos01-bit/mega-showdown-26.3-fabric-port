package com.github.yajatkaul.mega_showdown.item.custom.form_change;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.api.codec.Effect;
import com.github.yajatkaul.mega_showdown.block.MegaShowdownBlocks;
import com.github.yajatkaul.mega_showdown.components.InventoryStorage;
import com.github.yajatkaul.mega_showdown.components.MegaShowdownDataComponents;
import com.github.yajatkaul.mega_showdown.components.PokemonStorge;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import com.github.yajatkaul.mega_showdown.item.custom.ToolTipItem;
import com.github.yajatkaul.mega_showdown.screen.custom.handler.ZygardeCubesScreenHandler;
import com.github.yajatkaul.mega_showdown.utils.PlayerUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.cobblemon.mod.common.util.CobblemonInteractionResults;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class ZygardeCube extends ToolTipItem {
    public ZygardeCube(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide() || player.isCrouching()) {
            return CobblemonInteractionResults.INSTANCE.pass(stack);
        }

        EntityHitResult hitResult = PlayerUtils.getEntityLookingAt(player, 4.5f);

        Entity entity = null;
        if (hitResult != null) {
            entity = hitResult.getEntity();
        }
        RegistryAccess registryAccess = level.registryAccess();

        PokemonStorge pokemonStorge = stack.getOrDefault(MegaShowdownDataComponents.POKEMON_STORAGE.get(), PokemonStorge.defaultStorage());
        Pokemon storedPokemon = pokemonStorge.getPokemon(registryAccess);

        PlayerPartyStore playerPartyStore = Cobblemon.INSTANCE.getStorage().getParty((ServerPlayer) player);

        if (entity instanceof PokemonEntity pokemonEntity) {
            Pokemon pokemon = pokemonEntity.getPokemon();

            if (pokemonEntity.isBattling() || pokemonEntity.getTethering() != null || pokemon.getPersistentData().contains("form_changing")) {
                return CobblemonInteractionResults.INSTANCE.pass(stack);
            }

            if (pokemon.getAspects().contains("core-percent")) {
                InventoryStorage inventoryStorage = stack.getOrDefault(MegaShowdownDataComponents.INVENTORY.get(), InventoryStorage.defaultStorage(2));
                SimpleContainer inventory = inventoryStorage.getInventory(registryAccess);

                if (inventory.getItem(1).getCount() >= 5) {
                    player.sendOverlayMessage(Component.translatable("message.mega_showdown.cube_core_full")
                            .withStyle(ChatFormatting.RED));
                    return CobblemonInteractionResults.INSTANCE.pass(stack);
                }
                int count = inventory.getItem(1).getCount() + 1;
                ItemStack newStack = new ItemStack(MegaShowdownItems.ZYGARDE_CORE.get(), count);
                inventory.setItem(1, newStack);

                stack.set(MegaShowdownDataComponents.INVENTORY.get(), inventoryStorage.save(registryAccess, inventory));

                if (pokemon.isPlayerOwned()) {
                    Cobblemon.INSTANCE.getStorage().getParty(pokemon.getOwnerPlayer()).remove(pokemon);
                } else {
                    entity.discard();
                }

                return CobblemonInteractionResults.INSTANCE.success(stack);
            }

            if (pokemon.getOwnerPlayer() != player) {
                return CobblemonInteractionResults.INSTANCE.pass(stack);
            }

            if (pokemon.getSpecies().getName().equals("Zygarde")) {
                if (!pokemon.getAspects().contains("power-construct")) {
                    if (storedPokemon != null) {
                        player.sendOverlayMessage(Component.translatable("message.mega_showdown.cube_full")
                                .withStyle(ChatFormatting.RED));
                        return CobblemonInteractionResults.INSTANCE.pass(stack);
                    }
                    stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.mega_showdown.zygarde_cube.full"));
                    stack.set(MegaShowdownDataComponents.POKEMON_STORAGE.get(), pokemonStorge.save(registryAccess, pokemon));
                    playerPartyStore.remove(pokemon);
                    return CobblemonInteractionResults.INSTANCE.success(stack);
                } else {
                    if (pokemon.getAspects().contains("10-percent")) {
                        Effect.getEffect("mega_showdown:end_rod").applyEffects(pokemon, List.of("percent_cells=50"), Optional.empty(), null);
                        return CobblemonInteractionResults.INSTANCE.success(stack);
                    } else if (pokemon.getAspects().contains("50-percent")) {
                        Effect.getEffect("mega_showdown:end_rod").applyEffects(pokemon, List.of("percent_cells=10"), Optional.empty(), null);
                        return CobblemonInteractionResults.INSTANCE.success(stack);
                    }
                }
            }
        } else {
            BlockHitResult blockHitResult = PlayerUtils.getBlockLookingAt(player, 4.5f);

            if (storedPokemon != null) {
                playerPartyStore.add(storedPokemon);
                stack.remove(MegaShowdownDataComponents.POKEMON_STORAGE.get());
                stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.mega_showdown.zygarde_cube.empty"));

                return CobblemonInteractionResults.INSTANCE.success(stack);
            } else if (blockHitResult.getType() == HitResult.Type.BLOCK &&
                    level.getBlockState(blockHitResult.getBlockPos()).is(MegaShowdownBlocks.REASSEMBLY_UNIT.get())) {
                return CobblemonInteractionResults.INSTANCE.pass(stack);
            } else {
                player.openMenu(
                        new SimpleMenuProvider(
                                (id, playerInventory, playerEntity) ->
                                        new ZygardeCubesScreenHandler(id, playerInventory, stack, level),
                                Component.translatable("menu.zygade_cube")
                        )
                );
                return CobblemonInteractionResults.INSTANCE.success(stack);
            }
        }

        return CobblemonInteractionResults.INSTANCE.pass(stack);
    }
}

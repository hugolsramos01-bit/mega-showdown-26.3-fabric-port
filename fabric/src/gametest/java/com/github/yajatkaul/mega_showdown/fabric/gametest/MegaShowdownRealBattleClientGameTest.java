package com.github.yajatkaul.mega_showdown.fabric.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.battle.BattleGUI;
import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleGeneralActionSelection;
import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleMoveSelection;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.properties.AspectPropertyType;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.gimmick.GimmickTurnCheck;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Real screen events -> network actions -> Showdown turns -> victory and party cleanup. */
@SuppressWarnings("UnstableApiUsage")
public final class MegaShowdownRealBattleClientGameTest implements FabricClientGameTest {
    private record Scenario(ShowdownMoveset.Gimmick gimmick, Item heldItem, String logMarker) {}

    @Override
    public void runTest(ClientGameTestContext context) {
        String focus = System.getProperty("mega_showdown.clientFocus", "");
        if (focus.equals("contract") || focus.equals("items")) return;
        var failures = new ArrayList<Throwable>();
        for (var scenario : new Scenario[] {
                new Scenario(ShowdownMoveset.Gimmick.MEGA_EVOLUTION, MegaShowdownItems.CHARIZARDITE_X.get(), "|-mega|"),
                new Scenario(ShowdownMoveset.Gimmick.Z_POWER, MegaShowdownItems.NORMALIUM_Z.get(), "|-zpower|"),
                new Scenario(ShowdownMoveset.Gimmick.DYNAMAX, null, "Dynamax"),
                new Scenario(ShowdownMoveset.Gimmick.TERASTALLIZATION, null, "|-terastallize|"),
                new Scenario(ShowdownMoveset.Gimmick.ULTRA_BURST, MegaShowdownItems.ULTRANECROZIUM_Z.get(), "|-burst|")
        }) {
            if (focus.startsWith("real:") && !focus.substring(5).equals(scenario.gimmick().name())) continue;
            try {
                verify(context, scenario);
            } catch (AssertionError | RuntimeException failure) {
                failures.add(new AssertionError("Real GUI battle failed: " + scenario.gimmick(), failure));
                failure.printStackTrace();
            }
        }
        if (!failures.isEmpty()) {
            var failure = new AssertionError(failures.size() + " real gimmick client scenario(s) failed");
            failures.forEach(failure::addSuppressed);
            throw failure;
        }
    }

    private static void verify(ClientGameTestContext context, Scenario scenario) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            var battle = new PokemonBattle[1];
            var pokemon = new Pokemon[1];
            var originalSlot = new Pokemon[1];
            var wildId = new UUID[1];
            var originalOffhand = new ItemStack[1];
            var originalKeys = new HashSet<net.minecraft.resources.Identifier>();
            var originalAspects = new HashSet<String>();
            var flags = new boolean[5];
            var scale = new float[1];
            var configured = new boolean[1];
            try {
                world.getServer().computeOnServer(server -> {
                    var player = world.getConnection().getServerPlayer();
                    var party = Cobblemon.INSTANCE.getStorage().getParty(player);
                    originalSlot[0] = party.get(0);
                    originalOffhand[0] = player.getOffhandItem().copy();
                    originalKeys.addAll(Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player).getKeyItems());
                    flags[0] = MegaShowdownConfig.mega;
                    flags[1] = MegaShowdownConfig.zMoves;
                    flags[2] = MegaShowdownConfig.dynamax;
                    flags[3] = MegaShowdownConfig.dynamaxAnywhere;
                    flags[4] = MegaShowdownConfig.terastallization;
                    configured[0] = true;
                    MegaShowdownConfig.mega = MegaShowdownConfig.zMoves = MegaShowdownConfig.dynamax =
                            MegaShowdownConfig.dynamaxAnywhere = MegaShowdownConfig.terastallization = true;
                    boolean ultra = scenario.gimmick() == ShowdownMoveset.Gimmick.ULTRA_BURST;
                    pokemon[0] = PokemonProperties.Companion.parse(ultra ? "necrozma level=100" : "charizard level=100").create(player);
                    if (ultra) AspectPropertyType.INSTANCE.fromString("dusk-fusion").apply(pokemon[0]);
                    originalAspects.addAll(pokemon[0].getAspects());
                    scale[0] = pokemon[0].getScaleModifier();
                    pokemon[0].getMoveSet().clear();
                    pokemon[0].getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy(ultra ? "splash" : "growl").create());
                    pokemon[0].getMoveSet().setMove(1, Moves.INSTANCE.getByNameOrDummy(ultra ? "photongeyser" : "quickattack").create());
                    pokemon[0].heal();
                    if (scenario.heldItem() != null) pokemon[0].swapHeldItem(new ItemStack(scenario.heldItem()), false, false);
                    if (originalSlot[0] != null) party.set(0, pokemon[0]);
                    else if (!party.add(pokemon[0])) throw new AssertionError("Could not populate the real GUI party");
                    player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(MegaShowdownItems.OMNI_RING.get()));
                    GimmickTurnCheck.check(player);
                    var wild = PokemonProperties.Companion.parse("magikarp level=1").createEntity(player.level());
                    wild.getPokemon().getMoveSet().clear();
                    wild.getPokemon().getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
                    wild.setPos(player.position().add(4, 0, 0));
                    if (!player.level().addFreshEntity(wild)) throw new AssertionError("Could not spawn the real GUI target");
                    wildId[0] = wild.getUUID();
                    return null;
                });
                world.getConnection().waitForClientboundEntityUpdates(CobblemonEntities.POKEMON);
                context.waitFor(client -> client.level.getEntity(wildId[0]) instanceof com.cobblemon.mod.common.entity.pokemon.PokemonEntity, 100);
                world.getServer().computeOnServer(server -> {
                    var player = world.getConnection().getServerPlayer();
                    var wild = (com.cobblemon.mod.common.entity.pokemon.PokemonEntity) player.level().getEntity(wildId[0]);
                    if (wild == null || wild.getPokemon().getEntity() != wild)
                        throw new AssertionError("Wild target did not finish entity-state initialization");
                    var start = BattleBuilder.INSTANCE.pve(player, wild);
                    if (!(start instanceof SuccessfulBattleStart success)) throw new AssertionError("Real battle start rejected: " + start);
                    battle[0] = success.getBattle();
                    return null;
                });
                world.getConnection().waitForClientboundEntityUpdates(CobblemonEntities.POKEMON);
                context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                        && gui.getCurrentActionSelection() instanceof BattleGeneralActionSelection
                        && CobblemonClient.INSTANCE.getBattle() != null && CobblemonClient.INSTANCE.getBattle().getMustChoose(), 500);
                chooseMove(context, scenario.gimmick(), 0);
                waitServer(context, world, "gimmick turn and next request: " + scenario.gimmick(), () -> {
                    String log = String.join("\n", battle[0].getBattleLog());
                    return log.contains(scenario.logMarker()) && log.contains("|turn|2");
                });
                context.takeScreenshot("real-battle-" + scenario.gimmick().name().toLowerCase(java.util.Locale.ROOT));
                context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                        && gui.getCurrentActionSelection() instanceof BattleGeneralActionSelection
                        && CobblemonClient.INSTANCE.getBattle() != null && CobblemonClient.INSTANCE.getBattle().getMustChoose(), 500);
                if (scenario.gimmick() != ShowdownMoveset.Gimmick.DYNAMAX) {
                    context.computeOnClient(client -> {
                        var request = CobblemonClient.INSTANCE.getBattle().getFirstUnansweredRequest();
                        if (request.getMoveSet().getGimmicks().contains(scenario.gimmick()))
                            throw new AssertionError("Consumed gimmick was offered a second time: " + scenario.gimmick());
                        return null;
                    });
                }
                chooseMove(context, null, 1);
                waitServer(context, world, "victory and automatic reversion: " + scenario.gimmick(), () -> {
                    String log = String.join("\n", battle[0].getBattleLog());
                    return log.contains("|win|" + world.getConnection().getServerPlayer().getUUID())
                            && BattleRegistry.getBattle(battle[0].getBattleId()) == null
                            && sameAspectsIgnoringCobblemonSentinel(pokemon[0].getAspects(), originalAspects)
                            && !pokemon[0].getPersistentData().contains("battle_end_revert")
                            && !pokemon[0].getPersistentData().getBooleanOr("is_max", false)
                            && !pokemon[0].getPersistentData().getBooleanOr("is_tera", false)
                            && Math.abs(pokemon[0].getScaleModifier() - scale[0]) < 0.0001F;
                });
                context.waitFor(client -> CobblemonClient.INSTANCE.getBattle() == null, 400);
                System.out.println("[Mega Showdown E2E] PASS " + scenario.gimmick() + ": real GUI/network, Showdown turn, victory and party reversion");
            } catch (AssertionError | RuntimeException failure) {
                if (battle[0] != null) world.getServer().computeOnServer(server -> {
                    printBattleState(battle[0]);
                    System.out.println("[Mega Showdown E2E diagnostic] registered=" + (BattleRegistry.getBattle(battle[0].getBattleId()) != null)
                            + " ended=" + battle[0].getEnded() + " aspects=" + pokemon[0].getAspects() + " expected=" + originalAspects
                            + " scale=" + pokemon[0].getScaleModifier() + " expectedScale=" + scale[0]
                            + " persistent=" + pokemon[0].getPersistentData());
                    return null;
                });
                throw failure;
            } finally {
                world.getServer().computeOnServer(server -> {
                    if (battle[0] != null && BattleRegistry.getBattle(battle[0].getBattleId()) != null) BattleRegistry.closeBattle(battle[0]);
                    var player = world.getConnection().getServerPlayer();
                    if (pokemon[0] != null) {
                        var party = Cobblemon.INSTANCE.getStorage().getParty(player);
                        if (originalSlot[0] != null) party.set(0, originalSlot[0]);
                        else party.remove(pokemon[0]);
                    }
                    if (configured[0]) {
                        player.setItemSlot(EquipmentSlot.OFFHAND, originalOffhand[0]);
                        var keys = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player).getKeyItems();
                        keys.clear(); keys.addAll(originalKeys);
                        MegaShowdownConfig.mega = flags[0]; MegaShowdownConfig.zMoves = flags[1];
                        MegaShowdownConfig.dynamax = flags[2]; MegaShowdownConfig.dynamaxAnywhere = flags[3];
                        MegaShowdownConfig.terastallization = flags[4];
                    }
                    if (wildId[0] != null) {
                        var wild = player.level().getEntity(wildId[0]);
                        if (wild != null) wild.discard();
                    }
                    return null;
                });
            }
        }
    }

    private static void chooseMove(ClientGameTestContext context, ShowdownMoveset.Gimmick gimmick, int index) {
        context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                && gui.getCurrentActionSelection() instanceof BattleGeneralActionSelection
                && CobblemonClient.INSTANCE.getBattle() != null && CobblemonClient.INSTANCE.getBattle().getMustChoose(), 500);
        context.computeOnClient(client -> {
            var gui = (BattleGUI) client.gui.screen();
            var selection = (BattleGeneralActionSelection) gui.getCurrentActionSelection();
            var fight = selection.getTiles().stream().filter(tile -> tile.getResource().equals(BattleGUI.Companion.getFightResource())).findFirst().orElseThrow();
            click(gui, fight.getX() + 8, fight.getY() + 8);
            return null;
        });
        context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                && gui.getCurrentActionSelection() instanceof BattleMoveSelection, 100);
        context.computeOnClient(client -> {
            var gui = (BattleGUI) client.gui.screen();
            var selection = (BattleMoveSelection) gui.getCurrentActionSelection();
            if (gimmick != null) {
                int buttonIndex = selection.getRequest().getMoveSet().getGimmicks().indexOf(gimmick);
                if (buttonIndex < 0) throw new AssertionError("Real server did not offer " + gimmick);
                var button = selection.getGimmickButtons().get(buttonIndex);
                click(gui, button.getX() + 2, button.getY() + 2);
                if (!button.getToggled()) throw new AssertionError("Screen click did not enable " + gimmick);
            }
            var tile = selection.getMoveTiles().get(index);
            click(gui, tile.getX() + 10, tile.getY() + 8);
            return null;
        });
    }

    private static void click(BattleGUI gui, double x, double y) {
        if (!gui.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false))
            throw new AssertionError("Battle screen did not dispatch click at " + x + "," + y);
    }

    private static void waitServer(ClientGameTestContext context, TestSingleplayerContext world, String description, BooleanSupplier condition) {
        for (int tick = 0; tick < 500; tick++) {
            if (world.getServer().computeOnServer(server -> condition.getAsBoolean())) return;
            context.waitTick();
        }
        throw new AssertionError("Timed out waiting for " + description);
    }

    private static void printBattleState(PokemonBattle battle) {
        for (var actor : battle.getActors()) {
            System.out.println("[Mega Showdown E2E diagnostic] " + actor.getShowdownId()
                    + " actor=" + actor.getClass().getSimpleName() + " mustChoose=" + actor.getMustChoose()
                    + " request=" + (actor.getRequest() != null) + " responses=" + actor.getResponses()
                    + " active=" + actor.getActivePokemon().size());
            for (var active : actor.getActivePokemon()) {
                System.out.println("[Mega Showdown E2E diagnostic] alive=" + active.isAlive()
                        + " pokemon=" + active.getBattlePokemon()
                        + " health=" + (active.getBattlePokemon() == null ? null : active.getBattlePokemon().getHealth()));
            }
        }
        var log = battle.getBattleLog();
        System.out.println("[Mega Showdown E2E diagnostic] turn=" + battle.getTurn()
                + " lastLog=" + log.subList(Math.max(0, log.size() - 8), log.size()));
    }

    private static boolean sameAspectsIgnoringCobblemonSentinel(java.util.Set<String> actual, java.util.Set<String> expected) {
        var normalizedActual = new HashSet<>(actual);
        var normalizedExpected = new HashSet<>(expected);
        // Cobblemon may add the default "none" form marker while rebuilding a form after battle.
        normalizedActual.remove("none");
        normalizedExpected.remove("none");
        return normalizedActual.equals(normalizedExpected);
    }
}

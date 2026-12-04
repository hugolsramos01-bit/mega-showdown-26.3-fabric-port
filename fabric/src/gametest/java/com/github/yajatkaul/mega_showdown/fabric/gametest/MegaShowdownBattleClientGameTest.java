package com.github.yajatkaul.mega_showdown.fabric.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.net.messages.client.battle.BattleInitializePacket;
import com.cobblemon.mod.common.net.messages.client.battle.BattleQueueRequestPacket;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.ShowdownActionRequest;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.battle.BattleGUI;
import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleGeneralActionSelection;
import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleGimmickButton;
import com.cobblemon.mod.common.client.gui.battle.subscreen.BattleMoveSelection;
import com.cobblemon.mod.common.client.net.battle.BattleInitializeHandler;
import com.cobblemon.mod.common.client.net.battle.BattleQueueRequestHandler;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.gimmick.GimmickTurnCheck;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import com.github.yajatkaul.mega_showdown.tag.MegaShowdownTags;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.UUID;

/** Contract test for gimmick selectors using a synthetic request; this does not execute a Showdown turn. */
@SuppressWarnings("UnstableApiUsage")
public final class MegaShowdownBattleClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (System.getProperty("mega_showdown.clientFocus", "").startsWith("real")
                || System.getProperty("mega_showdown.clientFocus", "").equals("items")) return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            var previousMegaSetting = new boolean[1];
            var originalKeyItems = new HashSet<Identifier>();
            var setupSnapshotCaptured = new boolean[1];
            var partySlotReplaced = new boolean[1];
            var originalPokemon = new com.cobblemon.mod.common.pokemon.Pokemon[1];
            var originalOffhand = new ItemStack[] { ItemStack.EMPTY };
            var wildId = new UUID[1];
            var wildPokemon = new com.cobblemon.mod.common.pokemon.Pokemon[1];
            var battleId = new UUID[1];
            var battleInitializePacket = new BattleInitializePacket[1];
            var battleQueueRequestPacket = new BattleQueueRequestPacket[1];
            var megaPokemonId = new UUID[1];
            var megaPokemon = new com.cobblemon.mod.common.pokemon.Pokemon[1];

            try {
                singleplayer.getServer().computeOnServer(server -> {
                    var connection = singleplayer.getConnection();
                    var serverPlayer = connection.getServerPlayer();
                    var currentParty = Cobblemon.INSTANCE.getStorage().getParty(serverPlayer);
                    originalPokemon[0] = currentParty.get(0);
                    originalOffhand[0] = serverPlayer.getOffhandItem().copy();
                    var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(serverPlayer);
                    originalKeyItems.addAll(playerData.getKeyItems());
                    previousMegaSetting[0] = MegaShowdownConfig.mega;
                    setupSnapshotCaptured[0] = true;
                    MegaShowdownConfig.mega = true;

                    var charizard = PokemonProperties.Companion.parse("charizard level=100").create(serverPlayer);
                    charizard.getMoveSet().clear();
                    charizard.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("growl").create());
                    charizard.getMoveSet().setMove(1, Moves.INSTANCE.getByNameOrDummy("tackle").create());
                    charizard.heal();
                    charizard.swapHeldItem(new ItemStack(MegaShowdownItems.CHARIZARDITE_X.get()), false, false);
                    megaPokemon[0] = charizard;
                    megaPokemonId[0] = charizard.getUuid();
                    if (originalPokemon[0] == null) {
                        if (!currentParty.add(charizard)) {
                            throw new AssertionError("Could not add Charizard to the disposable GameTest party");
                        }
                    } else {
                        currentParty.set(0, charizard);
                        partySlotReplaced[0] = true;
                    }
                    serverPlayer.setItemSlot(EquipmentSlot.OFFHAND,
                            new ItemStack(MegaShowdownItems.MEGA_BRACELET.get()));
                    if (!serverPlayer.getOffhandItem().is(MegaShowdownTags.Items.MEGA_BRACELET)) {
                        throw new AssertionError("Mega Bracelet fixture is not recognized by the Mega access item tag");
                    }
                    GimmickTurnCheck.check(serverPlayer);

                    var level = connection.getServerLevel();
                    var wild = PokemonProperties.Companion.parse("magikarp level=1").createEntity(level);
                    wild.getPokemon().getMoveSet().clear();
                    wild.getPokemon().getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
                    wildPokemon[0] = wild.getPokemon();
                    wild.setPos(serverPlayer.position().add(4.0, 0.0, 0.0));
                    if (!level.addFreshEntity(wild)) throw new AssertionError("Could not spawn the Mega battle target");
                    wildId[0] = wild.getUUID();

                    var result = BattleBuilder.INSTANCE.pve(serverPlayer, wild);
                    if (!(result instanceof SuccessfulBattleStart success)) {
                        throw new AssertionError("Could not start the Mega battle fixture: " + result);
                    }
                    battleId[0] = success.getBattle().getBattleId();
                    battleInitializePacket[0] = new BattleInitializePacket(success.getBattle(), success.getBattle().getSide1());
                    return null;
                });

                singleplayer.getConnection().waitForClientboundEntityUpdates(CobblemonEntities.POKEMON);
                singleplayer.getServer().computeOnServer(server -> {
                    var requestJson = "{\"active\":[{\"moves\":["
                            + "{\"move\":\"Growl\",\"id\":\"growl\",\"pp\":40,\"maxpp\":40,\"target\":\"allAdjacentFoes\",\"disabled\":false},"
                            + "{\"move\":\"Tackle\",\"id\":\"tackle\",\"pp\":35,\"maxpp\":35,\"target\":\"normal\",\"disabled\":false}],"
                            + "\"canMegaEvo\":true,\"canUltraBurst\":true,"
                            + "\"canZMove\":[{\"move\":\"Breakneck Blitz\",\"target\":\"normal\",\"disabled\":false},"
                            + "{\"move\":\"Breakneck Blitz\",\"target\":\"normal\",\"disabled\":false}],"
                            + "\"canDynamax\":true,\"maxMoves\":{\"maxMoves\":["
                            + "{\"move\":\"Max Strike\",\"target\":\"adjacentFoe\"},"
                            + "{\"move\":\"Max Strike\",\"target\":\"adjacentFoe\"}]},"
                            + "\"canTerastallize\":\"Fire\"}],"
                            + "\"side\":{\"name\":\"" + singleplayer.getConnection().getServerPlayer().getUUID() + "\",\"id\":\"p1\",\"pokemon\":[{"
                            + "\"ident\":\"p1: Charizard\",\"details\":\"Charizard, " + megaPokemonId[0] + ", M\","
                            + "\"condition\":\"100/100\",\"active\":true,"
                            + "\"moves\":[\"growl\",\"tackle\"],\"baseAbility\":\"blaze\",\"item\":\"charizarditex\","
                            + "\"pokeball\":\"Poke Ball\",\"ability\":\"blaze\",\"baseTypes\":[\"Fire\",\"Flying\"],"
                            + "\"types\":[\"Fire\",\"Flying\"]}]},\"noCancel\":true}";
                    var request = BattleRegistry.INSTANCE.getGson().fromJson(requestJson, ShowdownActionRequest.class);
                    request.getActive().get(0).setGimmickMapping();
                    battleQueueRequestPacket[0] = new BattleQueueRequestPacket(request);
                    return null;
                });
                context.computeOnClient(client -> {
                    if (CobblemonClient.INSTANCE.getBattle() == null) {
                        BattleInitializeHandler.INSTANCE.handle(battleInitializePacket[0], client);
                    }
                    BattleQueueRequestHandler.INSTANCE.handle(battleQueueRequestPacket[0], client);
                    return null;
                });
                context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                        && gui.getCurrentActionSelection() instanceof BattleGeneralActionSelection, 100);

                context.computeOnClient(client -> {
                    var clientBattle = CobblemonClient.INSTANCE.getBattle();
                    if (clientBattle == null) throw new AssertionError("Client did not receive the Mega battle");
                    var request = clientBattle.getFirstUnansweredRequest();
                    if (request == null || request.getMoveSet() == null
                            || !request.getMoveSet().getGimmicks().contains(ShowdownMoveset.Gimmick.MEGA_EVOLUTION)) {
                        throw new AssertionError("Server battle request did not offer Mega Evolution to the eligible Charizard");
                    }
                    return null;
                });

                clickBattleOption(context, BattleGUI.Companion.getFightResource());
                context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                        && gui.getCurrentActionSelection() instanceof BattleMoveSelection, 100);

                context.computeOnClient(client -> {
                    var gui = (BattleGUI) client.gui.screen();
                    var selection = (BattleMoveSelection) gui.getCurrentActionSelection();
                    var megaIndex = selection.getRequest().getMoveSet().getGimmicks()
                            .indexOf(ShowdownMoveset.Gimmick.MEGA_EVOLUTION);
                    if (megaIndex < 0 || megaIndex >= selection.getGimmickButtons().size()) {
                        throw new AssertionError("Battle move UI did not render the advertised Mega Evolution button");
                    }
                    if (selection.getBaseTiles().stream().noneMatch(tile -> tile.getMove().getId().equals("growl"))) {
                        throw new AssertionError("Battle fixture lost Growl before the Mega action could be selected");
                    }

                    var expectedGimmickIds = java.util.Map.of(
                            ShowdownMoveset.Gimmick.MEGA_EVOLUTION, "mega",
                            ShowdownMoveset.Gimmick.ULTRA_BURST, "ultra",
                            ShowdownMoveset.Gimmick.Z_POWER, "zmove",
                            ShowdownMoveset.Gimmick.DYNAMAX, "max",
                            ShowdownMoveset.Gimmick.TERASTALLIZATION, "terastal");
                    for (var expected : expectedGimmickIds.entrySet()) {
                        var gimmickIndex = selection.getRequest().getMoveSet().getGimmicks().indexOf(expected.getKey());
                        if (gimmickIndex < 0 || gimmickIndex >= selection.getGimmickButtons().size()) {
                            throw new AssertionError("Battle move UI did not render the " + expected.getKey() + " button");
                        }
                        var gimmickButton = selection.getGimmickButtons().get(gimmickIndex);
                        selection.mousePrimaryClicked(gimmickButton.getX() + 2, gimmickButton.getY() + 2);
                        if (!gimmickButton.getToggled()) {
                            throw new AssertionError("Clicking the " + expected.getKey() + " button did not enable its move tiles");
                        }
                        var gimmickTile = selection.getMoveTiles().stream()
                                .filter(moveTile -> moveTile.getMove().getId().equals("growl"))
                                .findFirst().orElseThrow(() -> new AssertionError(expected.getKey() + " selection hid Growl"));
                        var gimmickResponse = gimmickTile.getResponse();
                        if (!expected.getValue().equals(gimmickResponse.getGimmickID())) {
                            throw new AssertionError(expected.getKey() + " created gimmick id "
                                    + gimmickResponse.getGimmickID() + " instead of " + expected.getValue());
                        }
                        selection.mousePrimaryClicked(gimmickButton.getX() + 2, gimmickButton.getY() + 2);
                        if (gimmickButton.getToggled()) {
                            throw new AssertionError("Clicking the " + expected.getKey() + " button again did not clear its selection");
                        }
                    }

                    BattleGimmickButton button = selection.getGimmickButtons().get(megaIndex);
                    selection.mousePrimaryClicked(button.getX() + 2, button.getY() + 2);
                    if (!button.getToggled()) throw new AssertionError("Clicking the Mega button did not enable the Mega move tiles");
                    var tile = selection.getMoveTiles().stream()
                            .filter(moveTile -> moveTile.getMove().getId().equals("growl"))
                            .findFirst().orElseThrow(() -> new AssertionError("Mega selection hid the fixture's Growl move"));
                    var response = tile.getResponse();
                    if (!"mega".equals(response.getGimmickID())) {
                        throw new AssertionError("Mega move tile sent gimmick id " + response.getGimmickID() + " instead of mega");
                    }
                    selection.mousePrimaryClicked(tile.getX() + 8, tile.getY() + 8);
                    var submittedResponse = selection.getRequest().getResponse();
                    if (!(submittedResponse instanceof com.cobblemon.mod.common.battles.MoveActionResponse moveResponse)
                            || !"growl".equals(moveResponse.getMoveName())
                            || !"mega".equals(moveResponse.getGimmickID())) {
                        throw new AssertionError("Clicking the Mega move tile did not submit its response to the battle GUI");
                    }
                    return null;
                });

                System.out.println("[Mega Showdown GameTest] Synthetic UI contract passed: Mega, Ultra Burst, Z, Dynamax and Tera selectors built the expected Growl responses; no Showdown turn was executed");
            } finally {
                singleplayer.getServer().computeOnServer(server -> {
                    if (battleId[0] != null) {
                        var battle = BattleRegistry.getBattle(battleId[0]);
                        if (battle != null) battle.stop();
                    }
                    var connection = singleplayer.getConnection();
                    var serverPlayer = connection.getServerPlayer();
                    var currentParty = Cobblemon.INSTANCE.getStorage().getParty(serverPlayer);
                    var fixture = megaPokemon[0];
                    if (fixture != null) {
                        fixture.swapHeldItem(ItemStack.EMPTY, false, false);
                        if (partySlotReplaced[0]) currentParty.set(0, originalPokemon[0]);
                        else currentParty.remove(fixture);
                    }
                    if (setupSnapshotCaptured[0]) {
                        serverPlayer.setItemSlot(EquipmentSlot.OFFHAND, originalOffhand[0]);
                        var keyItems = Cobblemon.INSTANCE.getPlayerDataManager()
                                .getGenericData(serverPlayer).getKeyItems();
                        keyItems.clear();
                        keyItems.addAll(originalKeyItems);
                        MegaShowdownConfig.mega = previousMegaSetting[0];
                    }
                    if (wildId[0] != null) {
                        var wild = connection.getServerLevel().getEntity(wildId[0]);
                        if (wild != null) wild.discard();
                    }
                    return null;
                });
            }
        }
    }

    private static void clickBattleOption(ClientGameTestContext context, net.minecraft.resources.Identifier resource) {
        context.computeOnClient(client -> {
            var gui = (BattleGUI) client.gui.screen();
            var selection = (BattleGeneralActionSelection) gui.getCurrentActionSelection();
            var option = selection.getTiles().stream().filter(candidate -> candidate.getResource().equals(resource))
                    .findFirst().orElseThrow(() -> new AssertionError("Battle option not available: " + resource));
            if (!selection.mousePrimaryClicked(option.getX() + 8, option.getY() + 8)) {
                throw new AssertionError("Battle action selection did not dispatch click for " + resource);
            }
            return null;
        });
    }

    private static void waitForBattleRoot(ClientGameTestContext context) {
        context.waitFor(client -> client.gui.screen() instanceof BattleGUI gui
                && gui.getCurrentActionSelection() instanceof BattleGeneralActionSelection, 400);
    }

}

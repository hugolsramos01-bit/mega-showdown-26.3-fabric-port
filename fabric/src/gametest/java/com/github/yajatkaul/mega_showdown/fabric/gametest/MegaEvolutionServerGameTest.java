package com.github.yajatkaul.mega_showdown.fabric.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.properties.AspectPropertyType;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.gimmick.GimmickTurnCheck;
import com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick;
import com.github.yajatkaul.mega_showdown.gimmick.MaxGimmick;
import com.github.yajatkaul.mega_showdown.gimmick.UltraGimmick;
import com.github.yajatkaul.mega_showdown.item.MegaShowdownItems;
import com.github.yajatkaul.mega_showdown.utils.AspectUtils;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * Server-side contract coverage for Mega Evolution. This intentionally does not
 * simulate a client click; it exercises server eligibility, battle form mutation,
 * and the battle-end revert path that the UI must ultimately invoke.
 */
public final class MegaEvolutionServerGameTest {
    private static final Identifier VIRTUAL_KEY_STONE = Identifier.parse("cobblemon:key_stone");
    private static final Identifier VIRTUAL_DYNAMAX_BAND = Identifier.parse("cobblemon:dynamax_band");

    @GameTest
    public void braceletGrantsVirtualKeyStoneAndOnlyCompatibleStoneCanMega(GameTestHelper context) {
        boolean previousMegaEnabled = MegaShowdownConfig.mega;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        Set<Identifier> originalKeyItems = new HashSet<>(playerData.getKeyItems());
        ItemStack originalMainHand = player.getMainHandItem().copy();
        Pokemon charizard = null;

        try {
            MegaShowdownConfig.mega = true;
            charizard = PokemonProperties.Companion.parse("charizard level=50").create(player);
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(charizard)) {
                throw new AssertionError("Could not add Charizard to the mock player's party");
            }

            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            GimmickTurnCheck.check(player);
            if (playerData.getKeyItems().contains(VIRTUAL_KEY_STONE)) {
                throw new AssertionError("The virtual Cobblemon Key Stone was granted without Mega access");
            }
            if (MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Charizard became Mega-eligible without a bracelet or Omni Ring");
            }

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.MEGA_BRACELET.get()));
            GimmickTurnCheck.check(player);
            if (!playerData.getKeyItems().contains(VIRTUAL_KEY_STONE)) {
                throw new AssertionError("Mega access did not grant Cobblemon's virtual Key Stone");
            }

            charizard.swapHeldItem(new ItemStack(MegaShowdownItems.BLASTOISINITE.get()), false, false);
            if (MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Charizard was allowed to Mega Evolve with Blastoisinite");
            }

            charizard.swapHeldItem(new ItemStack(MegaShowdownItems.CHARIZARDITE_X.get()), false, false);
            if (!MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Charizard with Charizardite X and Mega access was not eligible");
            }

            MegaShowdownConfig.mega = false;
            GimmickTurnCheck.check(player);
            if (playerData.getKeyItems().contains(VIRTUAL_KEY_STONE) || MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Disabling Mega did not remove access and eligibility");
            }
        } finally {
            try {
                if (charizard != null) {
                    Cobblemon.INSTANCE.getStorage().getParty(player).remove(charizard);
                }
            } finally {
                try {
                    playerData.getKeyItems().clear();
                    playerData.getKeyItems().addAll(originalKeyItems);
                    player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
                } finally {
                    MegaShowdownConfig.mega = previousMegaEnabled;
                }
            }
        }
        context.succeed();
    }

    @GameTest
    public void dynamaxPowerSpotSearchRespectsAccessAndAnywhereSetting(GameTestHelper context) {
        boolean previousDynamax = MegaShowdownConfig.dynamax;
        boolean previousAnywhere = MegaShowdownConfig.dynamaxAnywhere;
        int previousRange = MegaShowdownConfig.powerSpotRange;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        Set<Identifier> originalKeyItems = new HashSet<>(playerData.getKeyItems());
        ItemStack originalMainHand = player.getMainHandItem().copy();

        try {
            MegaShowdownConfig.dynamax = true;
            MegaShowdownConfig.dynamaxAnywhere = false;
            MegaShowdownConfig.powerSpotRange = 2;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.DYNAMAX_BAND.get()));
            GimmickTurnCheck.check(player);
            if (playerData.getKeyItems().contains(VIRTUAL_DYNAMAX_BAND)) {
                throw new AssertionError("Dynamax was granted without a nearby Power Spot while dynamaxAnywhere is disabled");
            }

            MegaShowdownConfig.dynamaxAnywhere = true;
            GimmickTurnCheck.check(player);
            if (!playerData.getKeyItems().contains(VIRTUAL_DYNAMAX_BAND)) {
                throw new AssertionError("dynamaxAnywhere did not grant access without a nearby Power Spot");
            }

            MegaShowdownConfig.dynamax = false;
            GimmickTurnCheck.check(player);
            if (playerData.getKeyItems().contains(VIRTUAL_DYNAMAX_BAND)) {
                throw new AssertionError("Disabling Dynamax left the virtual Dynamax Band granted");
            }
        } finally {
            playerData.getKeyItems().clear();
            playerData.getKeyItems().addAll(originalKeyItems);
            player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
            MegaShowdownConfig.dynamax = previousDynamax;
            MegaShowdownConfig.dynamaxAnywhere = previousAnywhere;
            MegaShowdownConfig.powerSpotRange = previousRange;
        }
        context.succeed();
    }

    @GameTest
    public void endingTeraVisualInvalidatesDelayedCallbacks(GameTestHelper context) {
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        Pokemon pokemon = PokemonProperties.Companion.parse("charizard level=50").create(player);
        pokemon.getPersistentData().putBoolean("is_tera", true);
        pokemon.getPersistentData().putLong("tera_visual_generation", 7L);
        AspectPropertyType.INSTANCE.fromString("play_tera").apply(pokemon);

        AspectUtils.invalidateTeraVisualTasks(pokemon);

        if (pokemon.getPersistentData().getBooleanOr("is_tera", false)) {
            throw new AssertionError("Ending Terastallization left its active flag set");
        }
        if (pokemon.getPersistentData().getLongOr("tera_visual_generation", 0L) != 8L) {
            throw new AssertionError("Ending Terastallization did not invalidate callbacks from the previous generation");
        }
        if (pokemon.getAspects().contains("play_tera")) {
            throw new AssertionError("Ending Terastallization left the delayed play_tera visual active");
        }
        context.succeed();
    }

    @GameTest
    public void stoppingServerRestoresOriginalPokemonScale(GameTestHelper context) {
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        Pokemon pokemon = PokemonProperties.Companion.parse("charizard level=50").create(player);
        pokemon.setScaleModifier(1.25f);

        try {
            MaxGimmick.startGradualScaling(pokemon, 4.0f);
            MaxGimmick.clearScalingAnimations();
            if (Math.abs(pokemon.getScaleModifier() - 1.25f) > 0.001f) {
                throw new AssertionError("Clearing a Dynamax scale animation did not restore the Pokémon's original scale");
            }
        } finally {
            MaxGimmick.clearScalingAnimations();
        }
        context.succeed();
    }

    @GameTest
    public void battleMegaFormRevertsWhenBattleCloses(GameTestHelper context) {
        boolean previousMegaEnabled = MegaShowdownConfig.mega;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        Pokemon charizard = PokemonProperties.Companion.parse("charizard level=50").create(player);
        PokemonEntity wild = null;
        FormData originalForm = charizard.getForm();
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        Set<Identifier> originalKeyItems = new HashSet<>(playerData.getKeyItems());
        ItemStack originalMainHand = player.getMainHandItem().copy();
        PokemonBattle battle = null;

        try {
            MegaShowdownConfig.mega = true;
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(charizard)) {
                throw new AssertionError("Could not add Charizard to the mock player's party");
            }

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.MEGA_BRACELET.get()));
            GimmickTurnCheck.check(player);
            charizard.swapHeldItem(new ItemStack(MegaShowdownItems.CHARIZARDITE_X.get()), false, false);
            if (!MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Battle setup did not satisfy server-side Mega eligibility checks");
            }

            wild = PokemonProperties.Companion.parse("magikarp level=50").createEntity(context.getLevel());
            wild.setPos(player.position().add(4.0, 0.0, 0.0));
            if (!context.getLevel().addFreshEntity(wild)) {
                throw new AssertionError("Could not spawn the configured Magikarp battle target");
            }
            var start = BattleBuilder.INSTANCE.pve(player, wild);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected a valid Mega test battle: " + start);
            }
            battle = successful.getBattle();

            var playerActor = battle.getActor(player);
            if (playerActor == null || playerActor.getPokemonList().isEmpty()) {
                throw new AssertionError("The started battle did not contain the player's BattlePokemon");
            }
            BattlePokemon battlePokemon = playerActor.getPokemonList().get(0);
            if (battlePokemon.getOriginalPokemon() != charizard) {
                throw new AssertionError("The battle's player Pokémon is not the party Charizard under test");
            }

            MegaGimmick.megaEvolveInBattle(charizard, battlePokemon);
            if (charizard.getForm().equals(originalForm)) {
                throw new AssertionError("Mega activation did not change Charizard's battle form");
            }
            if (!charizard.getPersistentData().contains("battle_end_revert")) {
                throw new AssertionError("Mega activation did not register battle-end revert data");
            }

            // PokemonBattle exposes the active Showdown request through the player's
            // BattleActor.request, but this server contract test does not submit an
            // action. One-use consumption belongs in the client E2E after a real Mega
            // response; a standalone ShowdownMoveset would not prove that behavior.

            var battleId = battle.getBattleId();
            BattleRegistry.closeBattle(battle);
            battle = null;
            if (!charizard.getForm().equals(originalForm)) {
                throw new AssertionError("Closing the battle did not restore Charizard's original form");
            }
            if (charizard.getPersistentData().contains("battle_end_revert")) {
                throw new AssertionError("Closing the battle left stale Mega revert data on Charizard");
            }
            if (BattleRegistry.getBattle(battleId) != null) {
                throw new AssertionError("The test battle remained registered after close");
            }
        } finally {
            try {
                if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) {
                    BattleRegistry.closeBattle(battle);
                }
            } finally {
                try {
                    if (charizard.getPersistentData().contains("battle_end_revert")) {
                        // Failure-path sanitation only. Normal-path assertions run
                        // immediately after closeBattle and before this cleanup.
                        AspectUtils.revertPokemonsIfRequiredBattleEnd(player);
                    }
                } finally {
                    try {
                        if (wild != null && wild.isAlive()) {
                            wild.discard();
                        }
                    } finally {
                        try {
                            Cobblemon.INSTANCE.getStorage().getParty(player).remove(charizard);
                        } finally {
                            try {
                                playerData.getKeyItems().clear();
                                playerData.getKeyItems().addAll(originalKeyItems);
                            } finally {
                                try {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
                                } finally {
                                    MegaShowdownConfig.mega = previousMegaEnabled;
                                }
                            }
                        }
                    }
                }
            }
        }
        context.succeed();
    }

    @GameTest(maxTicks = 400)
    public void realMegaActionWinsBattleAndRevertsForm(GameTestHelper context) {
        boolean previousMegaEnabled = MegaShowdownConfig.mega;
        boolean previousZMovesEnabled = MegaShowdownConfig.zMoves;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        ServerPlayer opponent = context.makeMockServerPlayerInLevel();
        Pokemon charizard = PokemonProperties.Companion.parse("charizard level=50").create(player);
        Pokemon magikarp = PokemonProperties.Companion.parse("magikarp level=1").create(opponent);
        FormData originalForm = charizard.getForm();
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        var opponentData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(opponent);
        Set<Identifier> originalKeyItems = new HashSet<>(playerData.getKeyItems());
        Set<Identifier> originalOpponentKeyItems = new HashSet<>(opponentData.getKeyItems());
        ItemStack originalMainHand = player.getMainHandItem().copy();
        ItemStack originalOpponentMainHand = opponent.getMainHandItem().copy();
        PokemonBattle battle = null;

        try {
            MegaShowdownConfig.mega = true;
            MegaShowdownConfig.zMoves = true;
            charizard.getMoveSet().clear();
            charizard.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("growl").create());
            charizard.getMoveSet().setMove(1, Moves.INSTANCE.getByNameOrDummy("tackle").create());
            magikarp.getMoveSet().clear();
            magikarp.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
            charizard.heal();
            magikarp.heal();
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(charizard)) {
                throw new AssertionError("Could not add the real-battle Charizard fixture to the mock player's party");
            }
            if (!Cobblemon.INSTANCE.getStorage().getParty(opponent).add(magikarp)) {
                throw new AssertionError("Could not add the real-battle Magikarp fixture to the mock opponent's party");
            }
            magikarp.swapHeldItem(new ItemStack(MegaShowdownItems.NORMALIUM_Z.get()), false, false);

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.MEGA_BRACELET.get()));
            GimmickTurnCheck.check(player);
            opponent.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.Z_RING.get()));
            GimmickTurnCheck.check(opponent);
            charizard.swapHeldItem(new ItemStack(MegaShowdownItems.CHARIZARDITE_X.get()), false, false);
            if (!MegaGimmick.canMega(charizard)) {
                throw new AssertionError("Real-battle fixture failed the server-side Mega eligibility checks");
            }

            var start = BattleBuilder.INSTANCE.pvp1v1(player, opponent);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected the real Mega battle fixture: " + start);
            }
            battle = successful.getBattle();
            BattleActor playerActor = battle.getActor(player);
            BattleActor opponentActor = battle.getActor(opponent);
            if (playerActor == null || opponentActor == null) {
                throw new AssertionError("Real PvP battle did not create both player actors");
            }
            BattlePokemon charizardBattlePokemon = playerActor.getPokemonList().get(0);
            if (charizardBattlePokemon.getOriginalPokemon() != charizard) {
                throw new AssertionError("The real battle's Charizard does not point back to the party fixture");
            }
            PokemonBattle activeBattle = battle;
            context.startSequence()
                    .thenWaitUntil(() -> {
                        if (playerActor.getRequest() == null || opponentActor.getRequest() == null) {
                            throw context.assertionException("Showdown did not issue both real battle action requests");
                        }
                    })
                    .thenExecute(() -> {
                        if (playerActor.getRequest().getActive().get(0).getMoves().stream()
                                .noneMatch(move -> "growl".equalsIgnoreCase(move.getId()))) {
                            throw context.assertionException("Real Showdown request did not include Charizard's Growl");
                        }
                        activeBattle.writeShowdownAction(">p1 move 1 mega", ">p2 move 1 zmove");
                    })
                    .thenWaitUntil(() -> {
                        String battleLog = String.join("\n", activeBattle.getBattleLog());
                        if (!battleLog.contains("|turn|2") || !battleLog.contains("|-mega|")
                                || !battleLog.contains("|-zpower|")) {
                            throw context.assertionException("Showdown did not execute both real Mega and Z-Move actions in turn one");
                        }
                    })
                    .thenExecute(() -> {
                        activeBattle.writeShowdownAction(">p1 move 2 1", ">p2 move 1");
                    })
                    .thenWaitUntil(() -> {
                        String battleLog = String.join("\n", activeBattle.getBattleLog());
                        if (!battleLog.contains("|win|" + player.getUUID())) {
                            throw context.assertionException("Showdown did not emit a win result for the player after Charizard's real Tackle");
                        }
                    })
                    .thenExecute(() -> {
                        String battleLog = String.join("\n", activeBattle.getBattleLog()).toLowerCase();
                        if (!battleLog.contains("mega")) {
                            throw context.assertionException("Showdown battle log did not record the Mega Evolution action");
                        }
                        if (BattleRegistry.getBattle(activeBattle.getBattleId()) != null) BattleRegistry.closeBattle(activeBattle);
                        if (!charizard.getForm().equals(originalForm)
                                || charizard.getPersistentData().contains("battle_end_revert")) {
                            throw context.assertionException("The party fixture retained a battle-only Mega form after the real battle victory");
                        }
                        finishRealMegaFixture(player, opponent, charizard, magikarp, activeBattle,
                                playerData, opponentData, originalKeyItems, originalOpponentKeyItems,
                                originalMainHand, originalOpponentMainHand, previousMegaEnabled, previousZMovesEnabled);
                        System.out.println("[Mega Showdown GameTest] Real Showdown PvP executed Mega and a Z-Move, emitted the player's win result, and closed the battle");
                        context.succeed();
                    });
        } catch (RuntimeException | Error failure) {
            if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) {
                BattleRegistry.closeBattle(battle);
            }
            if (charizard.getPersistentData().contains("battle_end_revert")) AspectUtils.revertPokemonsIfRequiredBattleEnd(player);
            Cobblemon.INSTANCE.getStorage().getParty(player).remove(charizard);
            Cobblemon.INSTANCE.getStorage().getParty(opponent).remove(magikarp);
            playerData.getKeyItems().clear();
            playerData.getKeyItems().addAll(originalKeyItems);
            opponentData.getKeyItems().clear();
            opponentData.getKeyItems().addAll(originalOpponentKeyItems);
            player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
            opponent.setItemInHand(InteractionHand.MAIN_HAND, originalOpponentMainHand);
            MegaShowdownConfig.mega = previousMegaEnabled;
            MegaShowdownConfig.zMoves = previousZMovesEnabled;
            throw failure;
        }
    }

    private static void finishRealMegaFixture(ServerPlayer player, ServerPlayer opponent,
            Pokemon charizard, Pokemon magikarp, PokemonBattle battle,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData playerData,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData opponentData,
            Set<Identifier> originalKeyItems, Set<Identifier> originalOpponentKeyItems,
            ItemStack originalMainHand, ItemStack originalOpponentMainHand,
            boolean previousMegaEnabled, boolean previousZMovesEnabled) {
        if (BattleRegistry.getBattle(battle.getBattleId()) != null) BattleRegistry.closeBattle(battle);
        Cobblemon.INSTANCE.getStorage().getParty(player).remove(charizard);
        Cobblemon.INSTANCE.getStorage().getParty(opponent).remove(magikarp);
        playerData.getKeyItems().clear();
        playerData.getKeyItems().addAll(originalKeyItems);
        opponentData.getKeyItems().clear();
        opponentData.getKeyItems().addAll(originalOpponentKeyItems);
        player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
        opponent.setItemInHand(InteractionHand.MAIN_HAND, originalOpponentMainHand);
        MegaShowdownConfig.mega = previousMegaEnabled;
        MegaShowdownConfig.zMoves = previousZMovesEnabled;
    }

    @GameTest(maxTicks = 400)
    public void realDynamaxActionChangesAndRestoresBattleState(GameTestHelper context) {
        boolean previousDynamax = MegaShowdownConfig.dynamax;
        boolean previousAnywhere = MegaShowdownConfig.dynamaxAnywhere;
        int previousRange = MegaShowdownConfig.powerSpotRange;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        ServerPlayer opponent = context.makeMockServerPlayerInLevel();
        Pokemon charizard = PokemonProperties.Companion.parse("charizard level=50").create(player);
        Pokemon magikarp = PokemonProperties.Companion.parse("magikarp level=50").create(opponent);
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        var opponentData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(opponent);
        Set<Identifier> originalPlayerKeyItems = new HashSet<>(playerData.getKeyItems());
        Set<Identifier> originalOpponentKeyItems = new HashSet<>(opponentData.getKeyItems());
        ItemStack originalPlayerHand = player.getMainHandItem().copy();
        ItemStack originalOpponentHand = opponent.getMainHandItem().copy();
        PokemonBattle battle = null;

        try {
            MegaShowdownConfig.dynamax = true;
            MegaShowdownConfig.dynamaxAnywhere = true;
            charizard.getMoveSet().clear();
            charizard.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("tackle").create());
            magikarp.getMoveSet().clear();
            magikarp.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(charizard)
                    || !Cobblemon.INSTANCE.getStorage().getParty(opponent).add(magikarp)) {
                throw new AssertionError("Could not add the Dynamax battle Pokémon to their test parties");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.DYNAMAX_BAND.get()));
            GimmickTurnCheck.check(player);
            var start = BattleBuilder.INSTANCE.pvp1v1(player, opponent);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected the real Dynamax battle fixture: " + start);
            }
            battle = successful.getBattle();
            BattleActor playerActor = battle.getActor(player);
            BattleActor opponentActor = battle.getActor(opponent);
            if (playerActor == null || opponentActor == null) throw new AssertionError("Dynamax battle actors were not created");
            PokemonBattle activeBattle = battle;

            context.startSequence()
                    .thenWaitUntil(() -> {
                        if (playerActor.getRequest() == null || opponentActor.getRequest() == null) {
                            throw context.assertionException("Showdown did not issue both Dynamax battle requests");
                        }
                    })
                    .thenExecute(() -> activeBattle.writeShowdownAction(">p1 move 1 dynamax", ">p2 move 1"))
                    .thenWaitUntil(() -> {
                        String log = String.join("\n", activeBattle.getBattleLog());
                        if (!log.contains("|turn|2") || !log.contains("|-start|p1a:") || !log.toLowerCase().contains("dynamax")) {
                            throw context.assertionException("The real Showdown turn did not execute Dynamax");
                        }
                        if (!charizard.getPersistentData().getBooleanOr("is_max", false)) {
                            throw context.assertionException("The real Dynamax action did not set Charizard's active Dynamax state");
                        }
                    })
                    .thenExecute(() -> {
                        if (BattleRegistry.getBattle(activeBattle.getBattleId()) != null) BattleRegistry.closeBattle(activeBattle);
                        if (charizard.getPersistentData().getBooleanOr("is_max", false)) {
                            throw context.assertionException("Closing the Dynamax battle did not clear its active state");
                        }
                        cleanupSimpleBattle(player, opponent, charizard, magikarp, playerData, opponentData,
                                originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                                originalOpponentHand, previousDynamax, previousAnywhere, previousRange);
                        System.out.println("[Mega Showdown GameTest] Real Showdown Dynamax request, action, battle state and battle-close cleanup passed");
                        context.succeed();
                    });
        } catch (RuntimeException | Error failure) {
            if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) BattleRegistry.closeBattle(battle);
            cleanupSimpleBattle(player, opponent, charizard, magikarp, playerData, opponentData,
                    originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                    originalOpponentHand, previousDynamax, previousAnywhere, previousRange);
            throw failure;
        }
    }

    private static void cleanupSimpleBattle(ServerPlayer player, ServerPlayer opponent,
            Pokemon pokemon, Pokemon opponentPokemon,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData playerData,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData opponentData,
            Set<Identifier> originalPlayerKeyItems, Set<Identifier> originalOpponentKeyItems,
            ItemStack originalPlayerHand, ItemStack originalOpponentHand,
            boolean previousDynamax, boolean previousAnywhere, int previousRange) {
        Cobblemon.INSTANCE.getStorage().getParty(player).remove(pokemon);
        Cobblemon.INSTANCE.getStorage().getParty(opponent).remove(opponentPokemon);
        playerData.getKeyItems().clear();
        playerData.getKeyItems().addAll(originalPlayerKeyItems);
        opponentData.getKeyItems().clear();
        opponentData.getKeyItems().addAll(originalOpponentKeyItems);
        player.setItemInHand(InteractionHand.MAIN_HAND, originalPlayerHand);
        opponent.setItemInHand(InteractionHand.MAIN_HAND, originalOpponentHand);
        MegaShowdownConfig.dynamax = previousDynamax;
        MegaShowdownConfig.dynamaxAnywhere = previousAnywhere;
        MegaShowdownConfig.powerSpotRange = previousRange;
    }

    @GameTest(maxTicks = 400)
    public void realTerastallizationActionSetsAndRevertsBattleState(GameTestHelper context) {
        boolean previousTera = MegaShowdownConfig.terastallization;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        ServerPlayer opponent = context.makeMockServerPlayerInLevel();
        Pokemon charizard = PokemonProperties.Companion.parse("charizard level=50").create(player);
        Pokemon magikarp = PokemonProperties.Companion.parse("magikarp level=50").create(opponent);
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        var opponentData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(opponent);
        Set<Identifier> originalPlayerKeyItems = new HashSet<>(playerData.getKeyItems());
        Set<Identifier> originalOpponentKeyItems = new HashSet<>(opponentData.getKeyItems());
        ItemStack originalPlayerHand = player.getMainHandItem().copy();
        ItemStack originalOpponentHand = opponent.getMainHandItem().copy();
        PokemonBattle battle = null;

        try {
            MegaShowdownConfig.terastallization = true;
            charizard.getMoveSet().clear();
            charizard.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("tackle").create());
            magikarp.getMoveSet().clear();
            magikarp.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(charizard)
                    || !Cobblemon.INSTANCE.getStorage().getParty(opponent).add(magikarp)) {
                throw new AssertionError("Could not add the Tera battle Pokémon to their test parties");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.OMNI_RING.get()));
            GimmickTurnCheck.check(player);
            var start = BattleBuilder.INSTANCE.pvp1v1(player, opponent);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected the real Tera battle fixture: " + start);
            }
            battle = successful.getBattle();
            BattleActor playerActor = battle.getActor(player);
            BattleActor opponentActor = battle.getActor(opponent);
            if (playerActor == null || opponentActor == null) throw new AssertionError("Tera battle actors were not created");
            PokemonBattle activeBattle = battle;

            context.startSequence()
                    .thenWaitUntil(() -> {
                        if (playerActor.getRequest() == null || opponentActor.getRequest() == null) {
                            throw context.assertionException("Showdown did not issue both Tera battle requests");
                        }
                    })
                    .thenExecute(() -> activeBattle.writeShowdownAction(">p1 move 1 terastal", ">p2 move 1"))
                    .thenWaitUntil(() -> {
                        String log = String.join("\n", activeBattle.getBattleLog());
                        if (!log.contains("|turn|2") || !log.contains("|-terastallize|p1a:")) {
                            throw context.assertionException("The real Showdown turn did not execute Terastallization");
                        }
                        if (!charizard.getPersistentData().getBooleanOr("is_tera", false)) {
                            throw context.assertionException("The real Terastallization action did not set Charizard's active Tera state");
                        }
                    })
                    .thenExecute(() -> {
                        if (BattleRegistry.getBattle(activeBattle.getBattleId()) != null) BattleRegistry.closeBattle(activeBattle);
                        if (charizard.getPersistentData().getBooleanOr("is_tera", false)) {
                            throw context.assertionException("Closing the Terastallization battle did not clear its active state");
                        }
                        cleanupTeraBattle(player, opponent, charizard, magikarp, playerData, opponentData,
                                originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                                originalOpponentHand, previousTera);
                        System.out.println("[Mega Showdown GameTest] Real Showdown Tera request, action, state and battle-close cleanup passed");
                        context.succeed();
                    });
        } catch (RuntimeException | Error failure) {
            if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) BattleRegistry.closeBattle(battle);
            cleanupTeraBattle(player, opponent, charizard, magikarp, playerData, opponentData,
                    originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                    originalOpponentHand, previousTera);
            throw failure;
        }
    }

    private static void cleanupTeraBattle(ServerPlayer player, ServerPlayer opponent,
            Pokemon pokemon, Pokemon opponentPokemon,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData playerData,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData opponentData,
            Set<Identifier> originalPlayerKeyItems, Set<Identifier> originalOpponentKeyItems,
            ItemStack originalPlayerHand, ItemStack originalOpponentHand, boolean previousTera) {
        Cobblemon.INSTANCE.getStorage().getParty(player).remove(pokemon);
        Cobblemon.INSTANCE.getStorage().getParty(opponent).remove(opponentPokemon);
        playerData.getKeyItems().clear();
        playerData.getKeyItems().addAll(originalPlayerKeyItems);
        opponentData.getKeyItems().clear();
        opponentData.getKeyItems().addAll(originalOpponentKeyItems);
        player.setItemInHand(InteractionHand.MAIN_HAND, originalPlayerHand);
        opponent.setItemInHand(InteractionHand.MAIN_HAND, originalOpponentHand);
        MegaShowdownConfig.terastallization = previousTera;
    }

    @GameTest(maxTicks = 400)
    public void realUltraBurstActionChangesAndRestoresNecrozmaForm(GameTestHelper context) {
        boolean previousZMoves = MegaShowdownConfig.zMoves;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        ServerPlayer opponent = context.makeMockServerPlayerInLevel();
        Pokemon necrozma = PokemonProperties.Companion.parse("necrozma level=50").create(player);
        Pokemon magikarp = PokemonProperties.Companion.parse("magikarp level=50").create(opponent);
        AspectPropertyType.INSTANCE.fromString("dusk-fusion").apply(necrozma);
        var originalAspects = Set.copyOf(necrozma.getAspects());
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        var opponentData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(opponent);
        Set<Identifier> originalPlayerKeyItems = new HashSet<>(playerData.getKeyItems());
        Set<Identifier> originalOpponentKeyItems = new HashSet<>(opponentData.getKeyItems());
        ItemStack originalPlayerHand = player.getMainHandItem().copy();
        ItemStack originalOpponentHand = opponent.getMainHandItem().copy();
        PokemonBattle battle = null;

        try {
            MegaShowdownConfig.zMoves = true;
            necrozma.getMoveSet().clear();
            necrozma.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
            necrozma.getMoveSet().setMove(1, Moves.INSTANCE.getByNameOrDummy("photongeyser").create());
            magikarp.getMoveSet().clear();
            magikarp.getMoveSet().setMove(0, Moves.INSTANCE.getByNameOrDummy("splash").create());
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(necrozma)
                    || !Cobblemon.INSTANCE.getStorage().getParty(opponent).add(magikarp)) {
                throw new AssertionError("Could not add the Ultra Burst battle Pokémon to their test parties");
            }
            necrozma.swapHeldItem(new ItemStack(MegaShowdownItems.ULTRANECROZIUM_Z.get()), false, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.Z_RING.get()));
            GimmickTurnCheck.check(player);
            if (!UltraGimmick.canUltraBurst(necrozma)) {
                throw new AssertionError("Necrozma with Dusk Mane aspect and Ultranecrozium Z was not eligible for Ultra Burst");
            }

            var start = BattleBuilder.INSTANCE.pvp1v1(player, opponent);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected the real Ultra Burst battle fixture: " + start);
            }
            battle = successful.getBattle();
            BattleActor playerActor = battle.getActor(player);
            BattleActor opponentActor = battle.getActor(opponent);
            if (playerActor == null || opponentActor == null) throw new AssertionError("Ultra Burst battle actors were not created");
            BattlePokemon activeNecrozma = playerActor.getPokemonList().get(0);
            Pokemon battleNecrozma = activeNecrozma.getEffectedPokemon();
            PokemonBattle activeBattle = battle;

            context.startSequence()
                    .thenWaitUntil(() -> {
                        if (playerActor.getRequest() == null || opponentActor.getRequest() == null) {
                            throw context.assertionException("Showdown did not issue both Ultra Burst battle requests");
                        }
                    })
                    .thenExecute(() -> activeBattle.writeShowdownAction(">p1 move 1 ultra", ">p2 move 1"))
                    .thenWaitUntil(() -> {
                        String log = String.join("\n", activeBattle.getBattleLog());
                        if (!log.contains("|-burst|p1a:")) {
                            throw context.assertionException("The real Showdown turn did not execute Ultra Burst");
                        }
                        if (!battleNecrozma.getAspects().contains("ultra-fusion")
                                || !battleNecrozma.getPersistentData().contains("battle_end_revert")) {
                            throw context.assertionException("Ultra Burst did not apply Necrozma's battle form and register reversion; "
                                    + "originalAspects=" + necrozma.getAspects()
                                    + ", battleAspects=" + battleNecrozma.getAspects()
                                    + ", originalRevert=" + necrozma.getPersistentData().contains("battle_end_revert")
                                    + ", battleRevert=" + battleNecrozma.getPersistentData().contains("battle_end_revert")
                                    + ", activeEntity=" + activeNecrozma.getEntity());
                        }
                    })
                    .thenExecute(() -> activeBattle.writeShowdownAction(">p1 move 2", ">p2 move 1"))
                    .thenWaitUntil(() -> {
                        String log = String.join("\n", activeBattle.getBattleLog());
                        if (!log.contains("|win|" + player.getUUID())) {
                            throw context.assertionException("The real Showdown Ultra Burst battle did not emit a win result");
                        }
                    })
                    .thenExecute(() -> {
                        if (BattleRegistry.getBattle(activeBattle.getBattleId()) != null) BattleRegistry.closeBattle(activeBattle);
                        if (!necrozma.getAspects().containsAll(originalAspects)
                                || necrozma.getAspects().contains("ultra-fusion")
                                || necrozma.getPersistentData().contains("battle_end_revert")) {
                            throw context.assertionException("Closing the Ultra Burst battle did not restore Necrozma's original fusion");
                        }
                        cleanupUltraBattle(player, opponent, necrozma, magikarp, playerData, opponentData,
                                originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                                originalOpponentHand, previousZMoves);
                        System.out.println("[Mega Showdown GameTest] Real Showdown Ultra Burst form and battle-close reversion passed");
                        context.succeed();
                    });
        } catch (RuntimeException | Error failure) {
            if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) BattleRegistry.closeBattle(battle);
            if (necrozma.getPersistentData().contains("battle_end_revert")) AspectUtils.revertPokemonsIfRequiredBattleEnd(player);
            cleanupUltraBattle(player, opponent, necrozma, magikarp, playerData, opponentData,
                    originalPlayerKeyItems, originalOpponentKeyItems, originalPlayerHand,
                    originalOpponentHand, previousZMoves);
            throw failure;
        }
    }

    private static void cleanupUltraBattle(ServerPlayer player, ServerPlayer opponent,
            Pokemon pokemon, Pokemon opponentPokemon,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData playerData,
            com.cobblemon.mod.common.api.storage.player.GeneralPlayerData opponentData,
            Set<Identifier> originalPlayerKeyItems, Set<Identifier> originalOpponentKeyItems,
            ItemStack originalPlayerHand, ItemStack originalOpponentHand, boolean previousZMoves) {
        Cobblemon.INSTANCE.getStorage().getParty(player).remove(pokemon);
        Cobblemon.INSTANCE.getStorage().getParty(opponent).remove(opponentPokemon);
        playerData.getKeyItems().clear();
        playerData.getKeyItems().addAll(originalPlayerKeyItems);
        opponentData.getKeyItems().clear();
        opponentData.getKeyItems().addAll(originalOpponentKeyItems);
        player.setItemInHand(InteractionHand.MAIN_HAND, originalPlayerHand);
        opponent.setItemInHand(InteractionHand.MAIN_HAND, originalOpponentHand);
        MegaShowdownConfig.zMoves = previousZMoves;
    }

    @GameTest
    public void rayquazaNeedsDragonAscentButNoMegaStoneAndRevertsAfterBattle(GameTestHelper context) {
        boolean previousMegaEnabled = MegaShowdownConfig.mega;
        ServerPlayer player = context.makeMockServerPlayerInLevel();
        Pokemon rayquaza = PokemonProperties.Companion.parse("rayquaza level=70").create(player);
        FormData originalForm = rayquaza.getForm();
        var playerData = Cobblemon.INSTANCE.getPlayerDataManager().getGenericData(player);
        Set<Identifier> originalKeyItems = new HashSet<>(playerData.getKeyItems());
        ItemStack originalMainHand = player.getMainHandItem().copy();
        PokemonBattle battle = null;
        PokemonEntity wild = null;

        try {
            MegaShowdownConfig.mega = true;
            if (!Cobblemon.INSTANCE.getStorage().getParty(player).add(rayquaza)) {
                throw new AssertionError("Could not add Rayquaza to the mock player's party");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MegaShowdownItems.MEGA_BRACELET.get()));
            GimmickTurnCheck.check(player);

            if (!rayquaza.heldItem().isEmpty()) {
                throw new AssertionError("Rayquaza fixture unexpectedly has a held Mega Stone");
            }
            for (int moveCount : new int[] {0, 1, 3, 4}) {
                setRayquazaMoves(rayquaza, moveCount, false);
                if (MegaGimmick.canMega(rayquaza)) {
                    throw new AssertionError("Rayquaza without Dragon Ascent was Mega-eligible with "
                            + moveCount + " valid moves");
                }

                if (moveCount > 0) {
                    setRayquazaMoves(rayquaza, moveCount, true);
                    if (!MegaGimmick.canMega(rayquaza)) {
                        throw new AssertionError("Rayquaza with Dragon Ascent was not Mega-eligible with "
                                + moveCount + " valid moves");
                    }
                }
            }

            setRayquazaMoves(rayquaza, 4, true);
            if (!MegaGimmick.canMega(rayquaza)) {
                throw new AssertionError("Restoring Dragon Ascent did not restore Rayquaza's Mega eligibility");
            }

            wild = PokemonProperties.Companion.parse("magikarp level=50").createEntity(context.getLevel());
            wild.setPos(player.position().add(4.0, 0.0, 0.0));
            if (!context.getLevel().addFreshEntity(wild)) {
                throw new AssertionError("Could not spawn the configured Rayquaza test opponent");
            }
            var start = BattleBuilder.INSTANCE.pve(player, wild);
            if (!(start instanceof SuccessfulBattleStart successful)) {
                throw new AssertionError("BattleBuilder rejected the Rayquaza Mega test battle: " + start);
            }
            battle = successful.getBattle();

            var playerActor = battle.getActor(player);
            if (playerActor == null || playerActor.getPokemonList().isEmpty()) {
                throw new AssertionError("The Rayquaza battle did not contain the player's BattlePokemon");
            }
            BattlePokemon battlePokemon = playerActor.getPokemonList().get(0);
            if (battlePokemon.getOriginalPokemon() != rayquaza) {
                throw new AssertionError("The battle's player Pokémon is not the Rayquaza under test");
            }
            MegaGimmick.megaEvolveInBattle(rayquaza, battlePokemon);
            if (rayquaza.getForm().equals(originalForm)
                    || !rayquaza.getPersistentData().contains("battle_end_revert")) {
                throw new AssertionError("Rayquaza Mega activation did not change its form and register a revert");
            }

            var battleId = battle.getBattleId();
            BattleRegistry.closeBattle(battle);
            battle = null;
            if (!rayquaza.getForm().equals(originalForm)
                    || rayquaza.getPersistentData().contains("battle_end_revert")) {
                throw new AssertionError("Battle close did not restore Rayquaza or clear its revert data");
            }
            if (BattleRegistry.getBattle(battleId) != null) {
                throw new AssertionError("The Rayquaza test battle remained registered after close");
            }
        } finally {
            try {
                if (battle != null && BattleRegistry.getBattle(battle.getBattleId()) != null) {
                    BattleRegistry.closeBattle(battle);
                }
            } finally {
                try {
                    if (rayquaza.getPersistentData().contains("battle_end_revert")) {
                        AspectUtils.revertPokemonsIfRequiredBattleEnd(player);
                    }
                } finally {
                    try {
                        if (wild != null) wild.discard();
                    } finally {
                        try {
                            Cobblemon.INSTANCE.getStorage().getParty(player).remove(rayquaza);
                        } finally {
                            try {
                                playerData.getKeyItems().clear();
                                playerData.getKeyItems().addAll(originalKeyItems);
                            } finally {
                                try {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, originalMainHand);
                                } finally {
                                    MegaShowdownConfig.mega = previousMegaEnabled;
                                }
                            }
                        }
                    }
                }
            }
        }
        context.succeed();
    }

    private static void setRayquazaMoves(Pokemon pokemon, int moveCount, boolean includeDragonAscent) {
        pokemon.getMoveSet().clear();
        String[] ordinaryMoves = {"splash", "growl", "tackle", "roost"};
        for (int i = 0; i < moveCount; i++) {
            String moveName = i == 0 && includeDragonAscent ? "dragonascent" : ordinaryMoves[i];
            pokemon.getMoveSet().setMove(i, Moves.INSTANCE.getByNameOrDummy(moveName).create());
        }
    }
}

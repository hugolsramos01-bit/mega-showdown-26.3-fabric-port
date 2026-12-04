package com.github.yajatkaul.mega_showdown.cobblemon.battle.instruction;

import com.cobblemon.mod.common.api.battles.interpreter.BattleMessage;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.dispatch.InterpreterInstruction;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.util.LocalizationUtilsKt;
import com.github.yajatkaul.mega_showdown.api.event.UltraBurstCallback;
import kotlin.Unit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.NotNull;

public record UltraInstruction(
        BattleMessage message
) implements InterpreterInstruction {
    @Override
    public void invoke(@NotNull PokemonBattle pokemonBattle) {
        BattlePokemon battlePokemon = message.battlePokemon(0, pokemonBattle);
        if (battlePokemon == null) return;

        // Apply the authoritative form change before Showdown advances. Only the presentation message
        // needs a delay; deferring the state change can leave the battle queue without the Ultra form.
        pokemonBattle.getMinorBattleActions().put(battlePokemon.getUuid(), message);
        UltraBurstCallback.EVENT.invoker().onUltraBurst(pokemonBattle, battlePokemon);

        pokemonBattle.dispatchWaiting(1f, () -> {
            MutableComponent pokemonName = battlePokemon.getName();
            pokemonBattle.broadcastChatMessage(LocalizationUtilsKt.battleLang("ultra", pokemonName).withStyle(ChatFormatting.YELLOW));
            return Unit.INSTANCE;
        });
    }
}

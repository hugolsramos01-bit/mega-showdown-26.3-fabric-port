package com.github.yajatkaul.mega_showdown.battle.effect;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.api.codec.BattleEffect;
import com.github.yajatkaul.mega_showdown.datapack.MegaShowdownDatapackRegister;
import net.minecraft.resources.Identifier;

public class WeatherEffect extends AbstractFieldHandler {
    public static void handleWeather(PokemonBattle battle, String weatherName) {
        Identifier id = getParticleId(weatherName);
        if (id == null) return;

        sendFieldEffect(id, battle);
    }

    private static Identifier getParticleId(String weather) {
        for (BattleEffect battleEffect : MegaShowdownDatapackRegister.BATTLE_EFFECT_REGISTRY) {
            if (battleEffect.type().equals(BattleEffect.BattleEffectType.WEATHER)) {
                if (battleEffect.name().equals(weather)) {
                    return battleEffect.id();
                }
            }
        }

        return switch (weather) {
            case "raindance" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "weather_rain");
            case "sunnyday" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "sundrop");
            case "sandstorm" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "weather_sand");
            case "snow" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "weather_snow");
            case "desolateland" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "weather_desolateland");
            case "primordialsea" -> Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "weather_primordialsea");
            case null, default -> null;
        };
    }
}

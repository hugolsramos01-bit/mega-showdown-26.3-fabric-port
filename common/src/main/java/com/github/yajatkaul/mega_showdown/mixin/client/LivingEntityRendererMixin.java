package com.github.yajatkaul.mega_showdown.mixin.client;

import com.cobblemon.mod.common.client.render.models.blockbench.pokemon.PokemonRenderState;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.github.yajatkaul.mega_showdown.config.MegaShowdownConfig;
import com.github.yajatkaul.mega_showdown.render.renderTypes.MSDRenderTypes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @ModifyReturnValue(method = "getRenderType", at = @At("RETURN"))
    private RenderType mega_showdown$applyPokemonShader(
            RenderType original,
            LivingEntityRenderState renderState,
            boolean bodyVisible,
            boolean translucent,
            boolean glowing
    ) {
        if (original == null || MegaShowdownConfig.legacyTeraEffect || !(renderState instanceof PokemonRenderState pokemonState)) {
            return original;
        }

        PokemonEntity pokemon = pokemonState.getPokemonEntity();
        Identifier texture = pokemonState.getTexture();
        if (pokemon == null || texture == null || pokemon.getPokemon().getSpecies().getName().equals("Terapagos")) {
            return original;
        }

        Optional<String> aspect = pokemon.getAspects().stream()
                .filter(value -> value.startsWith("msd:tera_"))
                .findFirst();
        return aspect.map(value -> MSDRenderTypes.pokemonShader(texture, value)).orElse(original);
    }
}

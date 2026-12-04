package com.github.yajatkaul.mega_showdown.mixin.client.ui;

import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUIConstants;
import com.cobblemon.mod.common.client.gui.summary.Summary;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.MegaShowdown;
import com.github.yajatkaul.mega_showdown.utils.KotlinHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Summary.class)
public abstract class SummaryMixin {
    @Shadow(remap = false)
    private Pokemon selectedPokemon;

    @Inject(
            method = "extractRenderState",
            at = @At("RETURN")
    )
    private void displayIcons(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Summary summary = (Summary) (Object) this;
        final float SCALE = PokedexGUIConstants.SCALE;
        int x = (summary.width - Summary.BASE_WIDTH) / 2;
        int y = (summary.height - Summary.BASE_HEIGHT) / 2;

        Pokemon pokemon = this.selectedPokemon;
        context.nextStratum();

        KotlinHelper.INSTANCE.gimmikInfo(
                context,
                Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "textures/gui/summary/tera_types/" + pokemon.getTeraType().showdownId() + ".png"),
                (x + 58) / SCALE,
                (y + 84) / SCALE,
                32,
                30,
                SCALE
        );

        if (pokemon.getGmaxFactor()) {
            KotlinHelper.INSTANCE.gimmikInfo(
                    context,
                    Identifier.fromNamespaceAndPath(MegaShowdown.MOD_ID, "textures/gui/summary/gmax.png"),
                    (x + 6) / SCALE,
                    (y + 31.5) / SCALE,
                    24,
                    24,
                    SCALE
            );
        }
    }
}

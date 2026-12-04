package com.github.yajatkaul.mega_showdown.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * The 26.3 ModelBakery no longer exposes loadSpecialItemModelAndDependencies;
 * item definitions under assets/<namespace>/items are now the model entry point.
 * The legacy loader still needs generated display-context item definitions to
 * make its per-perspective model IDs available to ItemModelResolver.
 */
@Pseudo
@Mixin(targets = "net.minecraft.client.resources.model.ModelBakery", remap = false)
public abstract class ModeBakeryMixin {
}

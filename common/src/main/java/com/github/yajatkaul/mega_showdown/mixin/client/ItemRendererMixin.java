package com.github.yajatkaul.mega_showdown.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Minecraft 26.3 removed ItemRenderer/BakedModel in favor of item definitions and
 * ItemModelResolver. The old perspective hook cannot target this class anymore.
 * Perspective selection now needs per-item assets under assets/<namespace>/items,
 * which are deliberately outside this renderer-only migration slice.
 */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.entity.ItemRenderer", remap = false)
public abstract class ItemRendererMixin {
}

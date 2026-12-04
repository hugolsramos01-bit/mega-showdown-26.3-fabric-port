package com.github.yajatkaul.mega_showdown.utils

import com.cobblemon.mod.common.api.gui.blitk
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier

object KotlinHelper {
    fun gimmikInfo(
        context: GuiGraphicsExtractor,
        texture: Identifier,
        x: Number,
        y: Number,
        width: Number,
        height: Number,
        scale: Float
    ) {
        blitk(
            context = context,
            texture = texture,
            x = x,
            y = y,
            width = width,
            height = height,
            scale = scale
        )
    }
}

package com.github.yajatkaul.mega_showdown.api.codec.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public record ItemRenderingCodec(
        Identifier itemId,
        Identifier itemId_3d,
        PerspectivesCodec perspectivesCodec
) {
    public static final Codec<ItemRenderingCodec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("itemId").forGetter(ItemRenderingCodec::itemId),
            Identifier.CODEC.fieldOf("itemId_3d").forGetter(ItemRenderingCodec::itemId_3d),
            PerspectivesCodec.CODEC.fieldOf("perspectives").forGetter(ItemRenderingCodec::perspectivesCodec)
    ).apply(instance, (itemId, itemId_3d, prespectivesCodec) -> {
        prespectivesCodec = prespectivesCodec.withDefaults(itemId);
        return new ItemRenderingCodec(itemId, itemId_3d, prespectivesCodec);
    }));
}

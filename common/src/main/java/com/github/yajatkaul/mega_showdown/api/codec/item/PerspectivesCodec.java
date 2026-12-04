package com.github.yajatkaul.mega_showdown.api.codec.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public record PerspectivesCodec(
        Optional<Identifier> headLoc,
        Optional<Identifier> guiLoc,
        Optional<Identifier> groundLoc,
        Optional<Identifier> fixedLoc,
        Optional<Identifier> hand,
        Optional<Identifier> hand3rd
) {
    public static final Codec<PerspectivesCodec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("headLoc").forGetter(PerspectivesCodec::headLoc),
            Identifier.CODEC.optionalFieldOf("guiLoc").forGetter(PerspectivesCodec::guiLoc),
            Identifier.CODEC.optionalFieldOf("groundLoc").forGetter(PerspectivesCodec::groundLoc),
            Identifier.CODEC.optionalFieldOf("fixedLoc").forGetter(PerspectivesCodec::fixedLoc),
            Identifier.CODEC.optionalFieldOf("hand").forGetter(PerspectivesCodec::hand),
            Identifier.CODEC.optionalFieldOf("hand3rd").forGetter(PerspectivesCodec::hand3rd)
    ).apply(instance, PerspectivesCodec::new));

    public PerspectivesCodec withDefaults(Identifier defaultId) {
        return new PerspectivesCodec(
                headLoc.or(() -> Optional.of(defaultId)),
                guiLoc.or(() -> Optional.of(defaultId)),
                groundLoc.or(() -> Optional.of(defaultId)),
                fixedLoc.or(() -> Optional.of(defaultId)),
                hand.or(() -> Optional.of(defaultId)),
                hand3rd.or(() -> Optional.of(defaultId))
        );
    }
}

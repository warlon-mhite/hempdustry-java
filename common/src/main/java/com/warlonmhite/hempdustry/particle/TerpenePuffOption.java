package com.warlonmhite.hempdustry.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.block.custom.stash.StashNose;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

/**
 * {@code hempdustry:terpene_puff}: the puff a Stash Jar lets off when an empty hand opens it, sent by
 * the server to every player near enough to see particles, the opener included. One particle on the
 * wire, an emitter that plays the whole puff on each client: the jar's {@link StashNose} picks the
 * choreography, {@code colour} (RGB) is the smoke colour of what came out. In a command the colour and
 * the nose follow the particle's id ({@code hempdustry:terpene_puff 16777215 epic}).
 */
public record TerpenePuffOption(int colour, StashNose nose) implements ParticleOptions {
    private static final Codec<StashNose> NOSE_CODEC = Codec.STRING.xmap(TerpenePuffOption::noseNamed,
            nose -> nose.name().toLowerCase(Locale.ROOT));

    public static final Codec<TerpenePuffOption> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("color").forGetter(TerpenePuffOption::colour),
            NOSE_CODEC.fieldOf("nose").forGetter(TerpenePuffOption::nose)
    ).apply(instance, TerpenePuffOption::new));

    /** How the type reads one of these from a command and from a packet. */
    public static final ParticleOptions.Deserializer<TerpenePuffOption> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public TerpenePuffOption fromCommand(ParticleType<TerpenePuffOption> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            int colour = reader.readInt();
            reader.expect(' ');
            return new TerpenePuffOption(colour, noseNamed(reader.readUnquotedString()));
        }

        @Override
        public TerpenePuffOption fromNetwork(ParticleType<TerpenePuffOption> type, FriendlyByteBuf buf) {
            return new TerpenePuffOption(buf.readInt(), buf.readEnum(StashNose.class));
        }
    };

    private static StashNose noseNamed(String name) {
        for (StashNose nose : StashNose.values()) {
            if (nose.name().equalsIgnoreCase(name)) {
                return nose;
            }
        }
        return StashNose.STALE;
    }

    @Override
    public ParticleType<TerpenePuffOption> getType() {
        return ModParticles.TERPENE_PUFF;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeInt(colour);
        buf.writeEnum(nose);
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(getType()) + " " + colour + " " + nose.name().toLowerCase(Locale.ROOT);
    }
}

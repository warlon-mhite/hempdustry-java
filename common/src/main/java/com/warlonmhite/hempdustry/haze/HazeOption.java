package com.warlonmhite.hempdustry.haze;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.particle.ModParticles;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * {@code hempdustry:haze}: a handful of small clouds hanging in a smoky room, each in a block of its air and in the
 * colour of one of the breaths that filled it. The server sends one every {@link Hotbox#STEP} ticks while the room
 * stays closed, and each client hangs the clouds over the next such stretch, so the haze never beats like a pulse.
 * Nothing tells a client that a room was opened: clouds live {@link #LIFE} ticks, so a room whose haze is no longer
 * renewed is clear that much later.
 */
public record HazeOption(List<Cloud> clouds) implements ParticleOptions {
    /** How long a cloud hangs, in ticks: what is left to see three seconds after the last was sent is nothing. */
    public static final int LIFE = 50;
    /** More clouds than a room ever sends at once. */
    public static final int MOST = 64;

    /** One cloud, so many blocks from where the particle was sent, in {@code colour} (RGB). */
    public record Cloud(int x, int y, int z, int colour) {
        private static final Codec<Cloud> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("x", 0).forGetter(Cloud::x),
                Codec.INT.optionalFieldOf("y", 0).forGetter(Cloud::y),
                Codec.INT.optionalFieldOf("z", 0).forGetter(Cloud::z),
                Codec.INT.fieldOf("color").forGetter(Cloud::colour)
        ).apply(instance, Cloud::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, Cloud> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, cloud -> zigzag(cloud.x()),
                ByteBufCodecs.VAR_INT, cloud -> zigzag(cloud.y()),
                ByteBufCodecs.VAR_INT, cloud -> zigzag(cloud.z()),
                ByteBufCodecs.INT, Cloud::colour,
                (x, y, z, colour) -> new Cloud(unzigzag(x), unzigzag(y), unzigzag(z), colour));

        /** A small number either side of zero as a small positive one, so it goes out as one byte. */
        private static int zigzag(int value) {
            return (value << 1) ^ (value >> 31);
        }

        private static int unzigzag(int value) {
            return (value >>> 1) ^ -(value & 1);
        }
    }

    public static final MapCodec<HazeOption> CODEC = Cloud.CODEC.listOf(0, MOST).fieldOf("clouds")
            .xmap(HazeOption::new, HazeOption::clouds);

    public static final StreamCodec<RegistryFriendlyByteBuf, HazeOption> STREAM_CODEC =
            Cloud.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).map(HazeOption::new, HazeOption::clouds);

    public HazeOption {
        clouds = List.copyOf(clouds);
    }

    @Override
    public ParticleType<?> getType() {
        return ModParticles.HAZE;
    }
}

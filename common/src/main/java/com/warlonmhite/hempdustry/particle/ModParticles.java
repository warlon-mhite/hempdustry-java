package com.warlonmhite.hempdustry.particle;

import com.mojang.serialization.Codec;
import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public class ModParticles {

    public static final SimpleParticleType AROMA = registerParticle("aroma", new SimpleParticleType(false) {
    });

    /**
     * Vapour: the vaporizer's exhale when no terpene colours it, and the Infuser's steam. Vanilla's cloud puff to the
     * eye, but one that stays in the air: vanilla's own sinks to the feet of any player within two blocks.
     */
    public static final SimpleParticleType VAPOUR = registerParticle("vapour", new SimpleParticleType(false) {
    });

    /**
     * The three particles a terpene tints, each carrying its colour already mixed: the exhale of a
     * spliff, pipe or bong (vanilla's cosy campfire smoke, a third of the colour in its grey), the
     * vaporizer's ({@link #VAPOUR}, a quarter in its white), and the ripe plant's aroma wisp (the
     * smoke's share). A load or a plant with no terpene keeps the plain particle.
     */
    public static final ParticleType<ColorParticleOption> TERPENE_SMOKE = registerColored("terpene_smoke");
    public static final ParticleType<ColorParticleOption> TERPENE_VAPOUR = registerColored("terpene_vapour");
    public static final ParticleType<ColorParticleOption> TERPENE_AROMA = registerColored("terpene_aroma");

    /**
     * A Stash Jar opened by hand: one emitter that plays a whole puff on the client, from a sour reek to
     * an epic aroma ({@link TerpenePuffOption}). Not always shown: the opener's particle setting decides.
     */
    public static final ParticleType<TerpenePuffOption> TERPENE_PUFF = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "terpene_puff"),
            new ParticleType<TerpenePuffOption>(false, TerpenePuffOption.DESERIALIZER) {
                @Override
                public Codec<TerpenePuffOption> codec() {
                    return TerpenePuffOption.CODEC;
                }
            });

    /**
     * A running Grow Fan's air: a faint puff that leaves the grille and drifts down the lane the fan blows on,
     * to its far edge ({@link FanPuffOption}). Spawned on the client by the fan, as a damp plant's drips are.
     */
    public static final ParticleType<FanPuffOption> FAN_PUFF = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "fan_puff"), new ParticleType<FanPuffOption>(false, FanPuffOption.DESERIALIZER) {
                @Override
                public Codec<FanPuffOption> codec() {
                    return FanPuffOption.CODEC;
                }
            });

    private static SimpleParticleType registerParticle(String name, SimpleParticleType type) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, new ResourceLocation(Hempdustry.MOD_ID, name), type);
    }

    private static ParticleType<ColorParticleOption> registerColored(String name) {
        ParticleType<ColorParticleOption> type = new ParticleType<>(false, ColorParticleOption.DESERIALIZER) {
            @Override
            public Codec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }
        };
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, new ResourceLocation(Hempdustry.MOD_ID, name), type);
    }

    public static void registerParticles() {
        Hempdustry.LOGGER.info("Registering Particles for " + Hempdustry.MOD_ID);
    }
}

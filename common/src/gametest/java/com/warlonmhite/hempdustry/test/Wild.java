package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.platform.Registration;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.world.gen.WildPatchFeature;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkBiomeContainer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.placement.ConfiguredDecorator;
import net.minecraft.world.level.levelgen.placement.FeatureDecorator;

/**
 * What the tests of the wild plants ask of 1.16.5's world generation, where a patch is one feature, a biome is
 * picked by a selector rather than a tag, and no command changes a biome.
 */
final class Wild {
    private Wild() {
    }

    /** The configured feature the mod registers under {@code key}, as the world's registries hold it. */
    static ConfiguredFeature<?, ?> feature(ServerLevel level, ResourceKey<ConfiguredFeature<?, ?>> key) {
        return level.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).getOrThrow(key);
    }

    /** The patch a small-or-big selector places nine times in ten; any other feature is its own. */
    static ConfiguredFeature<?, ?> small(ConfiguredFeature<?, ?> feature) {
        return feature.config() instanceof RandomFeatureConfiguration selector ? selector.defaultFeature.get() : feature;
    }

    /**
     * One try of {@code patch} on its very centre: the newer lines' plant inside a patch, a feature of its own there.
     * On 1.16.5 a patch asks its questions of each spot itself, so this is the same patch, with the same questions
     * and the same plant, scattered over nothing and tried once.
     */
    static ConfiguredFeature<?, ?> onePlant(ConfiguredFeature<?, ?> patch) {
        if (patch.feature() instanceof WildPatchFeature) {
            return new WildPatchFeature(CountConfiguration.CODEC, 0, 0, plantOf(patch)).configured(new CountConfiguration(1));
        }
        if (patch.feature() == Feature.RANDOM_PATCH && patch.config() instanceof RandomPatchConfiguration config) {
            RandomPatchConfiguration.GrassConfigurationBuilder one = new RandomPatchConfiguration.GrassConfigurationBuilder(
                    config.stateProvider, config.blockPlacer).whitelist(config.whitelist).blacklist(config.blacklist)
                    .tries(1).xspread(0).yspread(0).zspread(0).noProjection();
            if (config.canReplace) {
                one.canReplace();
            }
            if (config.needWater) {
                one.needWater();
            }
            return Feature.RANDOM_PATCH.configured(one.build());
        }
        throw new IllegalArgumentException("no patch of plants: " + patch.feature());
    }

    /** The plant a patch of the mod's own sets down. */
    static WildPatchFeature.Plant plantOf(ConfiguredFeature<?, ?> patch) {
        return (WildPatchFeature.Plant) read(WildPatchFeature.class, "plant", patch.feature());
    }

    /** The kind of placement a configured one is, which vanilla keeps to itself. */
    static FeatureDecorator<?> decoratorOf(ConfiguredDecorator<?> placement) {
        return (FeatureDecorator<?>) read(ConfiguredDecorator.class, "decorator", placement);
    }

    private static Object read(Class<?> owner, String name, Object from) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(from);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner + " no longer keeps its " + name + " where the tests read it", e);
        }
    }

    /** Whether {@code selector} takes {@code biome}, asked with the id and the category the biome declares. */
    static boolean grows(ServerLevel level, Registration.BiomeSelector selector, ResourceKey<Biome> biome) {
        Biome declared = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getOrThrow(biome);
        return selector.test(biome.location(), declared.getBiomeCategory());
    }

    /** The ids of every feature {@code biome} is decorated with, once the loader has added the mods' to it. */
    static Set<ResourceLocation> decorations(ServerLevel level, ResourceKey<Biome> biome) {
        Registry<ConfiguredFeature<?, ?>> features = level.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY);
        Set<ResourceLocation> ids = new HashSet<>();
        for (List<Supplier<ConfiguredFeature<?, ?>>> step : level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY)
                .getOrThrow(biome).getGenerationSettings().features()) {
            for (Supplier<ConfiguredFeature<?, ?>> feature : step) {
                // A mod hands the loader its own object, vanilla's come from the world's registry.
                ResourceLocation id = features.getKey(feature.get());
                if (id == null) {
                    id = BuiltinRegistries.CONFIGURED_FEATURE.getKey(feature.get());
                }
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    /** The middle of a chunk at {@code y}: a patch round it stays inside the one chunk. */
    static BlockPos middle(ChunkPos chunk, int y) {
        return new BlockPos(chunk.getMinBlockX() + 7, y, chunk.getMinBlockZ() + 7);
    }

    /** {@code biome} over the 9-block square round {@code at}. */
    static void fillBiome(GameTestHelper context, BlockPos at, String biome) {
        fillBiome(context, at.offset(-4, -4, -4), at.offset(4, 4, 4),
                ResourceKey.create(Registry.BIOME_REGISTRY, new ResourceLocation(biome)));
    }

    /**
     * Every 4×4 column of biome cells the box touches, from the world's bottom to its top, as /fillbiome sets a box
     * from 1.19.3 on. The whole column, because 1.16.5's overworld has one biome a column and reads it off the lowest
     * cell. A chunk keeps its cells in a private array and no command writes it, so the array is written.
     */
    static void fillBiome(GameTestHelper context, BlockPos from, BlockPos to, ResourceKey<Biome> key) {
        ServerLevel world = context.getLevel();
        Biome biome = world.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getOrThrow(key);
        BlockPos a = context.absolutePos(from);
        BlockPos b = context.absolutePos(to);
        try {
            Field cells = ChunkBiomeContainer.class.getDeclaredField("biomes");
            cells.setAccessible(true);
            for (int x = a.getX() >> 2; x <= b.getX() >> 2; x++) {
                for (int z = a.getZ() >> 2; z <= b.getZ() >> 2; z++) {
                    LevelChunk chunk = world.getChunk(x >> 2, z >> 2);
                    Biome[] biomes = (Biome[]) cells.get(chunk.getBiomes());
                    for (int y = 0; y <= ChunkBiomeContainer.VERTICAL_MASK; y++) {
                        // ChunkBiomeContainer#getNoiseBiome's own indexing: y, then z, then x, two bits each across.
                        biomes[y << 4 | (z & ChunkBiomeContainer.HORIZONTAL_MASK) << 2
                                | (x & ChunkBiomeContainer.HORIZONTAL_MASK)] = biome;
                    }
                    chunk.markUnsaved();
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

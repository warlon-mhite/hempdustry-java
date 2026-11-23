package com.warlonmhite.hempdustry.balance;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The numbers a datapack can rebalance without touching the code: how each smokeable smokes
 * ({@link DeviceStats}), what an edible does ({@link EdibleBundle}) and what a green-out costs
 * ({@link GreenOut}), how powdery mildew reads a plant's climate ({@link GrowClimate}), and what a plant's
 * genetics are worth ({@link Genetics}). Five dynamic registries in the image of the strain one, loaded per world
 * from {@code data/<namespace>/hempdustry/<device|edible|green_out|grow_climate|genetics>/<id>.json}.
 *
 * <p>The mod ships its own numbers as those files, written by datagen from the built-in values, so a
 * world that never touches them plays exactly as before. The server's config keeps the last word:
 * its multipliers, caps and switches apply on top of whatever a datapack asks for.
 *
 * <p>What stays code: a device's durability and enchantability, because they are item components
 * and a datapack cannot set those for any item, vanilla's included; the four edible tiers, because
 * the tier is an effect amplifier and a block state on the Space Cake; and what a green-out
 * <em>does</em>, as opposed to how much of it.
 */
public final class ModBalance {
    private ModBalance() {
    }

    private static final Set<ResourceKey<?>> WARNED = ConcurrentHashMap.newKeySet();

    /** Its five registries are registered with the strains' ({@link Hempdustry#registerDynamicRegistries}). */
    public static void registerBalance() {
        Hempdustry.LOGGER.info("Registering Balance for " + Hempdustry.MOD_ID);
        Genetics.trackRunningServer();
    }

    /**
     * The loaded entry for {@code key}, or {@code builtIn} when this world has none. The mod's own
     * files are always loaded, so a miss means its data pack was switched off. The game carries on
     * with the numbers the mod shipped with, and says so once rather than on every hit.
     */
    static <T> T entry(HolderLookup.Provider registries, ResourceKey<T> key, T builtIn) {
        ResourceKey<Registry<T>> registryKey = ResourceKey.createRegistryKey(key.registry());
        return registries.<T>lookup(registryKey)
                .flatMap(registry -> registry.get(key))
                .map(Holder.Reference::value)
                .orElseGet(() -> {
                    if (WARNED.add(key)) {
                        Hempdustry.LOGGER.warn("{} is missing from this world's data packs; using the built-in numbers", key);
                    }
                    return builtIn;
                });
    }
}

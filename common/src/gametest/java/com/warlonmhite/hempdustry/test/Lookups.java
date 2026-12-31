package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** The world's datapack registries with one of them written by a test, as a data pack or another server would have it. */
final class Lookups {
    private Lookups() {
    }

    /** {@code real}, but {@code registry} holds {@code entries} and nothing else, in that order. */
    static <E> HolderLookup.Provider with(HolderLookup.Provider real, ResourceKey<Registry<E>> registry,
                                          List<Holder.Reference<E>> entries) {
        HolderLookup.RegistryLookup<E> written = new HolderLookup.RegistryLookup<E>() {
            @Override
            public ResourceKey<? extends Registry<? extends E>> key() {
                return registry;
            }

            @Override
            public Stream<Holder.Reference<E>> listElements() {
                return entries.stream();
            }

            @Override
            public Optional<Holder.Reference<E>> get(ResourceKey<E> key) {
                return entries.stream().filter(entry -> entry.key().equals(key)).findFirst();
            }
        };
        return new HolderLookup.Provider() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return key.equals(registry) ? Optional.of((HolderLookup.RegistryLookup<T>) (Object) written) : real.lookup(key);
            }
        };
    }
}

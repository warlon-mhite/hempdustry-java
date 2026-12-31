package com.warlonmhite.hempdustry.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleReloadableResourceManager;

/**
 * Which packs hold a data file, and each one's copy of it: the newer lines' {@code getResourceStack}, whose
 * 1.16.5 forebear leaves the packs out or is on the client alone.
 */
public final class PackFiles {

    /** One pack's copy of a file. */
    public static final class Copy {
        private final PackResources pack;
        private final ResourceLocation file;

        private Copy(PackResources pack, ResourceLocation file) {
            this.pack = pack;
            this.file = file;
        }

        /** The pack's name, as the game lists it: a datapack's folder or file, a mod's jar. */
        public String pack() {
            return pack.getName();
        }

        public PackResources source() {
            return pack;
        }

        public Reader open() throws IOException {
            return new BufferedReader(new InputStreamReader(pack.getResource(PackType.SERVER_DATA, file), StandardCharsets.UTF_8));
        }
    }

    private PackFiles() {
    }

    /** The data the server runs with. */
    public static ResourceManager of(MinecraftServer server) {
        return server.resources.getResourceManager();
    }

    /** Every pack's copy of {@code file}, lowest first: the last one is the file the game read. */
    public static List<Copy> stack(ResourceManager resources, ResourceLocation file) {
        List<Copy> copies = new ArrayList<>();
        if (!(resources instanceof SimpleReloadableResourceManager)) {
            return copies;
        }
        FallbackResourceManager namespace = ((SimpleReloadableResourceManager) resources).namespacedPacks.get(file.getNamespace());
        if (namespace != null) {
            for (PackResources pack : namespace.fallbacks) {
                if (pack.hasResource(PackType.SERVER_DATA, file)) {
                    copies.add(new Copy(pack, file));
                }
            }
        }
        return copies;
    }
}

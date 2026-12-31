package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.registry.DataRegistries;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * The mod's datapack registries on their way to a client. Minecraft 1.16.5 sends no registry a mod adds, so the
 * packet is the mod's own ({@link DataRegistries#write} and {@link DataRegistries#read}), and nothing of vanilla's
 * checks it.
 */
public final class DatapackSyncGameTest {

    /**
     * A client holds exactly what the server loaded: every registry the mod declares, every entry, every value. An
     * entry a client cannot read is left out with a line in its log, so a strain whose codec writes something it does
     * not read back would only be missing in play.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void aClientReadsWhatTheServerSent(GameTestHelper context) {
        CompoundTag sent = DataRegistries.SERVER.write();
        try {
            DataRegistries.CLIENT.read(sent);
            int registries = 0;
            for (TestPlatform.RegistryData<?> declared : TestPlatform.dynamicRegistries()) {
                compare(context, declared.key());
                registries++;
            }
            context.assertTrue(registries >= 7, "only " + registries + " registries of the mod's were compared");
        } finally {
            DataRegistries.CLIENT.clear();
        }
        context.succeed();
    }

    private static <T> void compare(GameTestHelper context, ResourceKey<? extends Registry<T>> registry) {
        HolderLookup.RegistryLookup<T> server = DataRegistries.SERVER.lookupOrThrow(registry);
        HolderLookup.RegistryLookup<T> client = DataRegistries.CLIENT.lookupOrThrow(registry);
        List<Holder.Reference<T>> loaded = server.listElements().collect(Collectors.toList());
        context.assertTrue(!loaded.isEmpty(), "the server loaded no " + registry.location());
        Line.equal(context, client.listElements().map(entry -> entry.key().location()).collect(Collectors.toList()),
                loaded.stream().map(entry -> entry.key().location()).collect(Collectors.toList()),
                "the " + registry.location() + " entries a client was sent");
        for (Holder.Reference<T> entry : loaded) {
            Line.equal(context, client.getOrThrow(entry.key()).value(), entry.value(),
                    "a client's " + registry.location() + " " + entry.key().location());
        }
    }

    /**
     * Whoever reads the registries while a server's new copy comes in finds the old one or the new one, never an empty
     * one: they are asked off any thread (a recipe viewer's, a chunk builder's), and {@code /reload} sends them mid-play.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aReaderNeverFindsNoStrainsAsTheyAreSentAgain(GameTestHelper context) {
        CompoundTag sent = DataRegistries.SERVER.write();
        AtomicBoolean done = new AtomicBoolean();
        AtomicInteger missing = new AtomicInteger();
        AtomicInteger looks = new AtomicInteger();
        try {
            DataRegistries.CLIENT.read(sent);
            Thread reader = new Thread(() -> {
                while (!done.get()) {
                    looks.incrementAndGet();
                    if (Strain.all(DataRegistries.CLIENT).isEmpty()) {
                        missing.incrementAndGet();
                    }
                }
            }, "hempdustry-test-reader");
            reader.setDaemon(true);
            reader.start();
            for (int i = 0; i < 200; i++) {
                DataRegistries.CLIENT.read(sent);
            }
            done.set(true);
            reader.join(5000L);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } finally {
            done.set(true);
            DataRegistries.CLIENT.clear();
        }
        context.assertTrue(looks.get() > 1000, "test setup: the reader looked only " + looks.get() + " times");
        context.assertTrue(missing.get() == 0, missing.get() + " of " + looks.get()
                + " looks at the strains found none while the server's copy was read again");
        context.succeed();
    }
}

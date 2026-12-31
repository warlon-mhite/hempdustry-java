package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.util.PackFiles;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.StrainOverrides;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.List;
import com.google.common.collect.ImmutableList;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/** A datapack file replacing one of the mod's strains is held against the mod's own file, key by key. */
public final class StrainOverridesGameTest {
    private StrainOverridesGameTest() {
    }

    /**
     * Beldía's file as 2.1 wrote it (no chemotype, terpene, potency or plant) lacks what the mod's own file
     * sets; the mod's own file lacks nothing; a key named, even to the default, is the file's own choice.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 20)
    public static void aStrainFileFromAnOlderVersionIsNamed(GameTestHelper context) {
        JsonObject ours = modsOwn(context, "beldia");
        JsonObject old = Line.copy(ours);
        for (String key : ImmutableList.of("chemotype", "terpene", "smoke_color", "potency", "jar_color", "plant")) {
            old.remove(key);
        }
        List<String> missing = StrainOverrides.missingKeys(old, ours);
        context.assertTrue(missing.equals(ImmutableList.of("chemotype", "plant", "potency", "terpene")),
                "a 2.1 copy of Beldía's file lacks " + missing + ", not [chemotype, plant, potency, terpene]");

        context.assertTrue(StrainOverrides.missingKeys(ours, ours).isEmpty(),
                "the mod's own Beldía file lacks something of itself");

        JsonObject chosen = Line.copy(old);
        chosen.addProperty("chemotype", "thc_dominant");
        context.assertTrue(!StrainOverrides.missingKeys(chosen, ours).contains("chemotype"),
                "a file naming the default chemotype is still told it lacks one");

        // Purple Kush's file is written in full: its numbers are its own, not whatever the default becomes.
        JsonObject kush = modsOwn(context, "indica");
        for (String key : ImmutableList.of("chemotype", "potency", "plant")) {
            context.assertTrue(kush.has(key), "Purple Kush's own file leaves out " + key);
        }
        context.assertTrue(kush.getAsJsonObject("plant").has("grow_quality") && kush.getAsJsonObject("potency").has("base"),
                "Purple Kush's sheets are not written in full: " + kush);

        // The file held against the mod's is the one the running strain came from: a file a load condition turned
        // off sits on top of the stack but reads as something else, and is passed over; one that loaded is named.
        var registries = DataRegistries.of(context.getLevel());
        Strain running = registries.lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(ModStrains.BELDIA).value();
        context.assertTrue(StrainOverrides.loadedFile(ImmutableList.of(ours, old), running) == 0,
                "a 2.1 copy turned off by its load condition was taken for the file that loaded");
        Strain fromOld = Strain.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, old).getOrThrow(false, error -> { });
        context.assertTrue(StrainOverrides.loadedFile(ImmutableList.of(ours, old), fromOld) == 1,
                "the 2.1 copy that loaded was not taken for the file that loaded");
        context.succeed();
    }

    private static JsonObject modsOwn(GameTestHelper context, String strain) {
        ResourceLocation id = new ResourceLocation("hempdustry", "hempdustry/strain/" + strain + ".json");
        PackFiles.Copy shipped = PackFiles.stack(PackFiles.of(context.getLevel().getServer()), id).get(0);
        try (Reader reader = shipped.open()) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

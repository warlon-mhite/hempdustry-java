package com.warlonmhite.hempdustry.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.balance.DeviceStats;
import com.warlonmhite.hempdustry.balance.EdibleBundle;
import com.warlonmhite.hempdustry.balance.GreenOut;
import com.warlonmhite.hempdustry.strain.Strain;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;

/**
 * A data pack's file with a wrong value in it is refused, whichever value it is: the newer versions read the mod's
 * data-pack registries so, and a pack written for one version should load or fail alike on every other. 1.20.1's
 * DataFixerUpper reads an optional field that is there but wrong as if it were left out, so each optional field of
 * these files is read through {@code Codecs.optionalField} instead.
 *
 * <p>Swept, not named: every file the mod ships in the four registries a data pack writes (strains, devices,
 * edibles, green-out) has each of its values, at every depth, replaced in turn by a value of another kind, and
 * must then fail to parse. A field added later is held to it the day a shipped file carries it.
 */
public class StrictDataGameTest {

    /** The data-pack registries the mod reads, by their folder under {@code data/<namespace>/hempdustry/}. */
    private static final Map<String, Codec<?>> FOLDERS = Map.of(
            "strain", Strain.CODEC,
            "device", DeviceStats.CODEC,
            "edible", EdibleBundle.CODEC,
            "green_out", GreenOut.CODEC);

    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void aWrongValueInADataFileIsRefused(GameTestHelper context) {
        DynamicOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, context.getLevel().registryAccess());
        Map<String, String> findings = new TreeMap<>();
        int files = 0;
        int values = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            Codec<?> codec = codecOf(file.getKey());
            if (codec == null) {
                continue;
            }
            JsonElement root = Sweep.json(file.getValue());
            if (codec.parse(ops, root).result().isEmpty()) {
                findings.put(file.getKey(), "does not load as shipped: " + codec.parse(ops, root).error().orElseThrow().message());
                continue;
            }
            files++;
            values += spoil(root, root, "", codec, ops, file.getKey(), findings);
        }
        Sweep.atLeast(context, "data-pack files", files, 24);
        Sweep.atLeast(context, "values in them", values, 500);
        Sweep.report(context, "every value of a shipped data file, written wrong, makes the file fail", findings, Map.of());
        context.succeed();
    }

    /** The codec a file of the mod's data-pack registries is read with, or {@code null} for any other file. */
    private static Codec<?> codecOf(String path) {
        for (Map.Entry<String, Codec<?>> folder : FOLDERS.entrySet()) {
            if (path.startsWith("data/hempdustry/hempdustry/" + folder.getKey() + "/") && path.endsWith(".json")) {
                return folder.getValue();
            }
        }
        return null;
    }

    /**
     * Writes each value under {@code node} wrong in turn, parses the whole file, and puts the value back.
     *
     * @return how many values were tried
     */
    private static int spoil(JsonElement root, JsonElement node, String path, Codec<?> codec,
                             DynamicOps<JsonElement> ops, String file, Map<String, String> findings) {
        int tried = 0;
        if (node.isJsonObject()) {
            JsonObject object = node.getAsJsonObject();
            for (String key : new ArrayList<>(object.keySet())) {
                JsonElement value = object.get(key);
                JsonElement wrong = wrong(value);
                object.add(key, wrong);
                if (codec.parse(ops, root).result().isPresent()) {
                    findings.put(file + " " + path + "/" + key, "read with " + wrong + " in place of " + value);
                }
                object.add(key, value);
                tried++;
                tried += spoil(root, value, path + "/" + key, codec, ops, file, findings);
            }
        } else if (node.isJsonArray()) {
            JsonArray array = node.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                tried += spoil(root, array.get(i), path + "[" + i + "]", codec, ops, file, findings);
            }
        }
        return tried;
    }

    /** A value of another kind: a word where there was a number, flag, list or object; a list of a list for a word. */
    private static JsonElement wrong(JsonElement value) {
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            JsonArray outer = new JsonArray();
            outer.add(new JsonArray());
            return outer;
        }
        return new JsonPrimitive("not a value");
    }
}

package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.platform.Services;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.warlonmhite.hempdustry.Hempdustry;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.config.ClientConfig;
import com.warlonmhite.hempdustry.config.ConfigReport;
import com.warlonmhite.hempdustry.config.EffectPolicy;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.config.ShownConfig;
import com.warlonmhite.hempdustry.network.ServerSettings;
import com.warlonmhite.hempdustry.config.ModGameRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.stream.Collectors;

/**
 * A config file the mod cannot read is left alone, and the settings already running stay.
 *
 * <p>It used to be written over with every default, so one typo in a server's
 * {@code config/hempdustry.json} -- by hand, then {@code /hempdustry reload} -- quietly replaced
 * everything else the owner had set in it. Each broken file below is one way that happened.
 *
 * <p>Everything happens inside one tick, and the real file is put back in a {@code finally}: the
 * config is global, and a test that left it changed would change every other test's numbers.
 */
public final class ConfigGameTest {

    private static final String[] UNREADABLE = {
            "{ \"effects\": { \"maxBuffLevel\": 3, }",           // not JSON: cut off mid-edit
            "[ \"effects\" ]"                                    // JSON, but not an object
    };

    /** Files that read, each with one thing in them that does not, and what that thing is called. */
    private static final Map<String, String> ONE_BAD_THING = ImmutableMap.of(
            "{ \"effects\": { \"maxLevel\": \"four\" } }", "effects.maxLevel",  // a word where a number goes
            "{ \"effects\": 3 }", "effects");                                    // a whole section replaced by a number

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBrokenConfigIsLeftAlone(GameTestHelper context) {
        Path path = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
        byte[] original = read(path);
        try {
            HempdustryConfig running = HempdustryConfig.get();
            for (String broken : UNREADABLE) {
                write(path, broken);
                context.assertFalse(HempdustryConfig.load(), "load() reported success on: " + broken);
                context.assertTrue(broken.equals(new String(read(path), StandardCharsets.UTF_8)),
                        "the file was written over after failing to read: " + broken);
                context.assertTrue(HempdustryConfig.get() == running,
                        "the running config changed after failing to read: " + broken);
            }
            for (var bad : ONE_BAD_THING.entrySet()) {
                write(path, bad.getKey());
                HempdustryConfig.Outcome outcome = HempdustryConfig.loadFile();
                context.assertTrue(outcome.read() && !outcome.applied() && outcome.kept().equals(ImmutableList.of(bad.getValue())),
                        "a file with one bad thing in it came out as " + outcome + ", not read but for " + bad.getValue()
                                + ": " + bad.getKey());
                context.assertTrue(bad.getKey().equals(new String(read(path), StandardCharsets.UTF_8)),
                        "the file was written over after failing to read part of it: " + bad.getKey());
                context.assertTrue(HempdustryConfig.get().effects().equals(running.effects()),
                        "the running effects changed after failing to read them: " + bad.getKey());
            }

            // And a good file still goes in: a field it leaves out keeps its default, and the file
            // comes back out complete.
            write(path, "{ \"effects\": { \"maxBuffLevel\": 3 } }");
            context.assertTrue(HempdustryConfig.load(), "a valid file was refused");
            context.assertTrue(HempdustryConfig.get().effects().maxBuffLevel() == 3,
                    "maxBuffLevel 3 was not applied: " + HempdustryConfig.get().effects().maxBuffLevel());
            String rewritten = new String(read(path), StandardCharsets.UTF_8);
            context.assertTrue(rewritten.contains("\"maxLevel\"") && rewritten.contains("\"cropGrowthMultiplier\""),
                    "a valid file was not written back complete");
        } finally {
            write(path, original);
            HempdustryConfig.load();
        }
        context.succeed();
    }

    /**
     * One bad value costs that value alone. A server set to industrial hemp only, with a typo in another setting,
     * comes up still industrial hemp only: every value that reads is applied, the bad one keeps what was running (the
     * last good read's, not the default), a section that is not a section keeps its own, and the file is left as it
     * is. The client's own file is read the same way.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void oneBadValueCostsOnlyItself(GameTestHelper context) {
        Path path = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
        withConfig("{ \"effects\": { \"maxLevel\": 6 }, \"loot\": { \"chanceMultiplier\": 0.5 } }", () -> {
            String file = "{ \"effects\": { \"enabled\": false, \"maxLevel\": \"four\", \"debuffs\": \"false\" },"
                    + " \"world\": { \"mildew\": false, \"cropGrowthMultiplier\": \"fast\" }, \"loot\": 3 }";
            write(path, file);
            HempdustryConfig.Outcome outcome = HempdustryConfig.loadFile();
            HempdustryConfig config = HempdustryConfig.get();
            context.assertTrue(outcome.read() && outcome.kept().equals(ImmutableList.of("effects.debuffs", "effects.maxLevel",
                            "world.cropGrowthMultiplier", "loot")) || outcome.read() && outcome.kept().equals(
                            ImmutableList.of("effects.maxLevel", "effects.debuffs", "world.cropGrowthMultiplier", "loot")),
                    "the bad values were reported as " + outcome);
            context.assertTrue(!config.effects().enabled() && !config.world().mildew(),
                    "a typo elsewhere took the good values with it: effects " + config.effects() + ", world " + config.world());
            context.assertTrue(config.effects().maxLevel() == 6 && config.effects().debuffs()
                            && config.world().cropGrowthMultiplier() == 1.0 && config.loot().chanceMultiplier() == 0.5,
                    "a bad value did not keep what was running: " + config);
            context.assertTrue(file.equals(new String(read(path), StandardCharsets.UTF_8)),
                    "a file with bad values in it was written over");
        });
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
            write(file, "{ \"client\": { \"biomeTintStrength\": 0.7 } }");
            context.assertTrue(ClientConfig.load(file, legacy), "a good client file was refused");
            String bad = "{ \"client\": { \"fanPuffs\": false, \"biomeTintStrength\": \"pale\" } }";
            write(file, bad);
            context.assertFalse(ClientConfig.load(file, legacy), "a client file with a bad value read as good");
            context.assertTrue(!ClientConfig.get().fanPuffs() && ClientConfig.get().biomeTintStrength() == 0.7,
                    "the client file's good value was not applied, or its bad one did not keep 0.7: " + ClientConfig.get());
            context.assertTrue(bad.equals(new String(read(file), StandardCharsets.UTF_8)),
                    "a client file with a bad value in it was written over");
        });
        context.succeed();
    }

    /**
     * A number that is no number ({@code NaN}, {@code Infinity}) never runs: in the file it is a bad value and keeps
     * what was running, and sent by a server to a client it takes the setting's default, where holding it to its
     * range would have kept {@code NaN} (a machine speed of {@code NaN} shows every batch done in one tick).
     */
    // Alone in its own batch: it rewrites the config file and the running config, which the tests of its batch read.
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200, batch = "config_file")
    public static void aNumberThatIsNoNumberNeverRuns(GameTestHelper context) {
        Path path = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
        withConfig("{ \"world\": { \"machineSpeedMultiplier\": 2.0 } }", () -> {
            write(path, "{ \"effects\": { \"durationMultiplier\": NaN, \"cooldownMultiplier\": Infinity },"
                    + " \"world\": { \"machineSpeedMultiplier\": NaN, \"cropGrowthMultiplier\": -Infinity },"
                    + " \"loot\": { \"chanceMultiplier\": NaN } }");
            HempdustryConfig.loadFile();
            HempdustryConfig config = HempdustryConfig.get();
            context.assertTrue(config.world().machineSpeedMultiplier() == 2.0
                            && Double.isFinite(config.effects().durationMultiplier())
                            && Double.isFinite(config.effects().cooldownMultiplier())
                            && Double.isFinite(config.world().cropGrowthMultiplier())
                            && Double.isFinite(config.loot().chanceMultiplier()),
                    "a file's setting that is no number ran, or did not keep what was running: " + config);
        });
        try {
            ShownConfig.receive(new ServerSettings(ImmutableMap.of(ServerSettings.MACHINE_SPEED, Double.NaN)));
            context.assertTrue(ShownConfig.machineSpeedMultiplier() == HempdustryConfig.World.DEFAULT.machineSpeedMultiplier(),
                    "a machine speed sent as NaN is shown as " + ShownConfig.machineSpeedMultiplier());
        } finally {
            ShownConfig.forget();
        }
        context.succeed();
    }

    /**
     * A key the mod does not know is named in a WARN, not read as its default without a word: a misspelled switch in
     * the config file or the client's own, and a misspelled number in a {@code genetics} or {@code grow_climate} file.
     * A section's {@code _comment} and a loader's condition key are never unknown, and the files the mod ships hold
     * no unknown key.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aMisspelledKeyIsNamed(GameTestHelper context) {
        JsonObject defaults = HempdustryConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.DEFAULT).getOrThrow(false, error -> { })
                .getAsJsonObject();
        String file = "{ \"world\": { \"_comment\": \"mine\", \"creepersSeekhemp\": false, \"mildew\": false },"
                + " \"efects\": { \"enabled\": false }, \"loot\": { \"discs\": true } }";
        Line.equal(context, ImmutableList.of("world.creepersSeekhemp", "efects"),
                HempdustryConfig.unknownKeys(new JsonParser().parse(file), defaults), "the unknown keys of " + file);
        List<String> warned = LogLines.warnings(() -> withConfig(file, () -> context.assertTrue(
                !HempdustryConfig.get().world().mildew() && HempdustryConfig.get().world().creepersSeekHemp(),
                "the file's known keys were not read, or a misspelled one was: " + HempdustryConfig.get().world())));
        for (String key : new String[] {"world.creepersSeekhemp", "efects"}) {
            context.assertTrue(warned.stream().anyMatch(line -> line.contains(" " + key + " is not a setting")),
                    "nothing warned about " + key + ": " + warned);
        }
        context.assertFalse(warned.stream().anyMatch(line -> line.contains("_comment") || line.contains("loot.")),
                "a comment or a known key was warned about: " + warned);
        inClientFolder(folder -> {
            Path client = folder.resolve(ClientConfig.FILE);
            write(client, "{ \"client\": { \"fanPuff\": false } }");
            List<String> lines = LogLines.warnings(() -> ClientConfig.load(client, folder.resolve(Hempdustry.MOD_ID + ".json")));
            context.assertTrue(lines.stream().anyMatch(line -> line.contains(" client.fanPuff is not a setting")),
                    "nothing warned about the client file's client.fanPuff: " + lines);
        });
        JsonObject genetics = Genetics.CODEC.encodeStart(JsonOps.INSTANCE, Genetics.BUILT_IN).getOrThrow(false, error -> { }).getAsJsonObject();
        JsonObject misspelled = Line.copy(genetics);
        misspelled.getAsJsonObject("tiers").getAsJsonObject("epic").addProperty("wieght", 0);
        misspelled.add("neoforge:conditions", new com.google.gson.JsonArray());
        Line.equal(context, ImmutableList.of("tiers.epic.wieght"), HempdustryConfig.unknownKeys(misspelled, genetics),
                "the unknown keys of a genetics file");
        Line.equal(context, ImmutableList.of(), ConfigReport.unknownRegistryKeys(context.getLevel().getServer()),
                "the unknown keys in the genetics and grow climate the server runs with");
        context.succeed();
    }

    /**
     * The {@code client} section of {@code hempdustry.json} is still clamped, but says nothing of it: nothing on a
     * server runs with it, and a dedicated server warning about a pack's tint every start would only puzzle its owner.
     * A game's own client file still says so when it moves a value, one started from this section included: the
     * section is written back as it was read, not clamped.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theOldClientSectionIsClampedQuietly(GameTestHelper context) {
        List<String> quiet = LogLines.warnings(() -> withConfig("{ \"client\": { \"biomeTintStrength\": 1.0E9 } }",
                () -> context.assertTrue(HempdustryConfig.get().client().biomeTintStrength() == 1.0,
                        "the old client section's tint was not clamped: " + HempdustryConfig.get().client())));
        context.assertTrue(quiet.stream().noneMatch(line -> line.contains("client.biomeTintStrength")),
                "the old client section warned on a server: " + quiet);
        withConfig("{ \"client\": { \"biomeTintStrength\": 1.0E9 } }", () -> {
            // Written back as read, so that a game starting its own client file from this one moves the value
            // there and says so; written back clamped, the move would already be made and nobody told.
            Path main = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
            String rewritten = new String(read(main), StandardCharsets.UTF_8);
            context.assertTrue(rewritten.contains("1.0E9"), "the old client section was written back clamped");
            inClientFolder(folder -> {
                Path started = folder.resolve(ClientConfig.FILE);
                List<String> said = LogLines.warnings(() -> ClientConfig.load(started, main));
                context.assertTrue(ClientConfig.get().biomeTintStrength() == 1.0
                                && said.stream().anyMatch(line -> line.contains("client.biomeTintStrength")),
                        "a client file started from the old section moved its tint without a word: "
                                + ClientConfig.get() + ", " + said);
            });
        });
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            write(file, "{ \"client\": { \"biomeTintStrength\": 1.0E9 } }");
            List<String> said = LogLines.warnings(() -> ClientConfig.load(file, folder.resolve(Hempdustry.MOD_ID + ".json")));
            context.assertTrue(ClientConfig.get().biomeTintStrength() == 1.0
                            && said.stream().anyMatch(line -> line.contains("client.biomeTintStrength")),
                    "a client file's tint was not clamped with a warning: " + ClientConfig.get() + ", " + said);
        });
        context.succeed();
    }

    /**
     * With effects off, nothing greens a player out. A green-out strips every buff of a kind the mod
     * grants -- a potion's or a beacon's too -- and the player's saturation, then locks smoking for a
     * minute; with {@code enabled} false its own effects are filtered to nothing, so a server running
     * hemp without the drugs lost all that on a strong hit for no reason the player could see.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void effectsOffMeansNoGreenOut(GameTestHelper context) {
        withConfig("{ \"effects\": { \"enabled\": false } }", () -> {
            for (int oneIn = 1; oneIn <= 100; oneIn++) {
                int odds = EffectPolicy.greenOutChanceOneIn(oneIn);
                context.assertTrue(odds == 0, "with effects off a hit still greens out one in " + odds
                        + " (one in " + oneIn + " at the defaults)");
            }
        });
        // The same off by the world's game rules, the file leaving them on: effects off filters every effect and
        // greens nobody out; green-outs off keeps the effects and only stops the green-outs.
        List<MobEffectInstance> speed = ImmutableList.of(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
        context.assertTrue(EffectPolicy.filter(speed).size() == 1 && EffectPolicy.greenOutChanceOneIn(10) == 10,
                "the control failed: at the defaults a Speed hit gave " + EffectPolicy.filter(speed)
                        + " and greened out one in " + EffectPolicy.greenOutChanceOneIn(10));
        GameRuleGameTest.withRule(context, ModGameRules.EFFECTS, false, () -> {
            context.assertTrue(EffectPolicy.filter(speed).isEmpty(), "with the effects game rule off a hit still gave "
                    + EffectPolicy.filter(speed));
            context.assertTrue(EffectPolicy.greenOutChanceOneIn(10) == 0, "with the effects game rule off a hit greens out one in "
                    + EffectPolicy.greenOutChanceOneIn(10));
        });
        GameRuleGameTest.withRule(context, ModGameRules.GREEN_OUTS, false, () -> {
            context.assertTrue(EffectPolicy.greenOutChanceOneIn(10) == 0, "with the green_outs game rule off a hit greens out "
                    + "one in " + EffectPolicy.greenOutChanceOneIn(10));
            context.assertTrue(EffectPolicy.filter(speed).size() == 1, "the green_outs game rule took a hit's effects: "
                    + EffectPolicy.filter(speed));
        });
        context.succeed();
    }

    /**
     * A client section written before the puff switches existed still loads: what it sets is applied, the two
     * switches it has never heard of come in on, and the file is written back with them in it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aClientSectionWithoutThePuffSwitchesLoads(GameTestHelper context) {
        withConfig("{ \"client\": { \"_comment\": \"an older build's comment\", \"updateCheck\": false,"
                + " \"biomeTintStrength\": 0.5, \"ripeAroma\": false } }", () -> {
            HempdustryConfig.Client client = HempdustryConfig.get().client();
            context.assertTrue(!client.updateCheck() && client.biomeTintStrength() == 0.5 && !client.ripeAroma(),
                    "an older client section was not applied: " + client);
            context.assertTrue(client.fanPuffs() && client.terpenePuffs(),
                    "switches an older file never named are not on: " + client);
            String rewritten = new String(read(Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json")),
                    StandardCharsets.UTF_8);
            context.assertTrue(rewritten.contains("\"fanPuffs\": true") && rewritten.contains("\"terpenePuffs\": true"),
                    "the file was not written back with the new switches in it");
        });
        context.succeed();
    }

    /**
     * A world section written before {@code plantStress} existed still loads: what it sets is applied, the switch it
     * has never heard of comes in on, and the file is written back with it in it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWorldSectionWithoutPlantStressLoads(GameTestHelper context) {
        withConfig("{ \"world\": { \"_comment\": \"an older build's comment\", \"cropGrowthMultiplier\": 2.0,"
                + " \"machineSpeedMultiplier\": 1.5, \"creepersSeekHemp\": false, \"mildew\": false } }", () -> {
            HempdustryConfig.World world = HempdustryConfig.get().world();
            context.assertTrue(world.cropGrowthMultiplier() == 2.0 && world.machineSpeedMultiplier() == 1.5
                    && !world.creepersSeekHemp() && !world.mildew(), "an older world section was not applied: " + world);
            context.assertTrue(world.plantStress(), "plantStress, which an older file never named, is not on: " + world);
            String rewritten = new String(read(Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json")),
                    StandardCharsets.UTF_8);
            context.assertTrue(rewritten.contains("\"plantStress\": true"),
                    "the file was not written back with plantStress in it");
        });
        context.succeed();
    }

    /**
     * A loot section written before its nine switches existed still loads: what it sets is applied, every switch it has
     * never heard of comes in on, and the file is written back with them in it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aLootSectionWithoutItsSwitchesLoads(GameTestHelper context) {
        withConfig("{ \"loot\": { \"_comment\": \"an older build's comment\", \"enabled\": true, \"chanceMultiplier\": 0.5 } }", () -> {
            HempdustryConfig.Loot loot = HempdustryConfig.get().loot();
            context.assertTrue(loot.enabled() && loot.chanceMultiplier() == 0.5, "an older loot section was not applied: " + loot);
            context.assertTrue(loot.grassSeeds() && loot.chestSeeds() && loot.chestBuds() && loot.archaeologySeeds()
                            && loot.barterSeeds() && loot.shipwreckFiber() && loot.fisherBait() && loot.fishingJunk() && loot.discs(),
                    "switches an older file never named are not on: " + loot);
            String rewritten = new String(read(Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json")),
                    StandardCharsets.UTF_8);
            for (String key : new String[]{"grassSeeds", "chestSeeds", "chestBuds", "archaeologySeeds", "barterSeeds",
                    "shipwreckFiber", "fisherBait", "fishingJunk", "discs"}) {
                context.assertTrue(rewritten.contains("\"" + key + "\": true"), "the file was not written back with " + key + " in it");
            }
        });
        context.succeed();
    }

    /**
     * Every key the config file holds is named in its section's {@code _comment} with its default, and a number with
     * the range it is clamped to: {@code key (default 4, 1-10)}. A pack maker reads the file, not the source, and a
     * comment written by hand drifts the day a default or a bound moves.
     *
     * <p>The defaults are what an empty file writes back out; the ranges are what a file with every number far below
     * and far above its bounds is clamped to, so the test reads both off the code that applies them.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyConfigKeyIsDescribedInItsComment(GameTestHelper context) {
        Path path = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
        byte[] original = read(path);
        Map<String, String> findings = new TreeMap<>();
        int keys = 0;
        try {
            JsonObject defaults = written(path, new JsonObject());
            keys += described(findings, "", defaults, written(path, everyNumber(defaults, -1_000_000_000, -1.0E9)),
                    written(path, everyNumber(defaults, 1_000_000_000, 1.0E9)));
        } finally {
            write(path, original);
            HempdustryConfig.load();
        }
        // And the client's own file, read the same way.
        int[] client = {0};
        inClientFolder(folder -> {
            JsonObject defaults = clientWritten(folder, new JsonObject());
            client[0] = described(findings, ClientConfig.FILE + " ", defaults,
                    clientWritten(folder, everyNumber(defaults, -1_000_000_000, -1.0E9)),
                    clientWritten(folder, everyNumber(defaults, 1_000_000_000, 1.0E9)));
        });
        Sweep.atLeast(context, "config keys described", keys, 35);
        Sweep.atLeast(context, "client file keys described", client[0], 6);
        Sweep.report(context, "Every config key is described in its comment", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Holds each key of {@code defaults} to its section's comment: named with its default, and a number with the range
     * {@code bottom} and {@code top} were clamped to. Returns how many keys it read.
     */
    private static int described(Map<String, String> findings, String file, JsonObject defaults, JsonObject bottom,
                                 JsonObject top) {
        int keys = 0;
        for (var section : defaults.entrySet()) {
            JsonObject values = section.getValue().getAsJsonObject();
            String comment = values.has("_comment") ? values.get("_comment").getAsString() : "";
            for (var key : values.entrySet()) {
                if (key.getKey().equals("_comment")) {
                    continue;
                }
                keys++;
                String where = file + section.getKey() + "." + key.getKey();
                Matcher said = Pattern.compile("(?<![A-Za-z])" + Pattern.quote(key.getKey())
                        + " \\(default ([^,;)]+)(?:, ([0-9.]+)-([0-9.]+))?").matcher(comment);
                if (!said.find()) {
                    findings.put(where, "is not named in the comment as \"" + key.getKey() + " (default …)\"");
                    continue;
                }
                JsonPrimitive value = key.getValue().getAsJsonPrimitive();
                if (!same(value, said.group(1))) {
                    findings.put(where, "the comment gives its default as " + said.group(1) + ", the code " + value);
                }
                // The main file's client section is written back as it was read, never clamped (a game starts its own
                // file from it, and moves a value there); its ranges are held below, on the client's own file.
                if (file.isEmpty() && section.getKey().equals("client")) {
                    continue;
                }
                if (value.isNumber()) {
                    JsonElement min = bottom.getAsJsonObject(section.getKey()).get(key.getKey());
                    JsonElement max = top.getAsJsonObject(section.getKey()).get(key.getKey());
                    if (said.group(2) == null) {
                        findings.put(where, "the comment gives no range; the code clamps it to " + min + "-" + max);
                    } else if (!same(min.getAsJsonPrimitive(), said.group(2))
                            || !same(max.getAsJsonPrimitive(), said.group(3))) {
                        findings.put(where, "the comment gives its range as " + said.group(2) + "-" + said.group(3)
                                + ", the code clamps it to " + min + "-" + max);
                    }
                } else if (said.group(2) != null) {
                    findings.put(where, "is not a number, but the comment gives it a range");
                }
            }
        }
        return keys;
    }

    /** Loads {@code json} as the client file in {@code folder} and reads back the file the mod wrote for it. */
    private static JsonObject clientWritten(Path folder, JsonObject json) {
        Path file = folder.resolve(ClientConfig.FILE);
        write(file, json.toString());
        if (!ClientConfig.load(file, folder.resolve(Hempdustry.MOD_ID + ".json"))) {
            throw new IllegalStateException("the test client file was refused: " + json);
        }
        return new JsonParser().parse(new String(read(file), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    // ----- the client's own file -----

    /**
     * A game with no {@code hempdustry-client.json} starts one from the {@code client} section of its
     * {@code hempdustry.json}, once: a section an older build wrote (no puff switches, no animations) is carried over
     * and the keys it never named come in at their defaults; {@code hempdustry.json} is not touched. From then on the
     * client file wins: the old section changed afterwards changes nothing, and the client file's own change is read.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void anOldClientSectionStartsTheClientFile(GameTestHelper context) {
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
            String old = "{ \"client\": { \"_comment\": \"an older build's comment\", \"updateCheck\": false,"
                    + " \"biomeTintStrength\": 0.5, \"ripeAroma\": false }, \"effects\": { \"maxLevel\": 6 } }";
            write(legacy, old);
            context.assertTrue(ClientConfig.load(file, legacy), "a game with an old hempdustry.json did not load");
            HempdustryConfig.Client client = ClientConfig.get();
            context.assertTrue(!client.updateCheck() && client.biomeTintStrength() == 0.5 && !client.ripeAroma(),
                    "the old client section was not carried over: " + client);
            context.assertTrue(client.animations() == HempdustryConfig.Client.Animations.AUTO && client.fanPuffs()
                    && client.terpenePuffs(), "keys the old section never named are not at their defaults: " + client);
            context.assertTrue(Files.exists(file), "no " + ClientConfig.FILE + " was written");
            JsonObject started = new JsonParser().parse(new String(read(file), StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("client");
            context.assertTrue(started.get("updateCheck").getAsBoolean() == false
                            && started.get("biomeTintStrength").getAsDouble() == 0.5 && started.has("terpenePuffs")
                            && started.get("_comment").getAsString().contains("updateCheck (default true)"),
                    "the client file was not written complete with the old values: " + started);
            context.assertTrue(old.equals(new String(read(legacy), StandardCharsets.UTF_8)),
                    "starting the client file wrote over hempdustry.json");

            // The client file wins from now on.
            write(legacy, "{ \"client\": { \"updateCheck\": true, \"biomeTintStrength\": 0.9, \"ripeAroma\": true } }");
            context.assertTrue(ClientConfig.load(file, legacy), "a game with a client file did not load");
            client = ClientConfig.get();
            context.assertTrue(!client.updateCheck() && client.biomeTintStrength() == 0.5 && !client.ripeAroma(),
                    "the old section was read over an existing client file: " + client);
            write(file, "{ \"client\": { \"animations\": \"off\", \"updateCheck\": false } }");
            context.assertTrue(ClientConfig.reload(), "the client file was not re-read");
            client = ClientConfig.get();
            context.assertTrue(client.animations() == HempdustryConfig.Client.Animations.OFF && !client.updateCheck()
                            && client.biomeTintStrength() == 0.35,
                    "a change to the client file was not read, or a key it left out did not go back to its default: "
                            + client);
        });
        context.succeed();
    }

    /**
     * A {@code hempdustry.json} without a {@code client} section, or none at all, still loads: the main file is read
     * and written back with the section in it, and the client file starts at the defaults.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aConfigWithoutAClientSectionLoads(GameTestHelper context) {
        withConfig("{ \"effects\": { \"maxLevel\": 6 } }", () -> {
            context.assertTrue(HempdustryConfig.get().effects().maxLevel() == 6
                            && HempdustryConfig.get().client().equals(HempdustryConfig.Client.DEFAULT),
                    "a file without a client section read as " + HempdustryConfig.get());
            JsonObject rewritten = new JsonParser().parse(new String(read(Services.PLATFORM.configDir()
                    .resolve(Hempdustry.MOD_ID + ".json")), StandardCharsets.UTF_8)).getAsJsonObject();
            context.assertTrue(rewritten.has("client") && rewritten.getAsJsonObject("client").has("terpenePuffs"),
                    "hempdustry.json was not written back with its client section");
        });
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
            write(legacy, "{ \"effects\": { \"maxLevel\": 6 } }");
            context.assertTrue(ClientConfig.load(file, legacy) && ClientConfig.get().equals(HempdustryConfig.Client.DEFAULT),
                    "a hempdustry.json without a client section started the client file at " + ClientConfig.get());
            context.assertTrue(Files.exists(file), "no client file was written");
        });
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            context.assertTrue(ClientConfig.load(file, folder.resolve(Hempdustry.MOD_ID + ".json"))
                            && ClientConfig.get().equals(HempdustryConfig.Client.DEFAULT) && Files.exists(file),
                    "a game with no config at all did not start its client file at the defaults");
        });
        context.succeed();
    }

    /**
     * A client file the mod cannot read is left alone and the preferences running stay; and a game whose
     * {@code hempdustry.json} cannot be read writes no client file, so the next load carries the old section over
     * once the typo is fixed rather than having frozen the defaults in.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBrokenClientFileIsLeftAlone(GameTestHelper context) {
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
            write(file, "{ \"client\": { \"biomeTintStrength\": 0.7 } }");
            context.assertTrue(ClientConfig.load(file, legacy), "a good client file was refused");
            HempdustryConfig.Client running = ClientConfig.get();
            for (String broken : new String[] {"{ \"client\": { \"fanPuffs\": false, }",
                    "{ \"client\": { \"biomeTintStrength\": \"pale\" } }", "{ \"client\": 3 }", "[ \"client\" ]"}) {
                write(file, broken);
                context.assertFalse(ClientConfig.load(file, legacy), "load() reported success on: " + broken);
                context.assertTrue(broken.equals(new String(read(file), StandardCharsets.UTF_8)),
                        "the client file was written over after failing to read: " + broken);
                context.assertTrue(ClientConfig.get().equals(running), "the running preferences changed on: " + broken);
            }
        });
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
            write(legacy, "{ \"client\": { \"updateCheck\": false, } ");
            context.assertFalse(ClientConfig.load(file, legacy), "a client file was started from an unreadable hempdustry.json");
            context.assertFalse(Files.exists(file), "a client file was written from an unreadable hempdustry.json");
            write(legacy, "{ \"client\": { \"updateCheck\": false } }");
            context.assertTrue(ClientConfig.reload() && !ClientConfig.get().updateCheck(),
                    "the fixed hempdustry.json was not carried over on the next load: " + ClientConfig.get());
        });
        context.succeed();
    }

    /**
     * Runs {@code body} in a fresh folder for a client file of its own, and afterwards deletes the folder and puts
     * back the client preferences that were running (a dedicated server's: the defaults, no file).
     */
    static void inClientFolder(java.util.function.Consumer<Path> body) {
        ClientConfig.State earlier = ClientConfig.state();
        Path folder;
        try {
            folder = Files.createTempDirectory(Hempdustry.MOD_ID + "-client");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try {
            body.accept(folder);
        } finally {
            ClientConfig.restore(earlier);
            try (var files = Files.list(folder)) {
                for (Path left : files.collect(Collectors.toList())) {
                    Files.deleteIfExists(left);
                }
                Files.deleteIfExists(folder);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** Runs {@code body} with {@code json} as this game's client file, in a folder of its own. */
    static void withClientConfig(String json, Runnable body) {
        inClientFolder(folder -> {
            Path file = folder.resolve(ClientConfig.FILE);
            write(file, json);
            if (!ClientConfig.load(file, folder.resolve(Hempdustry.MOD_ID + ".json"))) {
                throw new IllegalStateException("the test client file was refused: " + json);
            }
            body.run();
        });
    }

    /** Loads {@code json} as the config and reads back the file the mod wrote for it. */
    private static JsonObject written(Path path, JsonObject json) {
        write(path, json.toString());
        if (!HempdustryConfig.load()) {
            throw new IllegalStateException("the test config was refused: " + json);
        }
        return new JsonParser().parse(new String(read(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /**
     * {@code config} with every number replaced, a whole one by {@code whole} and any other by {@code fraction}, and
     * the comments left out. The sentinels are the ones the log gate lets through as a clamp warning.
     */
    private static JsonObject everyNumber(JsonObject config, int whole, double fraction) {
        JsonObject out = new JsonObject();
        for (var section : config.entrySet()) {
            JsonObject values = new JsonObject();
            for (var key : section.getValue().getAsJsonObject().entrySet()) {
                JsonElement value = key.getValue();
                if (key.getKey().equals("_comment")) {
                    continue;
                }
                if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                    boolean integral = !value.getAsString().contains(".") && !value.getAsString().contains("E");
                    value = integral ? new JsonPrimitive(whole) : new JsonPrimitive(fraction);
                }
                values.add(key.getKey(), value);
            }
            out.add(section.getKey(), values);
        }
        return out;
    }

    /** Whether {@code said}, as a comment writes it, is {@code value}: numbers compared as numbers. */
    private static boolean same(JsonPrimitive value, String said) {
        if (value.isNumber()) {
            try {
                return Double.parseDouble(said) == value.getAsDouble();
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return value.getAsString().equals(said);
    }

    /**
     * Runs {@code body} with {@code json} as the config, and puts the real file back afterwards
     * whatever happens -- for a test elsewhere that needs a setting other than the default.
     */
    /** Writes {@code json} as the config file, without loading it. {@link #withConfig} puts the real one back. */
    static void writeFile(String json) {
        write(Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json"), json);
    }

    static void withConfig(String json, Runnable body) {
        Path path = Services.PLATFORM.configDir().resolve(Hempdustry.MOD_ID + ".json");
        byte[] original = read(path);
        try {
            write(path, json);
            if (!HempdustryConfig.load()) {
                throw new IllegalStateException("the test config was refused: " + json);
            }
            body.run();
        } finally {
            write(path, original);
            HempdustryConfig.load();
        }
    }

    private static byte[] read(Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void write(Path path, String text) {
        write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(Path path, byte[] bytes) {
        try {
            Files.write(path, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

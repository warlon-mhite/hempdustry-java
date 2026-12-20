package com.warlonmhite.hempdustry.test;

import java.util.Set;
import java.util.HashSet;
import java.util.Comparator;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.resources.RegistryOps;
import net.minecraft.advancements.critereon.DeserializationContext;
import com.warlonmhite.hempdustry.util.SemVer;
import com.warlonmhite.hempdustry.block.entity.NamedMachineBlockEntity;
import com.warlonmhite.hempdustry.platform.Services;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.config.ClientConfig;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.item.ModItemGroups;
import com.warlonmhite.hempdustry.item.custom.EdibleScheduler;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.block.custom.ChemotypeBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.strain.Chemotype;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagFile;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootTable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Every public release is non-breaking: a world, a datapack or an addon that worked on one public
 * build works on the next. These two tests hold the mod to that against what each release actually
 * shipped, instead of against a list someone keeps by hand.
 *
 * <p><b>How a release is frozen.</b> Every run writes what this build freezes to
 * {@code build/gametest/frozen/<version>.txt} (every id, state value, criterion name, asset path and
 * config key — one per line) and {@code <version>.json} (every data file, every stack the creative tab
 * builds, every block entity's save, the default config). Cutting a release copies the two into
 * {@code src/gametest/resources/frozen/}, and from then on every later build is checked against them.
 * This line has had no release yet, so {@code frozen/} holds none of its own: its first release
 * starts it.
 *
 * <p><b>A world made on this line moves to a newer Minecraft, never the other way.</b> So
 * {@code frozen/1.21.1/} holds the 1.21.1 line's releases, and {@link #aWorldFromThisLineUpgrades}
 * holds this build to the newest of them: everything a 1.20.1 world can have saved must be there
 * after Minecraft's upgrade to 1.21.1.
 *
 * <p><b>Additions are free; removals fail.</b> Something that has to go anyway goes into
 * {@code frozen/retired.txt} with how old worlds and packs survive it — and a retirement that excuses
 * nothing any more fails as well.
 */
public final class FrozenSurfaceGameTest {

    private static final BlockPos AT = new BlockPos(1, 1, 1);

    /**
     * Every line a released build froze is still true of this one: its items, blocks, entities, block
     * entities, components, sounds and the rest of its registry ids; every value of every blockstate
     * property; every criterion name of every advancement; every recipe, loot table and tag id; every
     * asset path a resource pack can replace; every config key; every strain's {@code model_index}.
     *
     * <p>Trim Season's only criterion was renamed during 2.1 and vanilla drops a criterion an
     * advancement no longer has, so every 2.0.x player who had earned it lost it on joining — found by
     * a review, not a test. The recipe-unlock advancements under {@code recipes/} are left out: one
     * lost there fires again the next time the item is picked up, and the recipe line beside it is
     * what is frozen.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theFrozenSurfaceHolds(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        SortedSet<String> surface = surface(world);
        String version = version();
        write("frozen/" + version + ".txt", String.join("\n", surface) + "\n");
        write("frozen/" + version + ".json", new GsonBuilder().disableHtmlEscaping().create().toJson(capture(context)));

        Map<String, String> findings = new TreeMap<>();
        int baselines = 0;
        for (Map.Entry<String, Path> file : frozenFiles().entrySet()) {
            if (!file.getKey().endsWith(".txt") || file.getKey().equals("retired.txt")) continue;
            baselines++;
            for (String line : text(file.getValue()).lines().filter(line -> !line.isBlank()).toList()) {
                if (!surface.contains(line)) findings.putIfAbsent(line, "frozen by " + file.getKey() + ", gone from this build");
            }
        }
        // None until this line's first release (see the class comment).
        Sweep.atLeast(context, "release baselines in frozen/", baselines, 0);
        Sweep.atLeast(context, "frozen lines in this build", surface.size(), 1000);
        Sweep.report(context, "Everything a public release froze is still here", findings, retired());
        context.succeed();
    }

    /**
     * A world made on this line upgrades to the 1.21.1 line with nothing of the mod's lost: every
     * registry id, state value, advancement criterion, recipe, loot table, config key and strain
     * {@code model_index} this build has is in the newest 1.21.1 release's surface
     * ({@code frozen/1.21.1/}). What a save cannot hold -- tags, assets, the recipe types a datapack
     * names -- is free to differ, as it is between any two lines.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aWorldFromThisLineUpgrades(GameTestHelper context) {
        Map<String, Path> newer = frozenFiles("frozen/1.21.1");
        String newest = newer.keySet().stream().filter(name -> name.endsWith(".txt") && !name.equals("retired.txt"))
                .max(Comparator.comparing(name -> SemVer.parse(name.substring(0, name.length() - ".txt".length()))))
                .orElse(null);
        context.assertTrue(newest != null, "frozen/1.21.1/ holds no release of the 1.21.1 line");
        Set<String> there = new HashSet<>(text(newer.get(newest)).lines().filter(line -> !line.isBlank()).toList());
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (String line : surface(context.getLevel())) {
            if (line.startsWith("tag ") || line.startsWith("asset ") || line.startsWith("registry ")) continue;
            // A loader's own data registry (Forge's biome modifiers) is that loader's to read, from data
            // files a world does not save; the baseline is written by Fabric's run.
            if (line.startsWith("entry forge:") || line.startsWith("entry neoforge:")) continue;
            checked++;
            if (!there.contains(line)) findings.put(line, "not in the 1.21.1 line's " + newest + ": a world upgraded there loses it");
        }
        Sweep.atLeast(context, "lines a 1.20.1 world can hold", checked, 1000);
        Sweep.report(context, "A world from this line upgrades to the 1.21.1 line", findings, UPGRADE_EXEMPT);
        context.succeed();
    }

    /** What this line has and the 1.21.1 line has not, each with why a world upgraded there keeps working. */
    private static final Map<String, String> UPGRADE_EXEMPT = upgradeExempt();

    private static Map<String, String> upgradeExempt() {
        Map<String, String> exempt = new HashMap<>();
        exempt.put("entry minecraft:recipe_serializer hempdustry:crafting_shaped",
                "this line's crafting with a result that carries data, named only by recipe files; no save holds a recipe serializer, and the newer lines' recipes are their own vanilla ones");
        exempt.put("entry minecraft:recipe_serializer hempdustry:crafting_shapeless", "the same, shapeless");
        exempt.put("entry minecraft:block_entity_type hempdustry:grow_medium",
                "what a pipe has paid toward a tray's next level or a pot's bottle, which the 1.21.1 line keeps from the release after 2.2.1; until then a tray or a pot opened there keeps its water, feed and fertility, which are its block state, and drops only that part");
        return Map.copyOf(exempt);
    }

    /**
     * Every data file a release shipped still decodes with this build's codecs — so a datapack that
     * copied one and changed it still loads — and every stack, block entity save and config file a
     * release wrote reads back with nothing it held lost.
     *
     * <p>A codec field that turns from optional to required, a serializer that renames a field, a
     * block entity that stops reading a key: each makes a world or a pack written for the release
     * fail to load or quietly lose data, and nothing in the build itself notices. This is the cheap,
     * every-run half of the upgrade play-test, which stays the end-to-end proof at a release.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void oldDataStillLoads(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        RegistryAccess registries = world.registryAccess();
        DynamicOps<JsonElement> json = RegistryOps.create(JsonOps.INSTANCE, registries);
        Map<String, String> findings = new TreeMap<>();
        int files = 0;
        int releases = 0;
        for (Map.Entry<String, Path> file : frozenFiles().entrySet()) {
            if (!file.getKey().endsWith(".json")) continue;
            releases++;
            String release = file.getKey().replace(".json", "");
            JsonObject old = Sweep.json(file.getValue()).getAsJsonObject();

            for (Map.Entry<String, JsonElement> data : old.getAsJsonObject("data").entrySet()) {
                if (readOnlyBesideAnotherMod(data.getKey(), data.getValue())) continue;
                files++;
                String problem = decodeProblem(world, json, data.getKey(), data.getValue());
                if (problem != null) {
                    findings.put(release + " " + data.getKey(), problem);
                }
            }

            for (JsonElement saved : old.getAsJsonArray("stacks")) {
                DataResult<ItemStack> stack = ItemStack.CODEC.parse(json, saved);
                String key = release + " stack " + saved.getAsJsonObject().get("id").getAsString();
                if (stack.error().isPresent()) {
                    findings.putIfAbsent(key, "no longer loads: " + stack.error().get().message() + " — " + saved);
                } else if (!contains(orThrow(ItemStack.CODEC.encodeStart(json, orThrow(stack))), saved)) {
                    findings.putIfAbsent(key, "loads as " + orThrow(ItemStack.CODEC.encodeStart(json, orThrow(stack)))
                            + ", losing part of " + saved);
                }
            }

            BlockPos pos = context.absolutePos(AT);
            for (Map.Entry<String, JsonElement> save : old.getAsJsonObject("blockEntities").entrySet()) {
                String key = release + " " + save.getKey();
                Block block = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(save.getKey())).orElse(null);
                if (block == null) {
                    findings.put(key, "the block is gone");
                    continue;
                }
                CompoundTag before = nbt(save.getValue().getAsString());
                BlockEntity loaded = BlockEntity.loadStatic(pos, block.defaultBlockState(), before.copy());
                if (loaded == null) {
                    findings.put(key, "its block entity no longer loads from " + before);
                } else if (!contains(placeless(loaded.saveWithFullMetadata()), placeless(before))) {
                    findings.put(key, "saved " + before + " and loads as " + loaded.saveWithFullMetadata());
                }
            }

            // The file as the release wrote it, every key in it: each must still be read and kept.
            JsonElement config = old.get("config");
            ConfigGameTest.withConfig(config.toString(), () -> {
                JsonElement now = orThrow(HempdustryConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.get()));
                if (!contains(now, config)) {
                    findings.put(release + " config", "a config file it wrote now reads as " + now + ", not " + config);
                }
            });
            // A game with only that file starts its own client file from the file's client section, whole.
            JsonElement section = config.getAsJsonObject().get("client");
            if (section != null) {
                JsonObject expected = new JsonObject();
                expected.add("client", section);
                ConfigGameTest.inClientFolder(folder -> {
                    Path legacy = folder.resolve(Hempdustry.MOD_ID + ".json");
                    ConfigGameTest.write(legacy, config.toString());
                    ClientConfig.load(folder.resolve(ClientConfig.FILE), legacy);
                    JsonElement now = ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, ClientConfig.get()).getOrThrow(false, error -> { });
                    if (!contains(now, expected)) {
                        findings.put(release + " client config", "the client section of a config file it wrote starts a"
                                + " client file reading " + now + ", not " + expected);
                    }
                });
            }
            // And a client file it wrote, once a release has written one.
            JsonElement clientConfig = old.get("clientConfig");
            if (clientConfig != null) {
                ConfigGameTest.withClientConfig(clientConfig.toString(), () -> {
                    JsonElement now = ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, ClientConfig.get()).getOrThrow(false, error -> { });
                    if (!contains(now, clientConfig)) {
                        findings.put(release + " client file", "a client file it wrote now reads as " + now + ", not "
                                + clientConfig);
                    }
                });
            }
        }
        // None until this line's first release (see the class comment).
        Sweep.atLeast(context, "released data files", files, 0);
        Sweep.atLeast(context, "releases in frozen/", releases, 0);
        Sweep.report(context, "What a public release wrote still loads", findings, Map.of());
        context.succeed();
    }

    // ----- what this build freezes -----

    private static SortedSet<String> surface(ServerLevel world) {
        RegistryAccess registries = world.registryAccess();
        SortedSet<String> lines = new TreeSet<>();
        registries.registries().forEach(entry -> {
            ResourceLocation registry = entry.key().location();
            if (Sweep.ours(registry)) lines.add("registry " + registry);
            for (ResourceLocation id : entry.value().keySet()) {
                if (Sweep.ours(id)) lines.add("entry " + registry + " " + id);
            }
            entry.value().getTagNames().forEach(tag -> {
                ResourceLocation id = tag.location();
                // Ours, and the c: and forge: subtags we mint; a tag we only add to is vanilla's or another mod's.
                if (Sweep.ours(id) || (id.getNamespace().equals("c") || id.getNamespace().equals("forge"))
                        && id.getPath().endsWith("/hemp")) {
                    lines.add("tag " + registry + " #" + id);
                }
            });
        });
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id)) continue;
            for (Property<?> property : block.getStateDefinition().getProperties()) states(id, property, lines);
        }
        for (Advancement advancement : world.getServer().getAdvancements().getAllAdvancements()) {
            ResourceLocation id = advancement.getId();
            if (!Sweep.ours(id) || id.getPath().startsWith("recipes/")) continue;
            for (String criterion : advancement.getCriteria().keySet()) lines.add("criterion " + id + " " + criterion);
        }
        for (Recipe<?> recipe : world.getServer().getRecipeManager().getRecipes()) {
            if (Sweep.ours(recipe.getId())) lines.add("recipe " + recipe.getId());
        }
        world.getServer().getLootData().getKeys(LootDataType.TABLE).stream()
                .filter(Sweep::ours).forEach(id -> lines.add("loot_table " + id));
        for (String file : Sweep.modFiles().keySet()) {
            if (file.startsWith("assets/" + Hempdustry.MOD_ID + "/") && !file.startsWith("assets/" + Hempdustry.MOD_ID + "/lang/")) {
                lines.add("asset " + file);
            }
        }
        keys("config", "", orThrow(HempdustryConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.DEFAULT)), lines);
        keys("client_config", "", orThrow(ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.Client.DEFAULT)), lines);
        registries.registryOrThrow(Strain.REGISTRY_KEY).entrySet().forEach(strain -> {
            if (Sweep.ours(strain.getKey().location())) {
                lines.add("model_index " + strain.getKey().location() + " " + strain.getValue().modelIndex());
            }
        });
        // A player's save keeps what the mod attaches to them under the attachment's id, on either
        // loader -- and neither lists it in a registry on 1.20.1. So it is named here, the same on both.
        lines.add("attachment " + EdibleScheduler.PENDING_ID);
        return lines;
    }

    private static <T extends Comparable<T>> void states(ResourceLocation block, Property<T> property, SortedSet<String> into) {
        for (T value : property.getPossibleValues()) into.add("state " + block + " " + property.getName() + "=" + property.getName(value));
    }

    private static void keys(String kind, String prefix, JsonElement json, SortedSet<String> into) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(e -> keys(kind, prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey(), e.getValue(), into));
        } else {
            into.add(kind + " " + prefix);
        }
    }

    /**
     * What this build wrote, for {@link #oldDataStillLoads} to read back once it is a release: every
     * data file it ships, every stack its creative tab builds, a filled and named block entity of
     * every block that has one, its default config and its default client file.
     */
    private static JsonObject capture(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        RegistryAccess registries = world.registryAccess();
        JsonObject out = new JsonObject();

        JsonObject data = new JsonObject();
        Sweep.modFiles().forEach((file, path) -> {
            if (file.startsWith("data/") && file.endsWith(".json")) data.add(file, Sweep.json(path));
        });
        out.add("data", data);

        ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.buildContents(new CreativeModeTab.ItemDisplayParameters(
                world.enabledFeatures(), true, registries));
        JsonArray stacks = new JsonArray();
        Stream.concat(ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.getDisplayItems().stream(),
                        ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.getSearchTabDisplayItems().stream())
                .map(stack -> orThrow(ItemStack.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, registries), stack)))
                .distinct().forEach(stack -> stacks.add(stack));
        out.add("stacks", stacks);

        JsonObject blockEntities = new JsonObject();
        BlockPos pos = context.absolutePos(AT);
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            BlockState state = block.defaultBlockState();
            if (!Sweep.ours(id) || !state.hasBlockEntity()) continue;
            world.setBlock(pos, state, Block.UPDATE_CLIENTS);
            BlockEntity entity = world.getBlockEntity(pos);
            if (entity == null) continue;
            if (entity instanceof Container inventory) {
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) inventory.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
            }
            ItemStack named = new ItemStack(block.asItem());
            // Named as an anvil's name reaches each kind: the machines' own name, a vanilla container's.
            if (entity instanceof NamedMachineBlockEntity machine) {
                machine.setCustomName(Component.literal("Frozen"));
            } else if (entity instanceof BaseContainerBlockEntity container) {
                container.setCustomName(Component.literal("Frozen"));
            }
            blockEntities.addProperty(id.toString(), entity.saveWithFullMetadata().toString());
            if (entity instanceof Container inventory) inventory.clearContent();
            world.removeBlock(pos, false);
        }
        out.add("blockEntities", blockEntities);

        out.add("config", orThrow(HempdustryConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.DEFAULT)));
        out.add("clientConfig", orThrow(ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.Client.DEFAULT)));
        return out;
    }

    // ----- reading what a release froze -----

    /**
     * Why the data file at {@code path} no longer reads, or {@code null} when it does. Recipes,
     * advancements and loot tables are read on 1.20.1 as the game reads them, from JSON; the rest
     * by their codecs, found by folder.
     */
    private static String decodeProblem(ServerLevel world, DynamicOps<JsonElement> json, String path, JsonElement file) {
        String inside = path.substring(path.indexOf('/', "data/".length()) + 1);
        String namespace = path.substring("data/".length(), path.indexOf('/', "data/".length()));
        try {
            if (inside.startsWith("recipes/")) {
                RecipeManager.fromJson(id(namespace, inside, "recipes/"), file.getAsJsonObject());
                return null;
            }
            if (inside.startsWith("advancements/")) {
                Advancement.Builder.fromJson(file.getAsJsonObject(), new DeserializationContext(
                        id(namespace, inside, "advancements/"), world.getServer().getLootData()));
                return null;
            }
            if (inside.startsWith("loot_tables/")) {
                // Through the loader's reader: Forge reads a table's pools inside a context of its own.
                return TestPlatform.INSTANCE.lootTable(id(namespace, inside, "loot_tables/"), file) != null ? null : "no longer decodes";
            }
        } catch (RuntimeException e) {
            return "no longer decodes: " + e.getMessage();
        }
        Codec<?> codec = codecFor(inside);
        if (codec == null) {
            return "the test cannot tell what this file is: teach codecFor() its folder";
        }
        DataResult<?> decoded = codec.parse(json, file);
        return decoded.error().map(error -> "no longer decodes: " + error.message()).orElse(null);
    }

    private static ResourceLocation id(String namespace, String inside, String folder) {
        return new ResourceLocation(namespace, inside.substring(folder.length(), inside.length() - ".json".length()));
    }

    /** The codec a data file is read with, by its folder inside its namespace; null for a folder nobody taught it. */
    private static Codec<?> codecFor(String inside) {
        if (inside.startsWith("tags/")) return TagFile.CODEC;
        // The loader's list, not vanilla's: a mod's dynamic registry is in the loader's alone. Its
        // files live under <namespace>/<path>, data/<pack>/hempdustry/strain/ for strains.
        for (RegistryDataLoader.RegistryData<?> registry : TestPlatform.INSTANCE.dynamicRegistries()) {
            ResourceLocation id = registry.key().location();
            String folder = id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? id.getPath() : id.getNamespace() + "/" + id.getPath();
            if (inside.startsWith(folder + "/")) return registry.elementCodec();
        }
        return null;
    }

    /** Whether {@code now} still holds everything {@code then} held: every key of every object, every other value equal. */
    private static boolean contains(JsonElement now, JsonElement then) {
        if (then.isJsonObject() && now.isJsonObject()) {
            JsonObject object = now.getAsJsonObject();
            return then.getAsJsonObject().entrySet().stream().allMatch(
                    e -> object.has(e.getKey()) && contains(object.get(e.getKey()), e.getValue()));
        }
        return now.equals(then);
    }

    private static boolean contains(CompoundTag now, CompoundTag then) {
        for (String key : then.getAllKeys()) {
            Tag had = then.get(key);
            Tag has = now.get(key);
            if (has == null) return false;
            if (had instanceof CompoundTag hadCompound && has instanceof CompoundTag hasCompound) {
                if (!contains(hasCompound, hadCompound)) return false;
            } else if (!had.equals(has)) {
                return false;
            }
        }
        return true;
    }

    /** A save without its position, so one loaded somewhere else compares equal. */
    private static CompoundTag placeless(CompoundTag save) {
        CompoundTag copy = save.copy();
        copy.remove("x");
        copy.remove("y");
        copy.remove("z");
        return copy;
    }

    /** {@code frozen/retired.txt}: a line each, then two spaces, a {@code #} and how old worlds survive it. */
    private static Map<String, String> retired() {
        Map<String, String> retired = new TreeMap<>();
        Path file = frozenFiles().get("retired.txt");
        if (file == null) return retired;
        for (String line : text(file).lines().toList()) {
            int reason = line.indexOf("  # ");
            if (!line.isBlank() && !line.startsWith("#")) {
                retired.put(reason < 0 ? line.strip() : line.substring(0, reason).strip(),
                        reason < 0 ? "(no reason given)" : line.substring(reason + 4).strip());
            }
        }
        return retired;
    }

    private static <T> T orThrow(DataResult<T> result) {
        return result.getOrThrow(false, error -> { });
    }

    /** The release baselines this test mod ships, by name inside {@code frozen/}. */
    private static Map<String, Path> frozenFiles() {
        return frozenFiles("frozen");
    }

    /** The baselines in one folder of the test mod, by name. */
    private static Map<String, Path> frozenFiles(String folder) {
        Map<String, Path> files = new TreeMap<>();
        for (Path root : TestPlatform.INSTANCE.testModRoots()) {
            Path frozen = root.resolve(folder);
            if (!Files.isDirectory(frozen)) continue;
            try (Stream<Path> walk = Files.list(frozen)) {
                walk.filter(Files::isRegularFile).forEach(file -> files.put(file.getFileName().toString(), file));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return files;
    }

    /** The release this build would be: {@code 2.1.0-beta} out of {@code 2.1.0-beta+1.21.11}. */
    private static String version() {
        String full = Services.PLATFORM.modVersion();
        return full.contains("+") ? full.substring(0, full.indexOf('+')) : full;
    }

    private static void write(String file, String content) {
        try {
            Path path = Path.of(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String text(Path file) {
        return new String(Sweep.bytes(file), StandardCharsets.UTF_8);
    }

    private static CompoundTag nbt(String snbt) {
        try {
            return TagParser.parseTag(snbt);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Whether a released data file is read only beside another mod: it carries a loader's load
     * conditions (a recipe for that mod's machine), or it lies in a folder only that mod reads (a Silent
     * Gear material, a KubeJS or KubeGroovy recipe schema). Either way it is written in that mod's
     * format, and a game without that mod neither reads nor can decode it, so this test leaves it alone.
     */
    private static boolean readOnlyBesideAnotherMod(String path, JsonElement file) {
        String inside = path.substring(path.indexOf('/', "data/".length()) + 1);
        if (OTHER_MODS_FOLDERS.stream().anyMatch(inside::startsWith)) return true;
        return file.isJsonObject() && LOAD_CONDITIONS.stream().anyMatch(file.getAsJsonObject()::has);
    }

    private static final List<String> LOAD_CONDITIONS = List.of("fabric:load_conditions", "neoforge:conditions", "forge:conditions");
    private static final List<String> OTHER_MODS_FOLDERS = List.of("silentgear_materials/", "kubejs/", "kubegroovy/");
}

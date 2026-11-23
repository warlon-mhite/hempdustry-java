package com.warlonmhite.hempdustry.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.balance.DeviceStats;
import com.warlonmhite.hempdustry.balance.EdibleBundle;
import com.warlonmhite.hempdustry.balance.GreenOut;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.Terpene;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.StringRepresentable;

/**
 * What a server runs with that is not the mod's own default: each config value and where it comes from, and every
 * entry of the mod's datapack registries that a pack other than the mod's own supplied. {@code /hempdustry config}
 * prints it, and the server logs what differs once its world is open ({@link #logDifferences}). In a game that hosts its
 * own world the client preferences it runs with are told too, from its {@code hempdustry-client.json}; a dedicated
 * server reads no client file and tells none.
 */
public final class ConfigReport {
    /** The seven datapack registries, in the order the mod registers them. */
    public static final List<ResourceKey<? extends Registry<?>>> REGISTRIES = List.of(
            Terpene.REGISTRY_KEY, Strain.REGISTRY_KEY, DeviceStats.REGISTRY_KEY, EdibleBundle.REGISTRY_KEY,
            GreenOut.REGISTRY_KEY, GrowClimate.REGISTRY_KEY, Genetics.REGISTRY_KEY);

    private ConfigReport() {
    }

    /**
     * Where a value the server runs with comes from. The config file is read over the defaults and written back
     * whole, so a value equal to its default reads {@link #DEFAULT} wherever it was written, and one that differs
     * came from the file. {@link #GAME_RULE}: the file leaves a switch on and the world's game rule turns it off
     * ({@link ModGameRules}); a switch the file turns off reads {@link #FILE}, whatever the rule says, since the file
     * wins.
     */
    public enum Source implements StringRepresentable {
        DEFAULT("default"),
        FILE("file"),
        GAME_RULE("game_rule");

        private final String name;

        Source(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** One config value: its {@code section.key}, the value running, its default, and where it comes from. */
    public record Setting(String key, String value, String defaultValue, Source source) {
        public boolean changed() {
            return source != Source.DEFAULT;
        }

        /** The game rule a world can turn this value off with, if it is one of the switches that have one. */
        public Optional<ModGameRules.Switch> gameRule() {
            return Arrays.stream(ModGameRules.Switch.values()).filter(on -> on.configKey().equals(key)).findFirst();
        }
    }

    /**
     * Every value the server runs with from {@code hempdustry.json}, section by section and key by key, both in
     * alphabetical order. The {@code client} section is left out: it only starts a game's own
     * {@code hempdustry-client.json} ({@link ClientConfig}), and nothing runs with it; see {@link #client()}.
     */
    public static List<Setting> settings() {
        return settings(HempdustryConfig.get());
    }

    /**
     * As {@link #settings()}, with {@code server}'s game rules over the file: a switch the file leaves on and the
     * world's rule turns off runs as {@code false}, from {@link Source#GAME_RULE}.
     */
    public static List<Setting> settings(MinecraftServer server) {
        return withGameRules(settings(), server);
    }

    /** {@code settings} with each switch's game rule on {@code server} applied, as {@link #settings(MinecraftServer)}. */
    public static List<Setting> withGameRules(List<Setting> settings, MinecraftServer server) {
        return settings.stream().map(setting -> setting.gameRule()
                .filter(on -> setting.value().equals("true") && !on.ruleOn(server))
                .map(on -> new Setting(setting.key(), "false", setting.defaultValue(), Source.GAME_RULE))
                .orElse(setting)).toList();
    }

    /** Every value of {@code config} but its {@code client} section, against the defaults. */
    public static List<Setting> settings(HempdustryConfig config) {
        return settings(encode(HempdustryConfig.CODEC, config), encode(HempdustryConfig.CODEC, HempdustryConfig.DEFAULT),
                section -> !section.equals("client"));
    }

    /**
     * The client preferences a game runs with, the file they come from, and whether that file was read in full the
     * last time it was loaded ({@code false}: the values told are what ran before, not what the file says).
     */
    public record ClientReport(Path file, List<Setting> settings, boolean read) {
    }

    /**
     * The preferences this game runs with, from its own {@code hempdustry-client.json}; nothing on a dedicated server,
     * which reads no client file — each player's preferences are in their own game.
     */
    public static Optional<ClientReport> client() {
        ClientConfig.State state = ClientConfig.state();
        return state.file().map(file -> new ClientReport(file, settings(encode(ClientConfig.CODEC, state.client()),
                encode(ClientConfig.CODEC, HempdustryConfig.Client.DEFAULT), section -> true), state.read()));
    }

    private static List<Setting> settings(JsonObject running, JsonObject defaults, Predicate<String> sections) {
        List<Setting> settings = new ArrayList<>();
        running.keySet().stream().filter(sections).sorted().forEach(section -> {
            JsonObject values = running.getAsJsonObject(section);
            JsonObject fallback = defaults.getAsJsonObject(section);
            values.keySet().stream().sorted().forEach(key -> {
                String value = text(values.get(key));
                String defaultValue = text(fallback.get(key));
                settings.add(new Setting(section + "." + key, value, defaultValue,
                        value.equals(defaultValue) ? Source.DEFAULT : Source.FILE));
            });
        });
        return settings;
    }

    private static <T> JsonObject encode(Codec<T> codec, T config) {
        return codec.encodeStart(JsonOps.INSTANCE, config).getOrThrow(false, error -> { }).getAsJsonObject();
    }

    private static String text(JsonElement value) {
        return value == null ? "" : value.isJsonPrimitive() ? value.getAsString() : value.toString();
    }

    /**
     * Where an entry of one of the mod's registries came from. {@link #OWN}: the mod's own pack.
     * {@link #REPLACED}: another pack put its own file over one the mod ships. {@link #ADDED}: a pack added an entry
     * the mod does not ship.
     */
    public enum Origin implements StringRepresentable {
        OWN("own"),
        REPLACED("replaced"),
        ADDED("added");

        private final String name;

        Origin(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** One registry entry another pack supplied: which, how, and the pack whose file won. */
    public record Entry(ResourceLocation id, Origin origin, String pack) {
    }

    /** One of the mod's registries: how many entries it holds, and those another pack supplied. */
    public record RegistryReport(ResourceLocation registry, int size, List<Entry> fromOtherPacks) {
    }

    /**
     * Each of the mod's registries as the server loaded them. This version's registry keeps no pack beside an entry,
     * so each entry's file is looked up in the server's data: an entry whose winning file is not the mod's own names
     * the pack it came from, and whether the mod ships one beneath it.
     */
    public static List<RegistryReport> registries(MinecraftServer server) {
        List<RegistryReport> reports = new ArrayList<>();
        ResourceManager resources = server.getResourceManager();
        for (ResourceKey<? extends Registry<?>> key : REGISTRIES) {
            server.registryAccess().registry(key).ifPresent(registry -> reports.add(report(key, registry, resources)));
        }
        return reports;
    }

    private static <T> RegistryReport report(ResourceKey<? extends Registry<?>> key, Registry<T> registry,
                                             ResourceManager resources) {
        List<Entry> others = new ArrayList<>();
        registry.registryKeySet().stream().sorted(Comparator.comparing(ResourceKey::location)).forEach(entry -> {
            List<String> packs = packsOf(resources, key, entry.location());
            if (!packs.isEmpty() && Services.PLATFORM.isOwnPack(packs.get(packs.size() - 1))) {
                return;
            }
            boolean ours = packs.stream().anyMatch(Services.PLATFORM::isOwnPack);
            String winner = packs.isEmpty() ? "?" : packs.get(packs.size() - 1);
            others.add(new Entry(entry.location(), ours ? Origin.REPLACED : Origin.ADDED, winner));
        });
        return new RegistryReport(key.location(), registry.size(), others);
    }

    /**
     * The packs holding the file of entry {@code id} of {@code registry} in {@code resources}, by their ids, the
     * winning one last. A modded registry's files sit under its namespace as well, as both loaders read them
     * ({@code data/<pack>/hempdustry/strain/}); vanilla's under its path alone.
     */
    public static List<String> packsOf(ResourceManager resources, ResourceKey<? extends Registry<?>> registry,
                                       ResourceLocation id) {
        return resources.getResourceStack(new ResourceLocation(id.getNamespace(), elementsDir(registry) + "/" + id.getPath() + ".json"))
                .stream().map(Resource::sourcePackId).toList();
    }

    /**
     * The folder a data pack keeps {@code registry}'s entries in: its bare path for vanilla's own, else
     * {@code <namespace>/<path>}, as the loaders read a mod's registry ({@code hempdustry/genetics}).
     */
    private static String elementsDir(ResourceKey<? extends Registry<?>> registry) {
        ResourceLocation type = registry.location();
        return type.getNamespace().equals("minecraft") ? type.getPath() : type.getNamespace() + "/" + type.getPath();
    }

    /** Logs {@link #differences} once the server's world is open and its datapacks are known. */
    public static void register() {
        Services.EVENTS.onServerStarted(ConfigReport::logDifferences);
    }

    /**
     * One INFO line naming everything this server runs with that the mod does not ship, read by whoever helps with a
     * modpack, who reads its log and not its files: a game rule that turns a switch off is named with its value. A
     * {@code /gamerule} changed later is not logged; {@code /hempdustry config} tells it. Nothing at all when everything is the mod's own default.
     */
    public static void logDifferences(MinecraftServer server) {
        List<Setting> settings = new ArrayList<>(settings(server));
        client().ifPresent(client -> settings.addAll(client.settings()));
        differences(settings, registries(server)).ifPresent(Hempdustry.LOGGER::info);
        for (String unknown : unknownRegistryKeys(server)) {
            Hempdustry.LOGGER.warn("{}: not a key this version reads, so it changes nothing (misspelled?)", unknown);
        }
    }

    /**
     * Every key a file of the {@code genetics} or {@code grow_climate} registry holds that the mod does not read, one
     * line each: the registry, the entry, the pack whose file it is and the key's dotted path. Both read a missing key
     * as its built-in number, so a misspelled one ({@code tiers.epic.wieght}) would otherwise load as the default
     * without a word. The key set is what the built-in values write.
     */
    public static List<String> unknownRegistryKeys(MinecraftServer server) {
        List<String> lines = new ArrayList<>();
        ResourceManager resources = server.getResourceManager();
        known().forEach((key, known) -> server.registryAccess().registry(key).ifPresent(registry -> {
            registry.registryKeySet().stream().sorted(Comparator.comparing(ResourceKey::location)).forEach(entry -> {
                ResourceLocation id = entry.location();
                resources.getResource(new ResourceLocation(id.getNamespace(),
                        elementsDir(key) + "/" + id.getPath() + ".json")).ifPresent(file -> {
                    try (Reader reader = file.openAsReader()) {
                        for (String unknown : HempdustryConfig.unknownKeys(JsonParser.parseReader(reader), known)) {
                            lines.add(key.location() + " " + id + " (" + file.sourcePackId() + ") " + unknown);
                        }
                    } catch (IOException | RuntimeException e) {
                        // The registry read it, so the game has already said whatever there is to say about it.
                    }
                });
            });
        }));
        return lines;
    }

    /** What every key of each checked registry is: its built-in entry, written out. */
    private static Map<ResourceKey<? extends Registry<?>>, JsonElement> known() {
        Map<ResourceKey<? extends Registry<?>>, JsonElement> known = new LinkedHashMap<>();
        known.put(Genetics.REGISTRY_KEY, Genetics.CODEC.encodeStart(JsonOps.INSTANCE, Genetics.BUILT_IN).getOrThrow(false, error -> { }));
        known.put(GrowClimate.REGISTRY_KEY, GrowClimate.CODEC.encodeStart(JsonOps.INSTANCE, GrowClimate.BUILT_IN).getOrThrow(false, error -> { }));
        return known;
    }

    /**
     * The start-up log line: every config value not at its default and every registry entry another pack supplied,
     * or nothing when the server runs on the mod's defaults alone.
     */
    public static Optional<String> differences(List<Setting> settings, List<RegistryReport> registries) {
        List<String> changed = settings.stream().filter(Setting::changed)
                .map(setting -> setting.key() + "=" + setting.value() + " (default " + setting.defaultValue()
                        + (setting.source() == Source.GAME_RULE
                        ? ", game rule " + setting.gameRule().orElseThrow().rule().getId() : "") + ")")
                .toList();
        List<String> entries = new ArrayList<>();
        for (RegistryReport report : registries) {
            for (Entry entry : report.fromOtherPacks()) {
                entries.add(report.registry() + " " + entry.id() + " " + entry.origin().getSerializedName()
                        + " by " + entry.pack());
            }
        }
        if (changed.isEmpty() && entries.isEmpty()) {
            return Optional.empty();
        }
        StringBuilder line = new StringBuilder("Running with");
        if (!changed.isEmpty()) {
            line.append(" config values changed from their defaults: ").append(String.join(", ", changed));
        }
        if (!entries.isEmpty()) {
            line.append(changed.isEmpty() ? "" : ";").append(" datapack entries from packs other than the mod's own: ")
                    .append(String.join(", ", entries));
        }
        return Optional.of(line.toString());
    }
}

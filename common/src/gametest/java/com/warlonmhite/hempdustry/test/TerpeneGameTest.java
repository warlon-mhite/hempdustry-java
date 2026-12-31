package com.warlonmhite.hempdustry.test;

import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TranslatableComponent;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.strain.internal.Terpenes;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.RipeAroma;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.item.custom.Smoking;
import com.warlonmhite.hempdustry.particle.ModParticles;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.Terpene;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import com.warlonmhite.hempdustry.particle.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * A terpene is a smell, a word and a colour, and nothing else: every plant strain names one of its
 * own, the smoke and the vapour take a share of its colour, the ripe plant's wisp too, and a strain
 * naming a terpene nobody defined still loads and smokes plain.
 */
public final class TerpeneGameTest {

    private static final int WHITE = 0xFFFFFF;

    /** The ten, with the colours the spec gives them. A pack may recolour one; the mod's own stay put. */
    private static final Map<ResourceKey<Terpene>, Integer> COLOURS = new LinkedHashMap<>();

    static {
        COLOURS.put(Terpene.LIMONENE, 0xF5D547);
        COLOURS.put(Terpene.LINALOOL, 0xB9A0F2);
        COLOURS.put(Terpene.MYRCENE, 0xE8923A);
        COLOURS.put(Terpene.CARYOPHYLLENE, 0xD0603F);
        COLOURS.put(Terpene.PINENE, 0x6DB360);
        COLOURS.put(Terpene.EUCALYPTOL, 0x3FA7C4);
        COLOURS.put(Terpene.TERPINOLENE, 0xA7D84E);
        COLOURS.put(Terpene.GERANIOL, 0xF592B8);
        COLOURS.put(Terpene.HUMULENE, 0xB3AE5C);
        COLOURS.put(Terpene.NEROLIDOL, 0xB0835A);
        COLOURS.put(Terpene.BORNEOL, 0x009295);
        COLOURS.put(Terpene.OCIMENE, 0x4A7BD8);
    }

    /** The twelve load with their colours; each plant strain names its own; schwag and hash do not. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyPlantStrainSmellsOfItsOwnTerpene(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        HolderLookup.Provider registries = DataRegistries.of(world);

        Line.equal(context, registries.lookupOrThrow(Terpene.REGISTRY_KEY).listElements().count(), 12L,
                "the terpenes loaded");
        COLOURS.forEach((key, colour) -> {
            Optional<Terpene> terpene = Terpenes.resolve(registries, key);
            context.assertTrue(terpene.isPresent(), key + " did not load");
            Line.equal(context, terpene.get().color(), colour, key + "'s colour");
            Line.equal(context, terpene.get().translationKey(), "hempdustry.terpene." + key.location().getPath(),
                    key + "'s translation key");
        });

        Map<ResourceKey<Terpene>, String> namedBy = new HashMap<>();
        int plants = 0;
        for (Holder.Reference<Strain> strain : Strain.all(registries)) {
            String id = strain.key().location().toString();
            Strain value = strain.value();
            if (!value.wildFlower().isPresent()) {
                // Hash, rosin, scorched hemp and schwag are no plant: no smell of their own.
                context.assertTrue(!value.traits().terpene().isPresent(), id + " is no plant but names a terpene");
                continue;
            }
            plants++;
            context.assertTrue(value.traits().terpene().isPresent(), id + " names no terpene");
            ResourceKey<Terpene> key = value.traits().terpene().get();
            context.assertTrue(Terpenes.of(value, registries).isPresent(), id + "'s " + key + " does not resolve");
            String other = namedBy.put(key, id);
            context.assertTrue(other == null, id + " and " + other + " share " + key.location());
        }
        Sweep.atLeast(context, "plant strains", plants, 10);

        Line.equal(context, Terpenes.smokeTint(strain(world, ModStrains.SCHWAG).value(), registries), Optional.of(0xA89A6E),
                "schwag's smoke, stale hay");
        for (ResourceKey<Strain> plain : ImmutableList.of(ModStrains.HASHISH, ModStrains.CHARAS, ModStrains.FILTERED_HASHISH,
                ModStrains.ROSIN, ModStrains.SCORCHED_HEMP)) {
            Line.equal(context, Terpenes.smokeTint(strain(world, plain).value(), registries), Optional.<Integer>empty(),
                    plain + "'s smoke tint");
        }

        // The buds' tooltip names it, in its colour, after the chemotype word.
        Strain kush = strain(world, ModStrains.INDICA).value();
        List<Component> lines = Line.tooltip(context, new ItemStack(kush.buds()));
        Optional<Component> linalool = lines.stream()
                .filter(line -> line instanceof TranslatableComponent translatable
                        && translatable.getKey().equals("hempdustry.terpene.linalool"))
                .findFirst();
        context.assertTrue(linalool.isPresent(), "Purple Kush's buds don't name linalool: " + lines);
        Line.equal(context, linalool.get().getStyle().getColor(), TextColor.fromRgb(0xB9A0F2), "linalool's tooltip colour");

        // The fibre family is no strain, and still smells of humulene: Industrial Hemp's seeds and Ditchweed.
        assertNames(context, world, new ItemStack(ModItems.INDUSTRIAL_HEMP_SEEDS), "hempdustry.chemotype.cbd_dominant");
        assertNames(context, world, new ItemStack(ModBlocks.DITCHWEED), "hempdustry.chemotype.balanced");
        context.succeed();
    }

    /** The exhale and the ripe plant's wisp take the strain's colour; a load with none stays plain. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theSmokeTakesTheTerpenesColour(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> kush = strain(world, ModStrains.INDICA);
        int linalool = COLOURS.get(Terpene.LINALOOL);

        assertTint(context, Smoking.tinted(world, ParticleTypes.CAMPFIRE_COSY_SMOKE, SmokeContents.of(kush, 3)),
                ModParticles.TERPENE_SMOKE, Terpenes.mix(WHITE, linalool, Terpenes.SMOKE_SHARE), "a Purple Kush bong's exhale");
        assertTint(context, Smoking.tinted(world, ParticleTypes.CLOUD, SmokeContents.of(kush, 2)),
                ModParticles.TERPENE_VAPOUR, Terpenes.mix(WHITE, linalool, Terpenes.VAPOUR_SHARE), "a Purple Kush vaporizer's");
        assertTint(context, Smoking.tinted(world, ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        SmokeContents.of(strain(world, ModStrains.SCHWAG), 1)),
                ModParticles.TERPENE_SMOKE, Terpenes.mix(WHITE, 0xA89A6E, Terpenes.SMOKE_SHARE), "a schwag pipe's exhale");
        context.assertTrue(Smoking.tinted(world, ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        SmokeContents.of(strain(world, ModStrains.HASHISH), 2)) == ParticleTypes.CAMPFIRE_COSY_SMOKE,
                "a hash bowl's exhale is not the plain smoke");

        // A pack's strain naming a terpene no pack defines loads, and smokes plain.
        JsonObject json = Strain.CODEC.encodeStart(JsonOps.INSTANCE, kush.value()).getOrThrow(false, error -> { }).getAsJsonObject();
        json.addProperty("terpene", "hempdustry-gametest:missing");
        Strain stray = Strain.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(false, error -> { });
        Line.equal(context, stray.traits().terpene().map(key -> key.location()),
                Optional.of(new ResourceLocation("hempdustry-gametest", "missing")), "the stray strain's terpene key");
        context.assertTrue(Smoking.tinted(world, ParticleTypes.CLOUD, SmokeContents.of(Holder.direct(stray), 2)) == ModParticles.VAPOUR,
                "a strain naming a missing terpene does not vape plain");

        // No device ever exhales vanilla's cloud, whatever is in the bowl: that particle sinks to the feet of any
        // player within two blocks, so a puff breathed out at the mouth fell to the floor.
        Map<String, SmokeContents> loads = new LinkedHashMap<>();
        loads.put("Purple Kush", SmokeContents.of(kush, 2));
        loads.put("a strain with a missing terpene", SmokeContents.of(Holder.direct(stray), 2));
        loads.put("hash", SmokeContents.of(strain(world, ModStrains.HASHISH), 2));
        loads.put("scorched hemp", SmokeContents.of(strain(world, ModStrains.SCORCHED_HEMP), 1));
        for (DeviceType device : DeviceType.values()) {
            for (Map.Entry<String, SmokeContents> load : loads.entrySet()) {
                ParticleOptions exhale = Smoking.tinted(world, device.exhaleParticle(), load.getValue());
                context.assertFalse(exhale.getType() == ParticleTypes.CLOUD,
                        device + " exhales vanilla's sinking cloud for " + load.getKey());
            }
        }

        // Every plant strain's crop gives off its own wisp; the fibre crop, which no strain names, humulene's.
        for (Holder.Reference<Strain> strain : Strain.all(DataRegistries.of(world))) {
            Optional<Item> seeds = strain.value().seedItem();
            Optional<Terpene> terpene = Terpenes.of(strain.value(), DataRegistries.of(world));
            if (!seeds.isPresent() || !(seeds.get() instanceof BlockItem blockItem) || !terpene.isPresent()) {
                continue;
            }
            assertTint(context, RipeAroma.wisp(world, blockItem.getBlock()), ModParticles.TERPENE_AROMA,
                    Terpenes.mix(WHITE, terpene.get().color(), Terpenes.SMOKE_SHARE),
                    strain.key().location() + "'s ripe wisp");
        }
        assertTint(context, RipeAroma.wisp(world, ModBlocks.INDUSTRIAL_HEMP_CROP), ModParticles.TERPENE_AROMA,
                Terpenes.mix(WHITE, COLOURS.get(Terpene.HUMULENE), Terpenes.SMOKE_SHARE), "Industrial Hemp's ripe wisp");
        context.assertTrue(RipeAroma.wisp(world, net.minecraft.world.level.block.Blocks.WHEAT) == ModParticles.AROMA,
                "a plant with no terpene (wheat) does not get the plain aroma");
        context.succeed();
    }

    /**
     * The stack's tooltip names {@code chemotypeKey}, then humulene in its colour. Read as a player in
     * this level sees it: a 1.16.5 item learns the world from the player its tooltip is shown to.
     */
    private static void assertNames(GameTestHelper context, ServerLevel world, ItemStack stack, String chemotypeKey) {
        List<Component> lines = Line.tooltip(context, stack);
        List<String> keys = lines.stream()
                .map(line -> line instanceof TranslatableComponent translatable ? translatable.getKey() : "")
                .collect(Collectors.toList());
        int chemotype = keys.indexOf(chemotypeKey);
        int humulene = keys.indexOf("hempdustry.terpene.humulene");
        context.assertTrue(chemotype > 0 && humulene == chemotype + 1,
                stack.getItem() + "'s tooltip does not read " + chemotypeKey + " then humulene: " + keys);
        Line.equal(context, lines.get(humulene).getStyle().getColor(), TextColor.fromRgb(COLOURS.get(Terpene.HUMULENE)),
                "humulene's tooltip colour on " + stack.getItem());
    }

    private static void assertTint(GameTestHelper context, ParticleOptions particle, ParticleType<ColorParticleOption> type,
                                   int rgb, String what) {
        context.assertTrue(particle instanceof ColorParticleOption, what + " is " + particle + ", not tinted");
        ColorParticleOption tinted = (ColorParticleOption) particle;
        context.assertTrue(tinted.getType() == type, what + " is " + tinted.getType() + ", not " + type);
        int expected = 0xFF000000 | rgb;
        int got = Math.round(tinted.getAlpha() * 255) << 24 | Math.round(tinted.getRed() * 255) << 16
                | Math.round(tinted.getGreen() * 255) << 8 | Math.round(tinted.getBlue() * 255);
        Line.equal(context, Integer.toHexString(got), Integer.toHexString(expected), what + "'s colour");
    }

    private static Holder<Strain> strain(ServerLevel world, ResourceKey<Strain> key) {
        return DataRegistries.of(world).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key);
    }
}

package com.warlonmhite.hempdustry.test;

import net.minecraft.core.particles.ParticleOptions;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.stash.StashNose;
import com.warlonmhite.hempdustry.block.custom.stash.TerpenePuff;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.particle.TerpenePuffOption;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.Terpene;
import com.warlonmhite.hempdustry.strain.internal.Terpenes;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.util.Christmas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * Christmas: vanilla's three days, a Stash Jar holding pinene opening festive by the server's clock, and every jar's
 * item dressed for the same days by the player's. Every date here is a fixed clock: no test reads the real one.
 */
public final class ChristmasGameTest {

    /**
     * A festive puff reaches a client festive, and a command can ask for one: on this version a particle writes
     * itself to a packet and reads a command by hand, so the mark goes through both and back, plain and festive.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFestivePuffCrossesTheWire(GameTestHelper context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        for (boolean festive : new boolean[] {false, true}) {
            TerpenePuffOption sent = new TerpenePuffOption(0x55AA33, StashNose.SOFT, festive);
            net.minecraft.network.FriendlyByteBuf wire = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            sent.writeToNetwork(wire);
            TerpenePuffOption got = TerpenePuffOption.DESERIALIZER.fromNetwork(
                    com.warlonmhite.hempdustry.particle.ModParticles.TERPENE_PUFF, wire);
            wire.release();
            context.assertTrue(got.equals(sent), "a puff sent as " + sent + " arrived as " + got);
            String command = sent.writeToString();
            TerpenePuffOption read = TerpenePuffOption.DESERIALIZER.fromCommand(com.warlonmhite.hempdustry.particle.ModParticles.TERPENE_PUFF,
                    new com.mojang.brigadier.StringReader(command.substring(command.indexOf(' '))));
            context.assertTrue(read.equals(sent), "the command " + command + " read back as " + read);
        }
        context.succeed();
    }
    private static final Clock CHRISTMAS_EVE = at("2026-12-24T12:00:00Z");
    private static final Clock AFTER = at("2026-12-27T12:00:00Z");

    /** 24, 25 and 26 December, from the first second to the last, any year, in the clock's own time zone. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void christmasIsVanillasThreeDays(GameTestHelper context) {
        expect(context, "2026-12-23T23:59:59Z", false);
        expect(context, "2026-12-24T00:00:00Z", true);
        expect(context, "2026-12-25T12:00:00Z", true);
        expect(context, "2026-12-26T23:59:59Z", true);
        expect(context, "2026-12-27T00:00:00Z", false);
        expect(context, "2031-12-25T08:00:00Z", true);
        expect(context, "2028-02-29T12:00:00Z", false);
        expect(context, "2026-10-31T12:00:00Z", false);
        expect(context, "2027-01-01T00:00:00Z", false);
        // Half past eleven on the 23rd in UTC is half past midnight on the 24th in Paris: the clock's zone decides.
        Instant lateOn23rd = Instant.parse("2026-12-23T23:30:00Z");
        context.assertTrue(Christmas.on(Clock.fixed(lateOn23rd, ZoneId.of("Europe/Paris"))),
                "half past midnight on 24 December in Paris is not Christmas");
        context.assertTrue(!Christmas.on(Clock.fixed(lateOn23rd, ZoneOffset.UTC)),
                "half past eleven on 23 December in UTC is Christmas");
        // A test's clock holds only inside its call, and the one it replaced comes back after it.
        Christmas.during(CHRISTMAS_EVE, () -> {
            context.assertTrue(Christmas.today(), "the clock set for Christmas Eve does not read Christmas");
            Christmas.during(AFTER, () -> context.assertTrue(!Christmas.today(), "27 December reads Christmas"));
            context.assertTrue(Christmas.today(), "a clock set inside another did not give it back");
        });
        context.succeed();
    }

    /** Any buds of a pinene strain make a jar festive, however few; schwag and other strains do not. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void pineneIsAnyRuderalisInTheJar(GameTestHelper context) {
        var registries = DataRegistries.of(context.getLevel());
        context.assertTrue(TerpenePuff.holdsPinene(registries, jar(buds(ModItems.RUDERALIS_BUDS, 64, BudTier.MIDS))),
                "a jar of Ruderalis holds no pinene");
        context.assertTrue(TerpenePuff.holdsPinene(registries,
                        jar(buds(ModItems.INDICA_BUDS, 127, BudTier.EPIC), buds(ModItems.RUDERALIS_BUDS, 1, BudTier.MIDS))),
                "one Ruderalis bud under 127 Purple Kush is no pinene");
        context.assertTrue(!TerpenePuff.holdsPinene(registries,
                        jar(buds(ModItems.INDICA_BUDS, 64, BudTier.EPIC), buds(ModItems.SATIVA_BUDS, 64, BudTier.EPIC))),
                "Purple Kush and Lemon Haze hold pinene");
        context.assertTrue(!TerpenePuff.holdsPinene(registries, jar(new ItemStack(ModItems.SCHWAG, 40))),
                "schwag holds pinene");
        context.assertTrue(!TerpenePuff.holdsPinene(registries, StashContents.EMPTY), "an empty jar holds pinene");
        // The rule is the terpene's, not Ruderalis's name: every built-in strain is asked.
        List<String> pinene = new ArrayList<>();
        Strain.registry(registries).listElements().forEach(strain -> {
            Item buds = strain.value().buds();
            if (!Strain.fromBuds(registries, buds).map(strain::equals).orElse(false)) {
                return; // buds another strain answers for
            }
            boolean holds = TerpenePuff.holdsPinene(registries, jar(buds(buds, 8, BudTier.MIDS)));
            boolean should = strain.value().traits().terpene().filter(Terpene.PINENE::equals).isPresent();
            context.assertTrue(holds == should, strain.key().location() + "'s buds hold pinene " + holds + ", its terpene says " + should);
            if (holds) {
                pinene.add(strain.key().location().toString());
            }
        });
        context.assertTrue(!pinene.isEmpty(), "no strain carries pinene, so nothing is festive at Christmas");
        context.succeed();
    }

    /**
     * Opened by hand at Christmas, a jar holding pinene lets off its own puff for its own nose with the epic helix
     * added, and chimes; its lid still lifts for its own nose. The day after, the same jar opens as on any day, and
     * at Christmas a jar with no pinene opens as on any day too.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aPineneJarOpensFestiveAtChristmas(GameTestHelper context) {
        BlockPos floor = new BlockPos(3, 1, 3);
        BlockPos jarPos = floor.above();
        context.setBlock(floor, Blocks.STONE);
        context.setBlock(jarPos, ModBlocks.STASH_JAR.defaultBlockState());
        StashJarBlockEntity jar = (StashJarBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(jarPos));
        BlockPos where = context.absolutePos(jarPos);
        Vec3 at = Vec3.atCenterOf(where);
        Players.Watched opener = Players.watched(context);
        Line.setPos(opener.player(), at.add(0.0, 0.0, -1.5));
        opener.sent();

        StashContents mids = jar(buds(ModItems.RUDERALIS_BUDS, 64, BudTier.MIDS));
        StashNose soft = StashNose.of(mids);
        context.assertTrue(soft == StashNose.SOFT, "64 Mids Ruderalis smells " + soft);
        int ruderalis = smoke(context, ModItems.RUDERALIS_BUDS);

        // Christmas Eve: the jar's own soft puff, festive, and the chime an epic jar rings.
        jar.setContents(mids);
        Christmas.during(CHRISTMAS_EVE, () -> Players.click(context, opener.player(), jarPos, ItemStack.EMPTY));
        context.assertTrue(opener.player().getMainHandItem().getItem() == ModItems.RUDERALIS_BUDS, "an empty hand took nothing out");
        List<Packet<?>> eve = opener.sent();
        TerpenePuffOption festive = new TerpenePuffOption(ruderalis, StashNose.SOFT, true);
        context.assertTrue(puffs(eve).equals(ImmutableList.of(festive)), "a Mids Ruderalis jar opened on Christmas Eve let off "
                + puffs(eve) + ", not " + festive);
        context.assertTrue(chimes(eve) == 1, "a pinene jar opened on Christmas Eve chimed " + chimes(eve) + " time(s)");

        context.runAfterDelay(2, () -> {
            // The lid tells the jar's true nose, Christmas or not.
            int lid = StashJarBlockEntity.lidMotion(StashNose.SOFT.ordinal(), Direction.NORTH);
            List<Integer> lids = lids(opener.sent(), where);
            context.assertTrue(lids.equals(ImmutableList.of(lid)), "a Mids jar opened at Christmas moved its lid " + lids
                    + ", not " + lid + " (its own soft nose)");

            // 27 December: the same jar as on any day. Inside a tick the server holds a player's packets until
            // the tick ends, so each opening below is read two ticks after it.
            opener.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            jar.setContents(mids);
            Christmas.during(AFTER, () -> Players.click(context, opener.player(), jarPos, ItemStack.EMPTY));
            context.runAfterDelay(2, () -> {
                List<Packet<?>> after = opener.sent();
                TerpenePuffOption plain = new TerpenePuffOption(ruderalis, StashNose.SOFT);
                context.assertTrue(puffs(after).equals(ImmutableList.of(plain)), "a Mids Ruderalis jar opened on 27 December let off "
                        + puffs(after) + ", not " + plain);
                context.assertTrue(chimes(after) == 0, "a Mids jar opened on 27 December chimed");

                // Christmas Eve again, a jar of Purple Kush: no pinene, no festive puff, no chime.
                opener.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                jar.setContents(jar(buds(ModItems.INDICA_BUDS, 64, BudTier.DANK)));
                Christmas.during(CHRISTMAS_EVE, () -> Players.click(context, opener.player(), jarPos, ItemStack.EMPTY));
                context.runAfterDelay(2, () -> {
                    List<Packet<?>> kush = opener.sent();
                    TerpenePuffOption decent = new TerpenePuffOption(smoke(context, ModItems.INDICA_BUDS), StashNose.DECENT);
                    context.assertTrue(puffs(kush).equals(ImmutableList.of(decent)),
                            "a Dank Purple Kush jar opened on Christmas Eve let off " + puffs(kush) + ", not " + decent);
                    context.assertTrue(chimes(kush) == 0, "a jar with no pinene opened on Christmas Eve chimed");

                    // Shut again, so the creepers of the tests beside this one are not drawn to it.
                    jar.letSmellOut(context.getLevel().getGameTime());
                    context.succeed();
                });
            });
        });
    }

    /**
     * Each Stash Jar's item puts the gift's ribbon over the jar at every fill on the days {@link Christmas} names: the
     * client reads {@code hempdustry:christmas} off the player's own clock, as the chest's item does on later
     * Minecraft, and an override on it picks a wrapped twin of each fill's model, the same planes with the gift's two
     * on top. On the other days every fill draws its own model, as before.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyJarItemIsWrappedOnTheSameDays(GameTestHelper context) {
        String[] fills = {"empty", "low", "mid", "full"};
        for (Block block : ModBlocks.STASH_JARS) {
            String id = Registry.BLOCK.getKey(block).getPath();
            List<JsonElement> overrides = com.google.common.collect.Lists.newArrayList(model(context, id).getAsJsonArray("overrides"));
            for (int fill = 0; fill < fills.length; fill++) {
                String plain = "hempdustry:item/" + id + "_" + fills[fill];
                String wrapped = plain + "_gift";
                String onOtherDays = picked(overrides, fill, 0);
                context.assertTrue(plain.equals(onOtherDays == null ? "hempdustry:item/" + id + "_empty" : onOtherDays),
                        id + " at fill " + fills[fill] + " draws " + onOtherDays + " on other days, not " + plain);
                String atChristmas = picked(overrides, fill, 1);
                context.assertTrue(wrapped.equals(atChristmas),
                        id + " at fill " + fills[fill] + " draws " + atChristmas + " at Christmas, not " + wrapped);

                JsonObject jar = model(context, id + "_" + fills[fill]);
                JsonObject gift = model(context, id + "_" + fills[fill] + "_gift");
                List<JsonElement> jarPlanes = com.google.common.collect.Lists.newArrayList(jar.getAsJsonArray("elements"));
                List<JsonElement> giftPlanes = com.google.common.collect.Lists.newArrayList(gift.getAsJsonArray("elements"));
                context.assertTrue(giftPlanes.size() == jarPlanes.size() + 2
                                && giftPlanes.subList(0, jarPlanes.size()).equals(jarPlanes),
                        id + "_" + fills[fill] + "_gift is not the jar's own planes with the gift's two on top");
                JsonObject textures = Line.copy(jar.getAsJsonObject("textures"));
                textures.addProperty("gift", "hempdustry:item/stash_jar_gift");
                context.assertTrue(textures.equals(gift.getAsJsonObject("textures")),
                        id + "_" + fills[fill] + "_gift draws " + gift.get("textures") + ", not " + textures);
            }
        }
        context.succeed();
    }

    /**
     * The model an item's overrides pick for these property values, as vanilla resolves them: the last override
     * whose every predicate the values reach; null for none, which is the item's own model.
     */
    private static String picked(List<JsonElement> overrides, int fill, int christmas) {
        String picked = null;
        for (JsonElement element : overrides) {
            JsonObject override = element.getAsJsonObject();
            JsonObject predicate = override.getAsJsonObject("predicate");
            boolean matches = true;
            for (String key : Line.keys(predicate)) {
                int value = switch (key) {
                    case "hempdustry:stash_fill" -> fill;
                    case "hempdustry:christmas" -> christmas;
                    default -> throw new IllegalStateException("an override on " + key);
                };
                matches &= value >= predicate.get(key).getAsFloat();
            }
            if (matches) {
                picked = override.get("model").getAsString();
            }
        }
        return picked;
    }

    private static JsonObject model(GameTestHelper context, String name) {
        Path file = Sweep.modFiles().get("assets/hempdustry/models/item/" + name + ".json");
        context.assertTrue(file != null, "no item model " + name);
        try (Reader reader = Files.newBufferedReader(file)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void expect(GameTestHelper context, String instant, boolean christmas) {
        context.assertTrue(Christmas.on(at(instant)) == christmas, instant + (christmas ? " is not" : " is") + " Christmas");
    }

    private static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    private static int smoke(GameTestHelper context, Item buds) {
        var registries = DataRegistries.of(context.getLevel());
        return Terpenes.smokeTint(Strain.fromBuds(registries, buds).get().value(), registries)
                .orElse(TerpenePuff.PLAIN);
    }

    private static List<Integer> lids(List<Packet<?>> sent, BlockPos at) {
        return sent.stream().filter(packet -> packet instanceof ClientboundBlockEventPacket event
                        && Line.<Integer>read(event, "b0") == StashJarBlockEntity.LID_EVENT && Line.read(event, "pos").equals(at))
                .map(packet -> Line.<Integer>read(packet, "b1")).collect(Collectors.toList());
    }

    private static long chimes(List<Packet<?>> sent) {
        return sent.stream().filter(packet -> packet instanceof ClientboundSoundPacket sound
                && Line.read(sound, "sound") == SoundEvents.NOTE_BLOCK_CHIME).count();
    }

    private static List<TerpenePuffOption> puffs(List<Packet<?>> sent) {
        return sent.stream()
                .filter(packet -> packet instanceof ClientboundLevelParticlesPacket)
                .map(packet -> Line.<ParticleOptions>read(packet, "particle"))
                .filter(particle -> particle instanceof TerpenePuffOption)
                .map(particle -> (TerpenePuffOption) particle)
                .collect(Collectors.toList());
    }

    private static StashContents jar(ItemStack... stacks) {
        StashContents.Mutable stash = StashContents.EMPTY.mutable();
        for (ItemStack stack : stacks) {
            stash.insert(stack.copy(), Integer.MAX_VALUE);
        }
        return stash.toImmutable();
    }

    private static ItemStack buds(Item item, int count, BudTier tier) {
        return Tiers.stamp(new ItemStack(item, count), tier);
    }
}

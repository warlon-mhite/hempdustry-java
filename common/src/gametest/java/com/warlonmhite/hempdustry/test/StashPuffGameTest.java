package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.strain.internal.Terpenes;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.GrowFanBlock;
import com.warlonmhite.hempdustry.block.custom.stash.StashNose;
import com.warlonmhite.hempdustry.block.custom.stash.TerpenePuff;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.particle.TerpenePuffOption;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.Strain;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * The terpene puff: how a Stash Jar smells when it is opened, read off the whole jar, and who sees it.
 */
public final class StashPuffGameTest {

    /** The agreed table: the mean of the jar's tiers (schwag −4), less one per other kind, rounded down. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarsNoseIsTheWholeJar(GameTestHelper context) {
        Item kush = ModItems.INDICA_BUDS;
        Item haze = ModItems.SATIVA_BUDS;
        expect(context, "128 Epic Purple Kush", StashNose.EPIC, buds(kush, 128, BudTier.EPIC));
        expect(context, "128 Top Shelf Purple Kush", StashNose.STRONG, buds(kush, 128, BudTier.TOP_SHELF));
        expect(context, "128 Dank Purple Kush", StashNose.DECENT, buds(kush, 128, BudTier.DANK));
        expect(context, "128 Mids Purple Kush", StashNose.SOFT, buds(kush, 128, BudTier.MIDS));
        expect(context, "120 Epic + 8 schwag", StashNose.DECENT, buds(kush, 120, BudTier.EPIC), schwag(8));
        expect(context, "127 Epic + 1 schwag", StashNose.DECENT, buds(kush, 127, BudTier.EPIC), schwag(1));
        expect(context, "127 Epic + 1 Mids, one strain", StashNose.STRONG,
                buds(kush, 127, BudTier.EPIC), buds(kush, 1, BudTier.MIDS));
        expect(context, "64 Epic Purple Kush + 64 Epic Lemon Haze", StashNose.STRONG,
                buds(kush, 64, BudTier.EPIC), buds(haze, 64, BudTier.EPIC));
        expect(context, "96 Epic Purple Kush + 32 Mids Lemon Haze", StashNose.DECENT,
                buds(kush, 96, BudTier.EPIC), buds(haze, 32, BudTier.MIDS));
        expect(context, "96 Epic + 32 schwag", StashNose.SOFT, buds(kush, 96, BudTier.EPIC), schwag(32));
        expect(context, "64 Epic + 64 schwag", StashNose.ROTTEN, buds(kush, 64, BudTier.EPIC), schwag(64));
        expect(context, "a jar of schwag", StashNose.ROTTEN, schwag(40));
        // Two schwag chemotypes are two kinds: schwag pays by its weight and as a kind.
        expect(context, "schwag of two chemotypes", StashNose.ROTTEN, schwag(10),
                Chemotypes.stamp(new ItemStack(ModItems.SCHWAG, 10), Chemotype.CBD_DOMINANT));
        // Stale with no schwag to blame: three kinds of Mids.
        expect(context, "Mids of three strains", StashNose.STALE, buds(kush, 20, BudTier.MIDS),
                buds(haze, 20, BudTier.MIDS), buds(ModItems.RUDERALIS_BUDS, 20, BudTier.MIDS));
        context.assertTrue(StashNose.of(StashContents.EMPTY) == StashNose.STALE, "an empty jar smells of something");
        // The order things went in changes nothing: the sums decide.
        StashContents one = jar(buds(kush, 50, BudTier.EPIC), schwag(3), buds(kush, 50, BudTier.MIDS));
        StashContents other = jar(buds(kush, 50, BudTier.MIDS), buds(kush, 50, BudTier.EPIC), schwag(3));
        context.assertTrue(StashNose.of(one) == StashNose.of(other), "the nose moved with the order things went in: "
                + StashNose.of(one) + " and " + StashNose.of(other));
        context.succeed();
    }

    /**
     * An empty hand opening a placed jar lets off the puff for everyone within particle range (and an epic
     * jar its chime within a block sound's 16), the opener
     * too, in the colour of what came out and at the whole jar's nose; putting buds in lets off none, and
     * nor does a click that takes nothing out.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void anOpenedJarPuffsForEveryoneNear(GameTestHelper context) {
        BlockPos floor = new BlockPos(3, 1, 3);
        BlockPos jarPos = floor.above();
        context.setBlock(floor, Blocks.STONE);
        context.setBlock(jarPos, ModBlocks.DIAMOND_STASH_JAR.defaultBlockState());
        StashJarBlockEntity jar = (StashJarBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(jarPos));
        jar.setContents(jar(buds(ModItems.INDICA_BUDS, 128, BudTier.EPIC)));

        Vec3 at = Vec3.atCenterOf(context.absolutePos(jarPos));
        Players.Watched opener = Players.watched(context);
        Players.Watched near = Players.watched(context);
        Players.Watched far = Players.watched(context);
        Line.setPos(opener.player(), at.add(1.5, 0.0, 0.0));
        Line.setPos(near.player(), at.add(0.0, 0.0, 12.0));
        Line.setPos(far.player(), at.add(0.0, 0.0, 40.0));
        clear(opener, near, far);

        Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
        context.assertTrue(opener.player().getMainHandItem().getItem() == ModItems.INDICA_BUDS, "an empty hand took nothing out");
        int smoke = Terpenes.smokeTint(Strain.fromBuds(DataRegistries.of(context.getLevel()), ModItems.INDICA_BUDS).get().value(), DataRegistries.of(context.getLevel())).orElse(TerpenePuff.PLAIN);
        TerpenePuffOption expected = new TerpenePuffOption(smoke, StashNose.EPIC);
        List<Packet<?>> openerSaw = opener.sent();
        List<Packet<?>> nearSaw = near.sent();
        context.assertTrue(puffs(openerSaw).equals(ImmutableList.of(expected)), "the opener saw " + puffs(openerSaw) + ", not " + expected);
        context.assertTrue(puffs(nearSaw).equals(ImmutableList.of(expected)), "a player 12 blocks off saw " + puffs(nearSaw));
        List<Packet<?>> farSaw = far.sent();
        context.assertTrue(puffs(farSaw).isEmpty(), "a player 40 blocks off saw a puff");

        // An epic jar rings, for everyone near.
        context.assertTrue(chimes(openerSaw) == 1 && chimes(nearSaw) == 1,
                "an epic jar opened chimed " + chimes(openerSaw) + " time(s) for the opener and " + chimes(nearSaw) + " nearby");

        // Putting buds back in is no opening.
        Players.click(context, opener.player(), jarPos, opener.player().getMainHandItem());
        List<Packet<?>> putting = near.sent();
        context.assertTrue(puffs(putting).isEmpty(), "putting buds into a jar let off a puff");


        // An empty jar opened gives nothing and smells of nothing.
        jar.setContents(StashContents.EMPTY);
        Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
        List<Packet<?>> nothing = opener.sent();
        context.assertTrue(puffs(nothing).isEmpty(), "an empty jar let off a puff");

        // A spoiled jar reeks in stale hay whatever comes out of it.
        jar.setContents(jar(schwag(64), buds(ModItems.INDICA_BUDS, 64, BudTier.EPIC)));
        Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
        List<Packet<?>> spoiled = opener.sent();
        List<TerpenePuffOption> rotten = puffs(spoiled);
        context.assertTrue(chimes(spoiled) == 0, "a rotten jar opened chimed");

        context.assertTrue(rotten.equals(ImmutableList.of(new TerpenePuffOption(TerpenePuff.STALE_HAY, StashNose.ROTTEN))),
                "64 Epic over 64 schwag opened let off " + rotten);
        context.succeed();
    }

    /**
     * Every hand that opens a placed jar lifts its lid for everyone within a block event's 64 blocks, tipped
     * toward the opener: taking out with the jar's nose, putting in with a quick lift; a click on an empty jar
     * moves nothing. Block events go out at the end of the tick, so each step waits for it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aHandOpeningAJarLiftsItsLid(GameTestHelper context) {
        BlockPos floor = new BlockPos(3, 1, 3);
        BlockPos jarPos = floor.above();
        context.setBlock(floor, Blocks.STONE);
        context.setBlock(jarPos, ModBlocks.STASH_JAR.defaultBlockState());
        StashJarBlockEntity jar = (StashJarBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(jarPos));
        jar.setContents(jar(buds(ModItems.INDICA_BUDS, 100, BudTier.EPIC)));
        BlockPos where = context.absolutePos(jarPos);
        Vec3 at = Vec3.atCenterOf(where);
        Players.Watched opener = Players.watched(context);
        Players.Watched far = Players.watched(context);
        Line.setPos(opener.player(), at.add(0.0, 0.0, -1.5));
        Line.setPos(far.player(), at.add(40.0, 0.0, 0.0));
        clear(opener, far);

        Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
        context.runAfterDelay(2, () -> {
            int epic = StashJarBlockEntity.lidMotion(StashNose.EPIC.ordinal(), Direction.NORTH);
            List<Integer> seen = lids(opener.sent(), where);
            List<Integer> farSeen = lids(far.sent(), where);
            context.assertTrue(seen.equals(ImmutableList.of(epic)) && farSeen.equals(ImmutableList.of(epic)),
                    "an epic jar opened from the north moved its lid " + seen + " for the opener and " + farSeen
                            + " 40 blocks off, not " + epic);
            Players.click(context, opener.player(), jarPos, opener.player().getMainHandItem());
            context.runAfterDelay(2, () -> {
                List<Integer> putting = lids(opener.sent(), where);
                context.assertTrue(putting.equals(ImmutableList.of(StashJarBlockEntity.lidMotion(StashJarBlockEntity.INSERTED, Direction.NORTH))),
                        "putting buds in moved the lid " + putting);
                jar.setContents(StashContents.EMPTY);
                Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
                context.runAfterDelay(2, () -> {
                    List<Integer> none = lids(opener.sent(), where);
                    context.assertTrue(none.isEmpty(), "a click on an empty jar moved the lid " + none);
                    context.succeed();
                });
            });
        });
    }

    /**
     * {@code client.terpenePuffs} and {@code client.fanPuffs} are each player's own: off, this game draws neither a
     * jar's puff nor a fan's, and on (the default) a running fan puffs and a stopped one does not. A game that
     * hosts its own world reads its own client file on the server's side too, and it must change nothing for anyone
     * else: with both off there, an opened jar still sends its puff to the players near it. The puffs themselves are drawn on a client, which a game test has none
     * of, so what is held here is the switch each draw asks and what the server sends.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void thePuffSwitchesAreEachClientsOwn(GameTestHelper context) {
        BlockState running = ModBlocks.GROW_FAN.defaultBlockState().setValue(GrowFanBlock.POWERED, true);
        BlockState stopped = ModBlocks.GROW_FAN.defaultBlockState();
        // An empty client file is every default.
        ConfigGameTest.withClientConfig("{}", () -> {
            context.assertTrue(GrowFanBlock.puffs(running) && !GrowFanBlock.puffs(stopped),
                    "at the defaults a running fan puffs " + GrowFanBlock.puffs(running) + ", a stopped one "
                            + GrowFanBlock.puffs(stopped));
            context.assertTrue(TerpenePuff.drawn(), "at the defaults a jar's puff is not drawn");
        });

        BlockPos floor = new BlockPos(3, 1, 3);
        BlockPos jarPos = floor.above();
        context.setBlock(floor, Blocks.STONE);
        context.setBlock(jarPos, ModBlocks.STASH_JAR.defaultBlockState());
        StashJarBlockEntity jar = (StashJarBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(jarPos));
        jar.setContents(jar(buds(ModItems.INDICA_BUDS, 64, BudTier.DANK)));
        Players.Watched opener = Players.watched(context);
        Players.Watched near = Players.watched(context);
        Vec3 at = Vec3.atCenterOf(context.absolutePos(jarPos));
        Line.setPos(opener.player(), at.add(1.5, 0.0, 0.0));
        Line.setPos(near.player(), at.add(0.0, 0.0, 6.0));
        clear(opener, near);
        int smoke = Terpenes.smokeTint(Strain.fromBuds(DataRegistries.of(context.getLevel()), ModItems.INDICA_BUDS)
                .get().value(), DataRegistries.of(context.getLevel())).orElse(TerpenePuff.PLAIN);
        TerpenePuffOption expected = new TerpenePuffOption(smoke, StashNose.of(jar.contents()));

        ConfigGameTest.withClientConfig("{ \"client\": { \"fanPuffs\": false, \"terpenePuffs\": false } }", () -> {
            context.assertTrue(!GrowFanBlock.puffs(running), "with fanPuffs off a running fan still puffs");
            context.assertTrue(!TerpenePuff.drawn(), "with terpenePuffs off a jar's puff is still drawn");
            Players.click(context, opener.player(), jarPos, ItemStack.EMPTY);
            context.assertTrue(opener.player().getMainHandItem().getItem() == ModItems.INDICA_BUDS, "an empty hand took nothing out");
            List<TerpenePuffOption> seen = puffs(near.sent());
            context.assertTrue(seen.contains(expected), "with this game's own terpenePuffs off, a player near an opened"
                    + " jar was sent " + seen + ", not " + expected);
        });
        // Shut again, so the creepers of the tests beside this one are not drawn to it.
        jar.letSmellOut(context.getLevel().getGameTime());
        context.succeed();
    }

    private static void clear(Players.Watched... players) {
        for (Players.Watched player : players) {
            player.sent();
        }
    }

    /**
     * The puff on this version's wire: a particle's options are written and read by hand here
     * ({@code ParticleOptions#writeToNetwork}, the type's deserializer), not by a stream codec, so every
     * nose and a colour go through a real particle packet's bytes and through the command form, and come
     * back as they went.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void aPuffCrossesTheWireWhole(GameTestHelper context) throws CommandSyntaxException, java.io.IOException {
        for (StashNose nose : StashNose.values()) {
            for (int colour : new int[]{TerpenePuff.PLAIN, TerpenePuff.STALE_HAY, 0x6A4C9C}) {
                TerpenePuffOption sent = new TerpenePuffOption(colour, nose);
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                new ClientboundLevelParticlesPacket(sent, false, 1.0, 2.0, 3.0, 0.0F, 0.0F, 0.0F, 0.0F, 0).write(buf);
                ClientboundLevelParticlesPacket received = new ClientboundLevelParticlesPacket();
                received.read(buf);
                ParticleOptions read = Line.read(received, "particle");
                context.assertTrue(sent.equals(read), sent + " came off the wire as " + read);
                context.assertTrue(buf.readableBytes() == 0, sent + " left " + buf.readableBytes() + " byte(s) unread");
                ParticleOptions typed = ParticleArgument.readParticle(new StringReader(sent.writeToString()));
                context.assertTrue(sent.equals(typed), sent + " typed as '" + sent.writeToString() + "' reads " + typed);
            }
        }
        context.succeed();
    }

    /**
     * Every lid event among {@code sent} for the jar at {@code at}: its value, the motion and the side. Other
     * tests run beside this one in the same world, so their jars' events reach these players too.
     */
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

    private static void expect(GameTestHelper context, String what, StashNose nose, ItemStack... stacks) {
        StashNose got = StashNose.of(jar(stacks));
        context.assertTrue(got == nose, what + " smells " + got + ", not " + nose);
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

    private static ItemStack schwag(int count) {
        return new ItemStack(ModItems.SCHWAG, count);
    }
}

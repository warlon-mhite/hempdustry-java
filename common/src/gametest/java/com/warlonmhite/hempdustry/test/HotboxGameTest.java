package com.warlonmhite.hempdustry.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.custom.Climate;
import com.warlonmhite.hempdustry.block.custom.FanWind;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.config.EffectPolicy;
import com.warlonmhite.hempdustry.haze.Breath;
import com.warlonmhite.hempdustry.haze.HazeOption;
import com.warlonmhite.hempdustry.haze.Hotbox;
import com.warlonmhite.hempdustry.haze.RoomAir;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * The hotbox: smoke hangs in a closed room whatever its walls are, in the colours of what was smoked; an open door or a
 * running Grow Fan clears it; whoever stays in it gets a passive high from THC and nothing else, told by what is in the
 * smoke and never by a strain's name; and nobody already high gets anything of it.
 *
 * <p>The two strains {@code hempdustry-gametest:bred_thc} and {@code bred_cbd} are this test's own files, alike but for
 * their chemotype and terpene, and stand for a strain a pack adds or a player breeds. They are read through the codec a
 * pack's strain goes through but not loaded in the test world, whose every strain other tests hold to the mod's own
 * (its art, its names, its terpene): all the mod's code sees of them is a load of something it never heard of.
 */
public final class HotboxGameTest {
    private static final ResourceKey<Strain> BRED_THC = bred("bred_thc");
    private static final ResourceKey<Strain> BRED_CBD = bred("bred_cbd");
    /** Where a smoker stands in the one-room tests, and the way out of that room: a doorway two high. */
    private static final BlockPos INSIDE = new BlockPos(3, 2, 3);
    private static final BlockPos DOORWAY = new BlockPos(3, 2, 1);
    /** A hit's exhale and the look at the room after it are long done by then. */
    private static final int BREATHED = 60;

    private static ResourceKey<Strain> bred(String name) {
        return ResourceKey.create(Strain.REGISTRY_KEY, Identifier.fromNamespaceAndPath("hempdustry-gametest", name));
    }

    /** Four hits fill a closed room, three do not, and a vaporizer's count half; in the open nothing hangs. */
    public static void smokeHangsInAClosedRoom(GameTestHelper context) {
        room(context, new BlockPos(1, 1, 1), 5, Blocks.GLASS.defaultBlockState());
        for (int i = 0; i < 3; i++) {
            hit(context, INSIDE, ModItems.WOODEN_PIPE, ModStrains.INDICA);
        }
        context.startSequence().thenExecuteAfter(BREATHED, () -> {
            Hotbox.Haze three = at(context, INSIDE);
            context.assertTrue(Math.abs(three.hits() - 3.0F) < 0.01F && !three.hazy(), "three pipe hits in a glass room: " + three);
            hit(context, INSIDE, ModItems.VAPORIZER, ModStrains.INDICA);
        }).thenExecuteAfter(BREATHED, () -> {
            Hotbox.Haze half = at(context, INSIDE);
            context.assertTrue(Math.abs(half.hits() - 3.5F) < 0.01F && !half.hazy(), "three pipe hits and a vaporizer's: " + half);
            hit(context, INSIDE, ModItems.VAPORIZER, ModStrains.INDICA);
        }).thenExecuteAfter(BREATHED, () -> {
            Hotbox.Haze four = at(context, INSIDE);
            context.assertTrue(Math.abs(four.hits() - 4.0F) < 0.01F && four.hazy(), "three pipe hits and two of a vaporizer's: " + four);
            context.assertTrue(at(context, new BlockPos(7, 2, 7)).equals(Hotbox.Haze.NONE), "the haze is outside the room too");
            hit(context, new BlockPos(7, 2, 7), ModItems.WOODEN_PIPE, ModStrains.INDICA);
        }).thenExecuteAfter(BREATHED, () -> {
            context.assertTrue(at(context, new BlockPos(7, 2, 7)).equals(Hotbox.Haze.NONE), "smoke hung in the open");
            context.assertTrue(Math.abs(at(context, INSIDE).hits() - 4.0F) < 0.01F, "a hit outside counted inside");
        }).thenSucceed();
    }

    /** What is a wall to smoke and what is a way out, and how much air is a room. */
    public static void aWayOutOpensARoom(GameTestHelper context) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockPos window = new BlockPos(1, 3, 3);
        BlockPos hatch = new BlockPos(3, 5, 3);
        room(context, new BlockPos(1, 1, 1), 5, stone);
        context.assertTrue(closed(context), "a stone room is not closed");
        context.assertValueEqual(RoomAir.around(context.getLevel(), context.absolutePos(INSIDE), 200).air().size(), 27,
                "the air of a room three blocks each way");
        context.assertTrue(RoomAir.around(context.getLevel(), context.absolutePos(INSIDE), 27).closed()
                && !RoomAir.around(context.getLevel(), context.absolutePos(INSIDE), 26).closed(),
                "a room is not closed up to just the air it is allowed");
        context.assertValueEqual(Hotbox.MOST_AIR, 200, "the most air in a closed room");

        BlockState pane = Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true);
        BlockState lid = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM);
        BlockState slab = Blocks.OAK_SLAB.defaultBlockState();
        check(context, window, pane, true, "a glass-pane window");
        check(context, window, Blocks.OAK_LEAVES.defaultBlockState(), true, "leaves");
        check(context, window, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 0), true, "water");
        check(context, window, Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true), false, "iron bars");
        check(context, window, slab, false, "a slab in a wall");
        check(context, window, Blocks.AIR.defaultBlockState(), false, "a hole");
        context.setBlock(window, stone);
        check(context, hatch, lid, true, "a closed trapdoor");
        check(context, hatch, lid.setValue(TrapDoorBlock.OPEN, true), false, "an open trapdoor");
        check(context, hatch, slab, true, "a bottom slab in the ceiling");
        check(context, hatch, slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP), true, "a top slab in the ceiling");
        context.setBlock(hatch, stone);
        for (Direction way : Direction.Plane.HORIZONTAL) {
            // The doorway leads north. A door hung across it closes it shut; one hung sideways in it, standing open.
            boolean across = way.getAxis() == Direction.Axis.Z;
            door(context, way, false);
            context.assertValueEqual(closed(context), across, "a room closed, its shut door facing " + way);
            door(context, way, true);
            context.assertValueEqual(closed(context), !across, "a room closed, its open door facing " + way);
        }
        door(context, Direction.NORTH, false);

        // A carpet closes the floor under it, not the block it lies in.
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                context.setBlock(new BlockPos(x, 2, z), Blocks.CARPET.white());
            }
        }
        context.assertTrue(closed(context) && RoomAir.around(context.getLevel(), context.absolutePos(INSIDE), 200).air().size() >= 27,
                "a carpeted room lost its lowest air");
        context.succeed();
    }

    /** A hazy room stays so with its door shut, and is clear within three and a half seconds of opening it. */
    public static void anOpenDoorClearsTheHaze(GameTestHelper context) {
        room(context, new BlockPos(1, 1, 1), 5, Blocks.STONE.defaultBlockState());
        door(context, Direction.NORTH, false);
        Players.Watched watched = bystander(context, INSIDE);
        fill(context, INSIDE, ModStrains.INDICA);
        context.startSequence().thenExecuteAfter(BREATHED, () -> {
            context.assertTrue(at(context, INSIDE).hazy(), "four hits behind a closed door: " + at(context, INSIDE));
            watched.sent();
        }).thenExecuteAfter(100, () -> {
            context.assertTrue(at(context, INSIDE).hits() > 3.99F, "a closed room lost smoke: " + at(context, INSIDE));
            context.assertTrue(!clouds(watched).isEmpty(), "no cloud of haze was drawn in a hazy room");
            door(context, Direction.NORTH, true);
        }).thenExecuteAfter(Hotbox.STEP + 2, () -> watched.sent()
        ).thenExecuteAfter(70 - HazeOption.LIFE, () -> {
            // The last clouds were sent before the door was seen open, and live LIFE ticks: seventy in all.
            context.assertTrue(clouds(watched).isEmpty(), "haze was still drawn with the door open");
            door(context, Direction.NORTH, false);
            context.assertTrue(at(context, INSIDE).hits() < 0.01F, "the door shut again on " + at(context, INSIDE));
        }).thenSucceed();
        // A breath left alone hangs whole for three minutes and is gone after one more.
        context.assertTrue(Hotbox.whole(3 * 60 * 20) == 1.0F && Math.abs(Hotbox.whole(3 * 60 * 20 + 600) - 0.5F) < 0.001F
                && Hotbox.whole(4 * 60 * 20) == 0.0F, "how a breath thins by itself");
    }

    /** Two strains in one room give clouds of the one's colour and of the other's, never of a colour between. */
    public static void eachPuffKeepsItsColour(GameTestHelper context) {
        room(context, new BlockPos(1, 1, 1), 5, Blocks.STONE.defaultBlockState());
        ServerLevel world = context.getLevel();
        Players.Watched watched = bystander(context, INSIDE);
        for (int i = 0; i < 2; i++) {
            hit(context, INSIDE, ModItems.WOODEN_PIPE, ModStrains.INDICA);
            hit(context, INSIDE, ModItems.WOODEN_PIPE, BRED_CBD);
        }
        Set<Integer> expected = Set.of(Breath.of(world.registryAccess(), load(world, ModStrains.INDICA), false).colour(),
                Breath.of(world.registryAccess(), load(world, BRED_CBD), false).colour());
        context.assertValueEqual(expected.size(), 2, "test setup: the colours of the two strains");
        context.startSequence().thenExecuteAfter(300, () -> {
            Set<Integer> seen = new HashSet<>();
            BlockPos origin = context.absolutePos(new BlockPos(2, 2, 2));
            for (Sent sent : clouds(watched)) {
                seen.add(sent.colour());
                BlockPos off = sent.at().subtract(origin);
                context.assertTrue(off.getX() >= 0 && off.getX() < 3 && off.getY() >= 0 && off.getY() < 3
                        && off.getZ() >= 0 && off.getZ() < 3, "a cloud hangs in a wall or outside, at " + off);
            }
            context.assertValueEqual(seen, expected, "the colours of the haze of two strains");
        }).thenSucceed();

        // A cloud comes through the wire and a command as it was, on either side of where it was sent.
        HazeOption option = new HazeOption(List.of(new HazeOption.Cloud(-3, 2, 199, 0xF5D547), new HazeOption.Cloud(0, -1, -64, 0)));
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
        HazeOption.STREAM_CODEC.encode(wire, option);
        context.assertValueEqual(HazeOption.STREAM_CODEC.decode(wire), option, "a haze read off the wire");
    }

    /**
     * Two strains no code ever heard of, alike but for their chemotype: whoever stays in the smoke of the one with THC
     * gets Hunger and Slowness after fifty seconds and not before; in the other's, nothing.
     */
    public static void aBredStrainsSmokeGoesByItsThc(GameTestHelper context) {
        BlockPos left = new BlockPos(1, 2, 1);
        BlockPos right = new BlockPos(5, 2, 1);
        room(context, new BlockPos(0, 1, 0), 4, Blocks.STONE.defaultBlockState());
        room(context, new BlockPos(4, 1, 0), 4, Blocks.STONE.defaultBlockState());
        context.assertValueEqual(Hotbox.EXPOSURE, 50 * 20, "the ticks in the haze before it is felt");
        ServerPlayer inThc = bystander(context, left).player();
        ServerPlayer inCbd = bystander(context, right).player();
        fill(context, left, BRED_THC);
        fill(context, right, BRED_CBD);
        ServerLevel world = context.getLevel();
        context.assertValueEqual(Breath.of(world.registryAccess(), load(world, BRED_THC), false).thc(), 1.0F, "the THC in a THC strain's breath");
        context.assertValueEqual(Breath.of(world.registryAccess(), load(world, ModStrains.BELDIA), false).thc(), 0.5F, "the THC in a balanced strain's");
        context.startSequence().thenExecuteAfter(BREATHED, () -> {
            context.assertTrue(at(context, left).hazy() && at(context, left).thc() > 0.99F, "the THC room: " + at(context, left));
            context.assertTrue(at(context, right).hazy() && at(context, right).thc() == 0.0F, "the CBD room: " + at(context, right));
        }).thenExecuteAfter(Hotbox.EXPOSURE - BREATHED, () -> {
            context.assertTrue(inThc.getActiveEffects().isEmpty(), "high before fifty seconds in the haze: " + inThc.getActiveEffects());
        }).thenExecuteAfter(BREATHED + Hotbox.STEP, () -> {
            passive(context, inThc, "a bystander in a THC strain's smoke");
            context.assertTrue(inCbd.getActiveEffects().isEmpty(), "a CBD strain's smoke gave " + inCbd.getActiveEffects());
        }).thenSucceed();
    }

    /**
     * Nobody who already wears the effects of what they smoked gets anything from the room, and their time in it does
     * not count; a potion of something else, or milk after the hit, makes a bystander like any other.
     */
    public static void aPassiveHighLeavesTheHighAlone(GameTestHelper context) {
        room(context, new BlockPos(1, 1, 1), 5, Blocks.STONE.defaultBlockState());
        List<ServerPlayer> smokers = fill(context, INSIDE, BRED_THC);
        ServerPlayer sober = smokers.removeLast();
        sober.removeAllEffects();
        ServerPlayer potion = bystander(context, INSIDE).player();
        potion.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 60 * 20));
        // Test players' effects do not run down, so this is the whole of each smoker's high.
        int high = smokers.getFirst().getEffect(MobEffects.HUNGER).getDuration();
        context.assertTrue(high > BREATHED, "test setup: a pipe's high lasts " + high);
        context.startSequence().thenExecuteAfter(Hotbox.EXPOSURE + 2 * BREATHED, () -> {
            passive(context, sober, "a smoker who drank milk");
            passive(context, potion, "a bystander with a potion of Speed");
            for (ServerPlayer smoker : smokers) {
                context.assertTrue(smoker.getActiveEffects().stream().noneMatch(MobEffectInstance::isAmbient)
                        && !smoker.hasEffect(MobEffects.SLOWNESS), "a smoker already high got " + smoker.getActiveEffects());
            }
        }).thenSucceed();
    }

    /** One time in five, one of the THC strains' own good effects, at level I for ten seconds; never a CBD strain's. */
    public static void aPassiveHighIsRarelyGood(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Breath thc = Breath.of(world.registryAccess(), load(world, BRED_THC), false);
        Breath cbd = Breath.of(world.registryAccess(), load(world, ModStrains.CHERRY_WINE), false);
        context.assertValueEqual(thc.good(), List.<Holder<MobEffect>>of(MobEffects.RESISTANCE), "the good effects in a breath");
        RandomSource random = RandomSource.create(420L);
        int given = 0;
        int rolls = 20_000;
        for (int i = 0; i < rolls; i++) {
            Optional<MobEffectInstance> good = Hotbox.good(List.of(cbd, thc, cbd), random);
            if (good.isPresent()) {
                given++;
                MobEffectInstance effect = good.get();
                context.assertTrue(effect.is(MobEffects.RESISTANCE) && effect.getAmplifier() == 0 && effect.getDuration() == 200,
                        "a passive high's good effect is " + effect);
            }
        }
        context.assertTrue(Math.abs(given / (double) rolls - 0.2) < 0.01, given + " good effects in " + rolls + ", not one in five");
        context.assertTrue(Hotbox.good(List.of(cbd), RandomSource.create(1L)).isEmpty()
                && Hotbox.good(List.of(cbd), RandomSource.create(5L)).isEmpty(), "a CBD strain's smoke gave something good");
        context.succeed();
    }

    /** With a fan running in it a room never turns hazy, and one switched on clears a room that was. */
    public static void aRunningFanKeepsARoomClear(GameTestHelper context) {
        room(context, new BlockPos(1, 1, 1), 5, Blocks.STONE.defaultBlockState());
        BlockPos fan = new BlockPos(2, 2, 2);
        GrowClimateGameTest.fan(context, fan, Direction.EAST, AttachFace.FLOOR, false);
        fill(context, INSIDE, ModStrains.INDICA);
        context.startSequence().thenExecuteAfter(BREATHED, () -> {
            context.assertTrue(at(context, INSIDE).hazy(), "a still fan stopped the haze: " + at(context, INSIDE));
            context.setBlock(fan.below(), Blocks.REDSTONE_BLOCK);
        }).thenExecuteAfter(Hotbox.VENT + Hotbox.STEP + 2, () -> {
            context.assertTrue(at(context, INSIDE).hits() < 0.01F, "a running fan left " + at(context, INSIDE));
            fill(context, INSIDE, ModStrains.INDICA);
        }).thenExecuteAfter(BREATHED, () -> {
            context.assertTrue(at(context, INSIDE).hits() < 0.01F, "smoke hung beside a running fan: " + at(context, INSIDE));
        }).thenSucceed();
    }

    /** Smoke is carried where a plant would be blown on, and as far as the lane's edge or the wall across it. */
    public static void smokeDriftsDownAFansLane(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        GrowClimate.Fan lane = GrowClimate.of(world.registryAccess()).fan();
        BlockPos at = new BlockPos(2, 4, 3);
        GrowClimateGameTest.fan(context, at, Direction.EAST, AttachFace.FLOOR, true);
        BlockPos wall = new BlockPos(7, 4, 4);
        context.setBlock(wall, Blocks.STONE);
        BlockPos fan = context.absolutePos(at);
        int blown = 0;
        for (int x = -1; x <= lane.ahead() + 1; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 4; z++) {
                    BlockPos pos = fan.offset(x, y, z);
                    if (!world.getBlockState(pos).isAir()) {
                        continue;
                    }
                    double ahead = FanWind.ahead(world, fan, Direction.EAST, lane, Vec3.atCenterOf(pos));
                    context.assertValueEqual(ahead > 0.0, Climate.ventilated(world, pos), "smoke blown on at " + x + ", " + y + ", " + z);
                    if (ahead > 0.0) {
                        blown++;
                        boolean walled = y == 0 && z == 1;
                        double edge = walled ? wall.getX() - at.getX() - 0.5 : lane.ahead() + 0.5;
                        context.assertTrue(Math.abs(ahead - (edge - x)) < 1.0E-6, "the wind left at " + x + ", " + y + ", " + z + ": " + ahead);
                    }
                }
            }
        }
        context.assertTrue(blown > lane.ahead() * lane.side(), "only " + blown + " blocks of wind were looked at");
        context.succeed();
    }

    /** Each switch takes away its own part: the haze, or only what it does. */
    public static void theHotboxSwitchesTurnItOff(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        room(context, new BlockPos(1, 1, 1), 5, Blocks.STONE.defaultBlockState());
        BlockPos mouth = context.absolutePos(INSIDE);
        Breath breath = Breath.of(world.registryAccess(), load(world, ModStrains.INDICA), false);
        context.assertTrue(EffectPolicy.passiveHigh(), "the passive high is off by default");
        ConfigGameTest.withConfig("{ \"world\": { \"hotbox\": false } }", () -> {
            Hotbox.breathe(world, mouth, breath);
            context.assertTrue(Hotbox.at(world, mouth).hits() == 0.0F, "smoke hung with world.hotbox off");
        });
        for (String off : List.of("passiveHigh", "debuffs", "enabled")) {
            ConfigGameTest.withConfig("{ \"effects\": { \"" + off + "\": false } }", () -> {
                context.assertFalse(EffectPolicy.passiveHigh(), "a passive high with effects." + off + " off");
                Hotbox.breathe(world, mouth, breath);
            });
        }
        context.assertTrue(Math.abs(Hotbox.at(world, mouth).hits() - 3.0F) < 0.01F,
                "the haze went with its effects: " + Hotbox.at(world, mouth));
        // A breath may be less than a hit: sixteen quarters fill the room four hits do.
        Breath quarter = Breath.of(world.registryAccess(), load(world, ModStrains.INDICA), false, 0.25F);
        for (int i = 0; i < 4; i++) {
            context.assertFalse(Hotbox.at(world, mouth).hazy(), "hazy after three hits and " + i + " quarters");
            Hotbox.breathe(world, mouth, quarter);
        }
        context.assertTrue(Hotbox.at(world, mouth).hazy(), "not hazy after three hits and four quarters");
        // And a room holds only so much: the oldest smoke makes way.
        for (int i = 0; i < 20; i++) {
            Hotbox.breathe(world, mouth, breath);
        }
        context.assertTrue(Math.abs(Hotbox.at(world, mouth).hits() - Hotbox.MOST) < 0.26F, "more hangs in a room than it holds: " + Hotbox.at(world, mouth));
        context.succeed();
    }

    // --- Rooms ------------------------------------------------------------------------------------------------

    /** A box {@code size} blocks each way of {@code wall}, hollow, from {@code corner}. */
    private static void room(GameTestHelper context, BlockPos corner, int size, BlockState wall) {
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                for (int z = 0; z < size; z++) {
                    boolean inside = x > 0 && x < size - 1 && y > 0 && y < size - 1 && z > 0 && z < size - 1;
                    context.setBlock(corner.offset(x, y, z), inside ? Blocks.AIR.defaultBlockState() : wall);
                }
            }
        }
    }

    private static void door(GameTestHelper context, Direction facing, boolean open) {
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.OPEN, open);
        ServerLevel world = context.getLevel();
        BlockPos at = context.absolutePos(DOORWAY);
        world.setBlock(at, door, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        world.setBlock(at.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static boolean closed(GameTestHelper context) {
        return RoomAir.around(context.getLevel(), context.absolutePos(INSIDE), Hotbox.MOST_AIR).closed();
    }

    private static void check(GameTestHelper context, BlockPos pos, BlockState state, boolean closes, String what) {
        // Set as it is, joined to nothing by the game: the state says how it stands.
        context.getLevel().setBlock(context.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        context.assertValueEqual(closed(context), closes, "a stone room closed, with " + what + " in it");
    }

    private static Hotbox.Haze at(GameTestHelper context, BlockPos pos) {
        return Hotbox.at(context.getLevel(), context.absolutePos(pos));
    }

    // --- Players ----------------------------------------------------------------------------------------------

    private static Players.Watched bystander(GameTestHelper context, BlockPos at) {
        Players.Watched watched = Players.watched(context);
        watched.player().setPos(Vec3.atBottomCenterOf(context.absolutePos(at)));
        return watched;
    }

    private static SmokeContents load(ServerLevel world, ResourceKey<Strain> strain) {
        return SmokeContents.of(strain(world, strain), 1);
    }

    private static Holder<Strain> strain(ServerLevel world, ResourceKey<Strain> key) {
        Registry<Strain> loaded = world.registryAccess().lookupOrThrow(Strain.REGISTRY_KEY);
        if (!key.identifier().getNamespace().equals(HempdustryGameTests.NAMESPACE)) {
            return loaded.getOrThrow(key);
        }
        if (loaded.containsKey(key)) {
            throw new IllegalStateException(key.identifier() + " is in the test world, so it is no strain the mod never heard of");
        }
        String file = "/data/" + HempdustryGameTests.NAMESPACE + "/bred_strain/" + key.identifier().getPath() + ".json";
        try (InputStream in = HotboxGameTest.class.getResourceAsStream(file)) {
            return Holder.direct(Strain.CODEC.parse(JsonOps.INSTANCE,
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))).getOrThrow());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A new player's one hit of a bowl of one bud, which never greens anyone out. */
    private static ServerPlayer hit(GameTestHelper context, BlockPos at, Item device, ResourceKey<Strain> strain) {
        ServerPlayer smoker = bystander(context, at).player();
        ItemStack stack = new ItemStack(device);
        stack.set(ModComponents.SMOKE_CONTENTS, load(context.getLevel(), strain));
        stack.set(ModComponents.CHARGES, 2);
        smoker.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Players.smoke(smoker, InteractionHand.MAIN_HAND);
        // The player is saved when the test server stops, and a strain the world does not hold cannot be.
        smoker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return smoker;
    }

    /** Four hits, each another player's. */
    private static List<ServerPlayer> fill(GameTestHelper context, BlockPos at, ResourceKey<Strain> strain) {
        List<ServerPlayer> smokers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            smokers.add(hit(context, at, ModItems.WOODEN_PIPE, strain));
        }
        return smokers;
    }

    private static void passive(GameTestHelper context, ServerPlayer player, String who) {
        for (Holder<MobEffect> cost : List.of(MobEffects.HUNGER, MobEffects.SLOWNESS)) {
            MobEffectInstance effect = player.getEffect(cost);
            context.assertTrue(effect != null && effect.getAmplifier() == 0 && effect.isAmbient()
                    && effect.getDuration() <= Hotbox.LINGERS, who + " has " + cost.getRegisteredName() + " as " + effect);
        }
    }

    private record Sent(BlockPos at, int colour) {
    }

    /** The clouds of haze sent to {@code watched} since its packets were last read. */
    private static List<Sent> clouds(Players.Watched watched) {
        List<Sent> out = new ArrayList<>();
        for (Packet<?> packet : watched.sent()) {
            if (packet instanceof ClientboundLevelParticlesPacket particles && particles.particle() instanceof HazeOption haze) {
                BlockPos from = BlockPos.containing(particles.x(), particles.y(), particles.z());
                haze.clouds().forEach(cloud -> out.add(new Sent(from.offset(cloud.x(), cloud.y(), cloud.z()), cloud.colour())));
            }
        }
        return out;
    }
}

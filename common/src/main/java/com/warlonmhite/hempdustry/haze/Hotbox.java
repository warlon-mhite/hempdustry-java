package com.warlonmhite.hempdustry.haze;

import com.warlonmhite.hempdustry.config.EffectPolicy;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.platform.Services;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The hotbox: smoke breathed out in a closed room hangs in it, in the colours of what was smoked, and whoever stays
 * in it ends up with a passive high. Mood, and nothing for those already high: what a player smoked or ate comes
 * first, and the haze adds nothing to it while it lasts.
 *
 * <ul>
 *   <li><b>Closed</b> is counted in air ({@link RoomAir}): at most {@link #MOST_AIR} blocks of it.</li>
 *   <li><b>Hazy</b> is {@link #HAZY} hits still hanging, each {@link Breath} by its weight; less than that shows, thinner,
 *       and does nothing. A hazy room stays so until half of it is gone.</li>
 *   <li><b>It clears</b> in about three seconds once the room is open or a Grow Fan runs in it, and by itself
 *       {@link #HOLD} ticks after the last hit, thinning over {@link #THIN} more.</li>
 *   <li><b>The passive high</b> comes from THC alone ({@link Breath#thc}): after {@link #EXPOSURE} ticks in the haze in
 *       all, Hunger and Slowness for as long as it is breathed, and one chance in {@link #GOOD_ONE_IN} each such
 *       stretch of one good effect of something in the air. Smoke without THC colours a room and no more.</li>
 * </ul>
 *
 * <p>What hangs is kept as single breaths, each where it was let out, and sorted into rooms anew on every step: a
 * door opened between two rooms makes them one, and a door closed leaves each side what was breathed there. Nothing
 * of it is saved: a room is clear when the world is loaded again.
 *
 * <p>The cost follows the smoke: no breath hanging, no work at all; else, twice a second, one count of at most
 * {@link #MOST_AIR} blocks for each smoky room, and one small particle packet to the players near it.
 */
public final class Hotbox {
    /** The most air a closed room holds, in blocks: seven by seven, four high. */
    public static final int MOST_AIR = 200;
    /** The hits that make a room hazy. */
    public static final float HAZY = 4.0F;
    /** What a hazy room thins to before it is hazy no more. */
    public static final float CLEAR = HAZY / 2.0F;
    /** The most that hangs in one room, in hits; the oldest makes way. */
    public static final float MOST = HAZY * 2.0F;
    /** How long a breath hangs whole, in ticks, and how long it then takes to thin to nothing. */
    public static final int HOLD = 3 * 60 * 20;
    public static final int THIN = 60 * 20;
    /** How long a breath takes to leave a room that is open, or that a fan is clearing; its last clouds go after it. */
    public static final int VENT = 20;
    /** The ticks between two looks at the rooms. */
    public static final int STEP = 10;
    /** The ticks in the haze, in all, before it is felt: an hour in a sealed room, at twenty minutes a day. */
    public static final int EXPOSURE = 50 * 20;
    /** One chance in this many, each {@link #EXPOSURE}, of a good effect, and how long it lasts. */
    public static final int GOOD_ONE_IN = 5;
    public static final int GOOD_TICKS = 10 * 20;
    /** How long the passive high lasts once out of the haze, in ticks, and when it is renewed inside. */
    public static final int LINGERS = 5 * 20;
    private static final int RENEWED_UNDER = LINGERS / 2;
    /** How long time spent in the haze counts after leaving it: as long as a breath can hang. */
    public static final int REMEMBERED = HOLD + THIN;
    /** Clouds in the air for each block of it, in a room just hazy. */
    private static final float CLOUDS = 1.1F;

    /** One breath, hanging at the block it was let out in. */
    private static final class Hanging {
        private final Breath breath;
        private BlockPos at;
        private int age;
        /** What a door or a fan has left of it, from 1 to 0. */
        private float left = 1.0F;
        /** Whether the room it hangs in was hazy at the last look. */
        private boolean hazy;

        private Hanging(Breath breath, BlockPos at) {
            this.breath = breath;
            this.at = at;
        }

        private float weight() {
            return breath.weight() * left * whole(age);
        }
    }

    /** A closed room with smoke in it, as the last look found it. */
    private record Room(RoomAir air, List<Hanging> smoke) {
    }

    /** A player's time in the haze so far, and when they were last in it. */
    private static final class Exposed {
        private double ticks;
        private long last;
    }

    /** What a player's own hits and edibles gave them, and the game time the last of it ends. */
    private record High(Set<Holder<MobEffect>> effects, long until) {
    }

    /**
     * What hangs in the air at a point, for whoever asks.
     *
     * @param hits  how many hits hang there, thinned ones by what is left of them
     * @param hazy  whether that is enough to be felt
     * @param thc   how fast it is felt, from 0 (no THC in it) to 1
     */
    public record Haze(float hits, boolean hazy, float thc) {
        public static final Haze NONE = new Haze(0.0F, false, 0.0F);
    }

    private static final Map<ServerLevel, List<Hanging>> SMOKE = new HashMap<>();
    private static final Map<UUID, Exposed> EXPOSED = new HashMap<>();
    private static final Map<UUID, High> HIGH = new HashMap<>();

    private Hotbox() {
    }

    /** Registers the tick and what forgets. Call once from mod init. */
    public static void init() {
        Services.EVENTS.onServerTickEnd(Hotbox::tick);
        // Nothing drains these while no server ticks, and they hold its levels and its players' ids.
        Services.EVENTS.onServerStopped(server -> {
            SMOKE.clear();
            EXPOSED.clear();
            HIGH.clear();
        });
        // A player who dies starts again with clean lungs; the End portal's return is no death.
        Services.EVENTS.onPlayerRespawn((player, alive) -> {
            if (!alive) {
                EXPOSED.remove(player.getUUID());
            }
        });
    }

    /**
     * Lets {@code breath} out at {@code mouth}. In a closed room it hangs there; anywhere else, or where a Grow Fan
     * runs, it is gone with the puff that shows it. Whose breath it is makes no difference: a player's, a mob's, or a
     * block's.
     */
    public static void breathe(ServerLevel world, BlockPos mouth, Breath breath) {
        if (!HempdustryConfig.get().world().hotbox() || breath.weight() <= 0.0F) {
            return;
        }
        RoomAir room = RoomAir.around(world, mouth, MOST_AIR);
        if (!room.closed() || room.fanned()) {
            return;
        }
        List<Hanging> smoke = SMOKE.computeIfAbsent(world, level -> new ArrayList<>());
        smoke.add(new Hanging(breath, mouth.immutable()));
        // Oldest first, as they were added, until what hangs in this room is no more than it holds.
        List<Hanging> here = smoke.stream().filter(hanging -> room.air().contains(hanging.at.asLong())).toList();
        float over = hits(here) - MOST;
        for (Hanging oldest : here) {
            if (over <= 0.0F) {
                break;
            }
            over -= oldest.weight();
            smoke.remove(oldest);
        }
    }

    /**
     * Notes that {@code player} was just given {@code effects} by something they smoked or ate themselves. While they
     * wear any of them the haze does nothing to them, and the time they had spent in it is forgotten.
     */
    public static void high(Player player, List<MobEffectInstance> effects) {
        if (effects.isEmpty() || !(player instanceof ServerPlayer)) {
            return;
        }
        long now = player.level().getGameTime();
        High before = HIGH.get(player.getUUID());
        Set<Holder<MobEffect>> given = new HashSet<>();
        long until = now;
        if (before != null && before.until() > now) {
            given.addAll(before.effects());
            until = before.until();
        }
        for (MobEffectInstance effect : effects) {
            given.add(effect.getEffect());
            until = Math.max(until, now + effect.getDuration());
        }
        HIGH.put(player.getUUID(), new High(given, until));
        EXPOSED.remove(player.getUUID());
    }

    /**
     * Whether {@code player} still wears something of their own high. Asked of the effects themselves, so milk ends it;
     * one that is ambient is a beacon's, or the haze's own.
     */
    private static boolean high(ServerPlayer player, long now) {
        High high = HIGH.get(player.getUUID());
        if (high == null || high.until() <= now) {
            return false;
        }
        for (Holder<MobEffect> given : high.effects()) {
            MobEffectInstance worn = player.getEffect(given);
            if (worn != null && !worn.isAmbient()) {
                return true;
            }
        }
        return false;
    }

    /** What hangs in the air at {@code pos}; {@link Haze#NONE} in an open room. */
    public static Haze at(ServerLevel world, BlockPos pos) {
        List<Hanging> smoke = SMOKE.getOrDefault(world, List.of());
        if (smoke.isEmpty()) {
            return Haze.NONE;
        }
        RoomAir room = RoomAir.around(world, pos, MOST_AIR);
        if (!room.closed()) {
            return Haze.NONE;
        }
        List<Hanging> here = smoke.stream().filter(hanging -> room.air().contains(hanging.at.asLong())).toList();
        return new Haze(hits(here), hazy(here), thc(here));
    }

    /** How much of a breath is left {@code age} ticks after it was let out, in a room left closed. */
    public static float whole(int age) {
        return Math.clamp(1.0F - (age - HOLD) / (float) THIN, 0.0F, 1.0F);
    }

    private static float hits(List<Hanging> smoke) {
        float hits = 0.0F;
        for (Hanging hanging : smoke) {
            hits += hanging.weight();
        }
        return hits;
    }

    private static boolean hazy(List<Hanging> smoke) {
        float hits = hits(smoke);
        // A hair under, or four quarters of a hit fall short of one in floats.
        return hits >= HAZY - 1.0E-3F || hits >= CLEAR && smoke.stream().anyMatch(hanging -> hanging.hazy);
    }

    /**
     * How fast the THC in {@code smoke} is felt: all of it at {@link #HAZY} hits of a THC-dominant strain. What has
     * none neither adds to it nor takes from it: CBD never cancels THC.
     */
    private static float thc(List<Hanging> smoke) {
        float thc = 0.0F;
        for (Hanging hanging : smoke) {
            thc += hanging.weight() * hanging.breath.thc();
        }
        return Math.min(1.0F, thc / HAZY);
    }

    private static void tick(MinecraftServer server) {
        if (!server.tickRateManager().runsNormally() || server.getTickCount() % STEP != 0) {
            return;
        }
        if (!SMOKE.isEmpty()) {
            List.copyOf(SMOKE.entrySet()).forEach(level -> step(level.getKey(), level.getValue()));
            SMOKE.values().removeIf(List::isEmpty);
        }
        if (!EXPOSED.isEmpty() || !HIGH.isEmpty()) {
            long now = server.overworld().getGameTime();
            EXPOSED.values().removeIf(exposed -> now - exposed.last > REMEMBERED);
            HIGH.values().removeIf(high -> high.until() <= now);
        }
    }

    private static void step(ServerLevel world, List<Hanging> smoke) {
        if (!HempdustryConfig.get().world().hotbox()) {
            smoke.clear();
            return;
        }
        smoke.forEach(hanging -> hanging.age += STEP);
        for (Room room : rooms(world, smoke)) {
            boolean clearing = !room.air().closed() || room.air().fanned();
            if (clearing) {
                room.smoke().forEach(hanging -> hanging.left -= STEP / (float) VENT);
            }
            boolean hazy = hazy(room.smoke());
            room.smoke().forEach(hanging -> hanging.hazy = hazy);
            if (!clearing) {
                draw(world, room);
                if (hazy) {
                    expose(world, room);
                }
            }
        }
        smoke.removeIf(hanging -> hanging.weight() <= 0.0F);
    }

    /** {@code smoke} sorted into the rooms it hangs in; what has no air left to hang in is taken out of it. */
    private static List<Room> rooms(ServerLevel world, List<Hanging> smoke) {
        List<Room> rooms = new ArrayList<>();
        List<Hanging> rest = new ArrayList<>(smoke);
        while (!rest.isEmpty()) {
            Hanging first = rest.getFirst();
            if (!RoomAir.holdsAir(world, first.at)) {
                // A block was put where it hung (or its land is no longer loaded): it goes to the air beside it.
                BlockPos beside = beside(world, first.at);
                if (beside == null) {
                    rest.removeFirst();
                    smoke.remove(first);
                    continue;
                }
                first.at = beside;
            }
            RoomAir air = RoomAir.around(world, first.at, MOST_AIR);
            List<Hanging> here = new ArrayList<>();
            rest.removeIf(hanging -> air.air().contains(hanging.at.asLong()) && here.add(hanging));
            rooms.add(new Room(air, here));
        }
        return rooms;
    }

    private static @Nullable BlockPos beside(ServerLevel world, BlockPos pos) {
        for (Direction way : Direction.values()) {
            BlockPos beside = pos.relative(way);
            if (RoomAir.holdsAir(world, beside)) {
                return beside;
            }
        }
        return null;
    }

    /** Hangs the next stretch's clouds: more the more smoke there is, each of one of the breaths, by its weight. */
    private static void draw(ServerLevel world, Room room) {
        if (world.players().isEmpty()) {
            return;
        }
        RandomSource random = world.getRandom();
        long[] air = room.air().air().toLongArray();
        float hits = hits(room.smoke());
        float wanted = air.length * CLOUDS * Math.min(1.5F, hits / HAZY) * STEP / HazeOption.LIFE;
        int count = Math.min(HazeOption.MOST, Mth.floor(wanted + random.nextFloat()));
        if (count == 0) {
            return;
        }
        BlockPos from = BlockPos.of(air[random.nextInt(air.length)]);
        List<HazeOption.Cloud> clouds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            BlockPos at = BlockPos.of(air[random.nextInt(air.length)]).subtract(from);
            clouds.add(new HazeOption.Cloud(at.getX(), at.getY(), at.getZ(), pick(room.smoke(), hits, random).colour()));
        }
        world.sendParticles(new HazeOption(clouds), from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5,
                1, 0.0, 0.0, 0.0, 0.0);
    }

    /** One of the breaths in {@code smoke}, by weight, out of {@code total}. */
    private static Breath pick(List<Hanging> smoke, float total, RandomSource random) {
        float roll = random.nextFloat() * total;
        for (Hanging hanging : smoke) {
            roll -= hanging.weight();
            if (roll < 0.0F) {
                return hanging.breath;
            }
        }
        return smoke.getLast().breath;
    }

    /** One step in the haze for every player breathing it who is not high already. */
    private static void expose(ServerLevel world, Room room) {
        float thc = thc(room.smoke());
        if (thc <= 0.0F || !EffectPolicy.passiveHigh()) {
            return;
        }
        long now = world.getGameTime();
        for (ServerPlayer player : world.players()) {
            if (!player.isAlive() || player.isSpectator()
                    || !room.air().air().contains(BlockPos.containing(player.getEyePosition()).asLong())
                    || high(player, now)) {
                continue;
            }
            Exposed exposed = EXPOSED.computeIfAbsent(player.getUUID(), id -> new Exposed());
            int before = (int) (exposed.ticks / EXPOSURE);
            exposed.ticks += STEP * thc;
            exposed.last = now;
            if (exposed.ticks < EXPOSURE) {
                continue;
            }
            renew(player, MobEffects.HUNGER);
            renew(player, MobEffects.SLOWNESS);
            if ((int) (exposed.ticks / EXPOSURE) > before) {
                good(room.smoke().stream().filter(hanging -> hanging.weight() > 0.0F).map(hanging -> hanging.breath)
                        .toList(), world.getRandom()).ifPresent(effect ->
                        EffectPolicy.filter(List.of(effect)).forEach(player::addEffect));
            }
        }
    }

    /** {@code cost} at level I for a few seconds more, unless the player has it already, as strong and as long. */
    private static void renew(ServerPlayer player, Holder<MobEffect> cost) {
        MobEffectInstance worn = player.getEffect(cost);
        if (worn == null || worn.getAmplifier() == 0 && worn.endsWithin(RENEWED_UNDER)) {
            EffectPolicy.filterKeepingDuration(List.of(new MobEffectInstance(cost, LINGERS, 0, true, true)))
                    .forEach(player::addEffect);
        }
    }

    /**
     * The small chance of something good: one time in {@link #GOOD_ONE_IN}, one helpful effect of one of the
     * {@code breaths} with THC in it, at level I for {@link #GOOD_TICKS}.
     */
    public static Optional<MobEffectInstance> good(List<Breath> breaths, RandomSource random) {
        List<Breath> giving = breaths.stream().filter(breath -> breath.thc() > 0.0F && !breath.good().isEmpty()).toList();
        if (giving.isEmpty() || random.nextInt(GOOD_ONE_IN) != 0) {
            return Optional.empty();
        }
        List<Holder<MobEffect>> good = giving.get(random.nextInt(giving.size())).good();
        return Optional.of(new MobEffectInstance(good.get(random.nextInt(good.size())), GOOD_TICKS, 0, true, true));
    }
}

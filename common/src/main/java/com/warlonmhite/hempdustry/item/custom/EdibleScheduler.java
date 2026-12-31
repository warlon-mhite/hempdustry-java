package com.warlonmhite.hempdustry.item.custom;

import com.warlonmhite.hempdustry.util.Codecs;
import com.mojang.serialization.DataResult;
import net.minecraft.nbt.CompoundTag;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.advancement.ModCriteria;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import java.util.ArrayList;
import java.util.List;
import com.google.common.collect.ImmutableList;
import com.github.bsideup.jabel.Desugar;

/**
 * Applies an edible's effects late, and in sequence. Where {@link SmokeScheduler} waits 38 ticks for
 * one particle puff, this one holds a whole staggered bundle for anywhere from 45 seconds to nearly
 * five minutes -- a Rough onset of up to 4:20, and the 30-second ramp after it.
 *
 * <h2>The doses wait on the player, and are saved with them</h2>
 *
 * What is still to land is a list of {@link Pending} doses attached to the player
 * ({@code hempdustry:pending_edibles}), and written into the player's save with everything else. So
 * an edible eaten just before a logout lands after the login, and a dedicated server's restart voids
 * nothing. Over a wait this long a logout is ordinary, and until 2.1 it lost the edible. The clock
 * stops while the player is away, as a status effect's does.
 *
 * <p>A status effect was the other way to hold the clock, but a player carries one instance of each
 * effect: a second edible eaten during the first one's wait would replace it or hide behind it, where
 * here both land, as they always have. Milk and a totem, which clear every effect, do not touch an
 * edible still on its way down either.
 *
 * <p><b>Dying drops what you have eaten.</b> The attachment is not copied to the player who respawns
 * after a death; it is copied through the End portal's return, which is not one. A nether trip keeps
 * it too: it is the same player, wherever they are.
 */
public final class EdibleScheduler {
    private EdibleScheduler() {
    }

    /**
     * One effect waiting to land, and how many ticks it has left. {@code onset} marks the edible's
     * first effect, the moment it kicks in, and {@code cbdDominant} whether that edible had more CBD
     * than THC in it. Both are written only when true, so a save from before them reads as it did.
     */
    @Desugar
    public record Pending(int ticksLeft, MobEffectInstance effect, boolean onset, boolean cbdDominant) {
        public static final Codec<Pending> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codecs.POSITIVE_INT.fieldOf("ticks_left").forGetter(Pending::ticksLeft),
                EFFECT_CODEC.fieldOf("effect").forGetter(Pending::effect),
                Codec.BOOL.optionalFieldOf("onset", false).forGetter(Pending::onset),
                Codec.BOOL.optionalFieldOf("cbd_dominant", false).forGetter(Pending::cbdDominant)
        ).apply(instance, Pending::new));

        public Pending(int ticksLeft, MobEffectInstance effect) {
            this(ticksLeft, effect, false, false);
        }
    }

    /**
     * An effect as 1.20.1 saves one on a mob ({@code MobEffectInstance#save}), which has no codec of its
     * own there. An effect a world no longer knows fails to read, and the list drops it.
     */
    private static final Codec<MobEffectInstance> EFFECT_CODEC = CompoundTag.CODEC.comapFlatMap(
            tag -> {
                MobEffectInstance effect = MobEffectInstance.load(tag);
                return effect != null ? DataResult.success(effect) : DataResult.error("Unknown effect in " + tag);
            },
            effect -> effect.save(new CompoundTag()));

    /**
     * Where the pending list is saved on the player, under this id and in {@link #PENDING_CODEC}'s
     * shape. Each loader keeps it with its own player data, and moves it the way {@code PlayerData}
     * says.
     */
    public static final ResourceLocation PENDING_ID = new ResourceLocation(Hempdustry.MOD_ID, "pending_edibles");
    public static final Codec<List<Pending>> PENDING_CODEC = Pending.CODEC.listOf();

    /** Registers the tick pump. Call once from mod init. */
    public static void init() {
        Services.EVENTS.onServerTickEnd(EdibleScheduler::tick);
    }

    /** Applies {@code effect} to {@code player} in {@code delayTicks} ticks. */
    public static void schedule(Player player, int delayTicks, MobEffectInstance effect) {
        schedule(player, delayTicks, effect, false, false);
    }

    /**
     * As above; {@code onset} marks the edible's first effect, which fires the "kicks in" trigger as
     * it lands, and {@code cbdDominant} says what kind of edible it was.
     */
    public static void schedule(Player player, int delayTicks, MobEffectInstance effect, boolean onset,
                                boolean cbdDominant) {
        List<Pending> waiting = new ArrayList<>(Services.PLAYER_DATA.pendingEdibles(player));
        waiting.add(new Pending(Math.max(1, delayTicks), new MobEffectInstance(effect), onset, onset && cbdDominant));
        Services.PLAYER_DATA.setPendingEdibles(player, ImmutableList.copyOf(waiting));
    }

    /** What {@code player} still has on its way, oldest first. */
    public static List<Pending> pending(Player player) {
        return Services.PLAYER_DATA.pendingEdibles(player);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<Pending> waiting = Services.PLAYER_DATA.pendingEdibles(player);
            // A player lying dead waits for the respawn screen, which drops the list; nothing lands on a corpse.
            if (waiting.isEmpty() || !player.isAlive()) {
                continue;
            }
            List<Pending> still = new ArrayList<>(waiting.size());
            for (Pending pending : waiting) {
                if (pending.ticksLeft() > 1) {
                    still.add(new Pending(pending.ticksLeft() - 1, pending.effect(), pending.onset(),
                            pending.cbdDominant()));
                } else {
                    player.addEffect(new MobEffectInstance(pending.effect()));
                    if (pending.onset()) {
                        ModCriteria.EDIBLE_KICKS_IN.trigger(player, pending.cbdDominant());
                    }
                }
            }
            Services.PLAYER_DATA.setPendingEdibles(player, ImmutableList.copyOf(still));
        }
    }
}

package com.warlonmhite.hempdustry.entity.ai;

import com.warlonmhite.hempdustry.config.ModGameRules;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Walks a creeper to a Stash Jar a hand has just opened, and keeps it there while the jar smells; and the same to
 * any other storage a hand has just taken buds out of (a chest, a barrel, a shulker box: {@link StashSmell}), which
 * smells as an opened jar does, with no puff to show it. "The jar" below is either.
 *
 * <h2>The hemp wander, for a jar, with fewer brakes</h2>
 *
 * {@link SeekHempCropGoal} hides a creeper in a field now and then, and is built so a player can never point
 * at it. This one is the opposite on purpose: the smell lasts only {@link StashSmell#OPEN_TICKS} after a
 * player opened the jar, and the puff told them they let it out, so the creeper is meant to come:
 *
 * <ul>
 *   <li>every creeper in reach cares, not half;</li>
 *   <li>it checks every second ({@link #CHECK_TICKS}), not one glance in twelve seconds: a stack draws a
 *       creeper within seconds, a lone bud about one creeper in three over the two minutes
 *       ({@link StashSmell#noticeOpenedStash});</li>
 *   <li>no limit on how many come to one jar;</li>
 *   <li>it stays by the jar until the smell fades, then is an ordinary creeper again, with no rest;</li>
 *   <li>any height in reach, wherever it finds a path: a cellar jar draws creepers up out of the caves.</li>
 * </ul>
 *
 * <p>No open-sky rule: the creeper walks toward the jar as far as it can find a path and waits there, at the
 * door or under the window. It asks for a new path only once the last one is walked, and while each new one ends
 * nearer the jar; once one does not, it waits {@link #WAIT_TICKS} before asking again, so a jar behind a wall
 * costs a path every few seconds, not one a tick.
 *
 * <h2>What is kept</h2>
 *
 * Priority 5, beside vanilla's wandering ({@code WaterAvoidingRandomStrollGoal} at 5 in {@code Creeper#registerGoals}),
 * so a creeper with a target always attacks it first: the attack goal ({@code MeleeAttackGoal}, 4 there) takes the
 * movement from this one. It attacks only a player it sees, as ever. It walks at its
 * wandering pace and does not turn to stare at the jar. Under {@code world.creepersSeekHemp}, read at each
 * check, and only for a mob of {@code #hempdustry:drawn_to_stash} (vanilla's creeper by default), asked at each
 * check too.
 *
 * <p>Nothing is saved: the smell is the stash's, in memory, and a chunk reloaded is a stash shut again.
 */
public class SeekStashJarGoal extends Goal {

    /** {@code WaterAvoidingRandomStrollGoal}'s speed on a creeper, 0.8 in {@code Creeper#registerGoals}: it comes at its wandering pace. */
    private static final double SPEED = 0.8;
    /** A creeper asks whether it smells an opened jar once a second. */
    public static final int CHECK_TICKS = 20;
    /** Within this many blocks of the jar across, and {@link #BY_THE_JAR_UP} up or down, it stands; further, it walks back. */
    private static final double BY_THE_JAR = 2.5;
    /** A jar on a shelf or a table is still the jar it stands by. */
    private static final double BY_THE_JAR_UP = 3.0;
    /** How often a walking creeper looks whether its path is walked, in this goal's ticks: a far jar is out of one path's reach. */
    private static final int REPATH_TICKS = 10;
    /** How long a creeper whose last path came no nearer waits before it asks again: the door may open. */
    private static final int WAIT_TICKS = 100;

    private final PathfinderMob mob;
    private @Nullable BlockPos jar;
    private long nextCheck;
    private int repathIn;
    /** How far across from the jar the last path ended, squared; a new path must end nearer to be walked. */
    private double closest;

    public SeekStashJarGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /**
     * Once a second, any opened jar in reach may draw it, at odds that grow with the buds inside
     * ({@link StashSmell#noticeOpenedStash}). A creeper with a target never gets here.
     */
    @Override
    public boolean canUse() {
        if (!ModGameRules.Switch.MOBS_DRAWN_TO_HEMP.on(mob.level) || !StashSmell.drawnToStash(mob) || mob.getControllingPassenger() != null
                || mob.getTarget() != null) {
            return false;
        }
        long now = mob.level.getGameTime();
        if (now < nextCheck) {
            return false;
        }
        nextCheck = now + CHECK_TICKS;
        jar = StashSmell.noticeOpenedStash(mob);
        return jar != null;
    }

    /** While the jar still smells, and only while; a target found on the way ends it. */
    @Override
    public boolean canContinueToUse() {
        return jar != null && ModGameRules.Switch.MOBS_DRAWN_TO_HEMP.on(mob.level) && StashSmell.drawnToStash(mob)
                && mob.getControllingPassenger() == null && mob.getTarget() == null && StashSmell.smellsOpen(mob.level, jar);
    }

    @Override
    public void start() {
        repathIn = 0;
        closest = Double.MAX_VALUE;
    }

    @Override
    public void tick() {
        if (jar == null) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(jar);
        if (across(mob.getX(), mob.getZ(), at) <= BY_THE_JAR * BY_THE_JAR && Math.abs(mob.getY() - at.y) <= BY_THE_JAR_UP) {
            mob.getNavigation().stop();
            return;
        }
        if (--repathIn > 0) {
            return;
        }
        repathIn = REPATH_TICKS;
        if (!mob.getNavigation().isDone()) {
            return;
        }
        // As far as a path goes: a jar behind a wall is waited for at the wall.
        Path path = mob.getNavigation().createPath(jar, 1);
        Node end = path == null ? null : path.getEndNode();
        double reach = end == null ? Double.MAX_VALUE : across(end.x + 0.5, end.z + 0.5, at);
        if (reach < closest - 1.0) {
            closest = reach;
            mob.getNavigation().moveTo(path, SPEED);
        } else {
            // No nearer than the last: wait, then ask afresh.
            repathIn = WAIT_TICKS;
            closest = Double.MAX_VALUE;
        }
    }

    /** The distance across, squared, from {@code x}, {@code z} to {@code at}. */
    private static double across(double x, double z, Vec3 at) {
        double dx = x - at.x;
        double dz = z - at.z;
        return dx * dx + dz * dz;
    }

    @Override
    public void stop() {
        jar = null;
        mob.getNavigation().stop();
    }

    /** The jar this creeper is drawn to, or null. */
    public @Nullable BlockPos jar() {
        return jar;
    }

    /** Lets the next {@link #canUse} check at once, for a test that does not wait a second per check. */
    public void checkNow() {
        nextCheck = 0L;
    }
}

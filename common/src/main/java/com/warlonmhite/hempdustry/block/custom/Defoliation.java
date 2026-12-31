package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;
import com.google.common.collect.ImmutableSet;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.network.chat.TranslatableComponent;
import com.warlonmhite.hempdustry.util.BlockFlags;

/**
 * Leaf-cutting (defoliation) shared by every hemp crop.
 *
 * <p>A growing plant can be sheared at two points in its life. Each cut hands over a
 * {@code hemp_leaf} on the spot and flips a flag that the crop's loot table reads at harvest,
 * shifting that plant's payout towards buds and away from leaves. Ignoring the mechanic entirely
 * is a valid way to play — the plant still matures, it just finishes leaf-heavy instead of
 * bud-heavy. This mirrors real defoliation, where fan leaves are stripped mid-cycle to open the
 * bud sites to light; cannabis is one of only three known plants with no light-saturation point,
 * so "more light on the flowers" pays off for it more than it would for most crops.
 *
 * <table>
 *   <tr><th>age</th><th>window</th><th>flag</th></tr>
 *   <tr><td>0–2</td><td>too young — a seedling with no canopy to take</td><td>—</td></tr>
 *   <tr><td>3</td><td>late vegetative trim — the last age the plant is one block tall</td><td>{@link #TRIMMED_EARLY}</td></tr>
 *   <tr><td>4–5</td><td>early flowering trim — after the stretch into two blocks</td><td>{@link #TRIMMED_LATE}</td></tr>
 *   <tr><td>6–7</td><td><b>ripe — rub it for resin.</b> One sugar leaf, always, and a pinch of charas at the plant's resin's odds (1 in {@value #CHARAS_CHANCE_ONE_IN} for an average plant), once per plant</td><td>{@link #RUBBED}</td></tr>
 * </table>
 *
 * <p><b>Every window takes exactly one leaf, and every one of those leaves comes off the harvest.</b>
 * The crop's loot table subtracts one leaf per flag set — both trims and the rub — so a plant yields
 * the same number of leaves however it was worked; only <em>when</em> the player holds them changes.
 * Only the two trims move the buds. A leaf handed over here without its flag reaching the loot table
 * is a free leaf per plant, which is why the flag is set before the drop and both happen server-side
 * in one call.
 *
 * <p><b>The two windows are split on the moment the plant becomes two blocks tall</b>
 * ({@code DOUBLE_BLOCK_AGE} = 4), which is the only cue either crop gives without new models: trim it
 * once while it is still short, once after it has shot up. That is also where real practice puts the
 * two cuts — late veg, just before the flip, and early flower once the stretch is over — and cannabis
 * really does roughly double in height in the first fortnight of flowering, which is exactly what the
 * second block is. Growers stop stripping fan leaves well before harvest, so ages 6–7 take no
 * <em>trim</em>.
 *
 * <p><b>Ages 6–7 are the rub window instead</b> (added 2026-09-09; they were dead before that).
 * Shearing a ripe plant snips one <b>sugar leaf</b> — the small, resin-caked leaf tucked into the
 * bud — and the resin that gums up the blades is the charas. The trade calls that <em>scissor
 * hash</em>, the trimmer's perk, and it is only worth doing once the plant is <em>full</em> of
 * resin. The leaf is certain, the resin is a roll (changed 2026-09-14: until then a rub took no leaf,
 * which meant shears that took resin off a plant without cutting anything, and three rubs in four
 * that spent durability for nothing). See {@link #CHARAS_CHANCE_ONE_IN}, which carries the whole
 * argument.
 *
 * <p><b>Windows moved 2026-08-22</b>, from 4–5 / 6. The old split had all of its cuts inside the
 * two-block phase (so neither window had a visible boundary), made the late window half as wide as
 * the early one (so a two-cut harvest was much rarer than the payout table implies), and put the last
 * cut one single growth tick before maturity with no signal that it had lapsed.
 *
 * <p><b>Separate booleans rather than one counter.</b> The windows are sequential, but a plant sits
 * at one age for many random ticks and a player may well meet a plant that is already past the
 * early window. A counter would either double-count a lingering age or lock out the late cut when
 * the early one was missed; independent flags have neither problem — and the rub, which takes a
 * leaf but moves no buds, could never have shared a counter with the two that do.
 *
 * <p><b>The flags are canonical on the LOWER segment only</b>, exactly like {@code AGE}. Anything
 * that writes a crop's state has to carry them across — see {@link #carryOver} and its two callers:
 * each crop's {@code setAge}, and the bee mixin. <b>All three flags, every time.</b>
 */
public final class Defoliation {
    public static final BooleanProperty TRIMMED_EARLY = BooleanProperty.create("trimmed_early");
    public static final BooleanProperty TRIMMED_LATE = BooleanProperty.create("trimmed_late");

    /** First age at which the early/vegetative trim is accepted. */
    public static final int EARLY_MIN_AGE = 3;
    /** Last age at which the early/vegetative trim is accepted. */
    public static final int EARLY_MAX_AGE = 3;
    /** First age at which the late/flowering trim is accepted. */
    public static final int LATE_MIN_AGE = 4;
    /** Last age at which the late/flowering trim is accepted. */
    public static final int LATE_MAX_AGE = 5;

    /**
     * Whether this plant has already been rubbed for resin. Ripe plants only, once each.
     *
     * <p><b>It must be stamped false in {@link #unworked}</b>, exactly like the two trim flags and
     * for exactly the same reason: {@code BooleanProperty}'s value set is
     * {@code ImmutableSet.of(true, false)}, so a boolean left out of {@code registerDefaultState}
     * defaults to <b>true</b>. Left unset, every hemp plant would be born already rubbed and charas
     * would simply never drop — with nothing on screen to say why.
     */
    public static final BooleanProperty RUBBED = BooleanProperty.create("rubbed");

    /** First age at which a plant is ripe enough to rub. */
    public static final int RUB_MIN_AGE = 6;
    /** Last age at which a plant can be rubbed — maturity. */
    public static final int RUB_MAX_AGE = 7;

    /**
     * Odds, as 1-in-N, that a rub yields {@link ModItems#CHARAS}.
     *
     * <p><b>One rub per plant, at ages {@value #RUB_MIN_AGE}–{@value #RUB_MAX_AGE}</b>, so ~4 plants
     * per pinch and around thirty-six for nine — deliberately 20× dearer than hashish. Unlimited
     * rubbing would be a different mechanic entirely: one pair of shears is 238 uses, so a single
     * ripe plant would pay out about thirty charas and the scarcity would be gone.
     *
     * <p><b>Why ripe, and not while trimming</b> (moved 2026-09-09). Resin lives in the trichomes
     * and those are on the flowers, so a plant is only worth rubbing once it is <em>full</em> of it;
     * fan leaves at ages 3–5 are the least resinous material at the least resinous moment. Ages 6–7
     * were also the one dead window in the plant's life — defoliation deliberately stops before
     * harvest — so this fills it rather than crowding anything.
     *
     * <p><b>The plant survives, and that is the mechanic rather than a concession.</b> Real charas
     * is rubbed off <em>living, flowering</em> plants by hand, in the field, day after day; the
     * plant is not harvested. So this is the one material in the mod that comes from looking after a
     * plant instead of killing one — a different verb from everything else, and it deepens
     * defoliation instead of adding a system beside it.
     *
     * <p><b>It is a right-click and not a harvest drop, and that is load-bearing.</b> The scarcity
     * has to be <em>structural</em> rather than tuned: a rub needs a right-click on one specific
     * block state, so there is no hopper for it and there never will be. A drop on breaking a ripe
     * plant would instead be trivially automated by any of the block breakers a kitchen-sink pack
     * ships — and Slow Falling is vanilla's "do not sleep for three nights" effect, so farmable
     * charas would collapse the rarity match the whole signature rests on. The Sifting Box is only
     * <em>not</em> automated yet; this cannot be, ever.
     *
     * <p>The realism and the mechanic agree exactly here, which is rare — hand-rubbed charas is
     * eight or nine grams for a day's labour <em>precisely because</em> it cannot be mechanised.
     *
     * <p>A side effect worth knowing: a plant boxed in with no headroom is capped below
     * {@code DOUBLE_BLOCK_AGE} and so can be trimmed early but <b>never rubbed</b>. That is correct
     * — it never flowers.
     */
    public static final int CHARAS_CHANCE_ONE_IN = 4;

    /**
     * The rub's odds on a plant that grew under any light but the sun ({@link GrowLight#artificial}).
     * Charas is a field craft, rubbed off plants growing in the open; this is flavour and a trade,
     * not a claim that lamps make weaker resin — the evidence on UV and potency is mixed. A stressed
     * plant rubs at these odds too, whatever stressed it: it has less resin to give.
     */
    public static final int CHARAS_CHANCE_ONE_IN_UNDER_LIGHTS = 8;

    /**
     * The Nether plants' odds, Warped Kush's and Crimson Weed's: a plant grown beside lava carries
     * more of the resin that is, first of all, the plant's own protection against radiation and heat.
     * Neither keeps a light record, so the lamp rate never applies to them.
     */
    public static final int CHARAS_CHANCE_ONE_IN_WARPED = 2;

    /**
     * The rub's odds on a plant with no record to read (one from before records, or no resin step), as 1-in-N: a
     * Nether plant's, else the sun's or the lamps'. A plant with a record rubs by its resin ({@link #charasChance}).
     */
    public static int charasOneIn(BlockState lowerState) {
        if (lowerState.getBlock() instanceof WarpedKushCropBlock || lowerState.getBlock() instanceof CrimsonWeedCropBlock) {
            return CHARAS_CHANCE_ONE_IN_WARPED;
        }
        return lowerState.getValue(GrowLight.PROPERTY).artificial() ? CHARAS_CHANCE_ONE_IN_UNDER_LIGHTS : CHARAS_CHANCE_ONE_IN;
    }

    /**
     * The chance that rubbing the plant whose root is {@code lowerState} at {@code lowerPos} pays a charas. A plant
     * that keeps a record rubs by its resin step and its strain's texture ({@link Resins#rubChance}): 1 in 8 for
     * a very low plant to 1 in 2 for a very rich sticky one, halved for a plant that grew under any light but the
     * sun or was stressed, as before. One with no record rubs at {@link #charasOneIn}.
     */
    public static float charasChance(Level world, BlockPos lowerPos, BlockState lowerState) {
        ResinStep step = PlantRecordBlockEntity.resinAt(world, lowerPos).orElse(null);
        if (step == null) {
            return 1.0F / charasOneIn(lowerState);
        }
        float chance = Resins.rubChance(Genetics.of(DataRegistries.of(world)), step,
                PlantRecordBlockEntity.textureOf(world, lowerState));
        boolean lamps = lowerState.hasProperty(GrowLight.PROPERTY) && lowerState.getValue(GrowLight.PROPERTY).artificial();
        return lamps ? chance / 2.0F : chance;
    }

    private Defoliation() {
    }

    /**
     * Stamps <b>every boolean this class owns</b> to {@code false} — both trim flags and
     * {@link #RUBBED}. Every crop carrying them has to run its default state through this in its
     * constructor, and <b>any boolean added here later must be added to this method in the same
     * commit</b>.
     *
     * <p>Renamed from {@code untrimmed} on 2026-09-09, when {@link #RUBBED} joined: the old name
     * invited the reading that a non-trim flag did not belong here, which is the one mistake that
     * silently re-arms the trap below.
     *
     * <p><b>This is not redundant.</b> A block's default state is {@code states.get(0)} — the first
     * entry of the cartesian product of its properties, which takes each property's <i>first</i>
     * value. {@code BooleanProperty}'s value set is built as {@code ImmutableSet.of(true, false)},
     * so a boolean property left out of {@code registerDefaultState} defaults to <b>true</b>, not false.
     * Left unset, every hemp crop would be planted already fully trimmed <em>and</em> already
     * rubbed: both trim windows spent, the two-cut harvest payout handed over for free, and charas
     * never dropping at all. This is why vanilla always spells out {@code .with(WATERLOGGED, false)}
     * and friends rather than relying on the default.
     */
    public static BlockState unworked(BlockState state) {
        state = state.setValue(TRIMMED_EARLY, false).setValue(TRIMMED_LATE, false).setValue(RUBBED, false)
                .setValue(GrowLight.PROPERTY, GrowLight.NATURAL);
        // Ender Haze is a worked plant with no mildew record: it has its own crop class, not the two
        // that carry one.
        return state.hasProperty(Mildew.PROPERTY) ? state.setValue(Mildew.PROPERTY, Mildew.CLEAN) : state;
    }

    /**
     * {@code state} without the flags its age could not have earned: a trim before its window opens, or a rub
     * before the plant is ripe. Only another mod's replanting leaves such a flag, by setting the age alone back
     * and keeping the rest (a right-click harvest does). On the new plant it would move the harvest with no cut
     * made, and take off it a leaf that was never handed over; a kept rub would also refuse the new plant's.
     * A flag the age could have earned stays, as {@code /setblock} writes it.
     *
     * <p>Set back to a seedling, it is a new plant: it carries none of the old one's powdery mildew or sulfur
     * either, as a plant broken and planted again would not. Kept, a mildewed field under a click harvest would
     * never be rid of it, and every harvest of it would be Mids.
     */
    public static BlockState onlyEarned(BlockState state, int age) {
        BlockState earned = state.setValue(TRIMMED_EARLY, state.getValue(TRIMMED_EARLY) && age >= EARLY_MIN_AGE)
                .setValue(TRIMMED_LATE, state.getValue(TRIMMED_LATE) && age >= LATE_MIN_AGE)
                .setValue(RUBBED, state.getValue(RUBBED) && age >= RUB_MIN_AGE);
        return age == 0 && earned.hasProperty(Mildew.PROPERTY) ? earned.setValue(Mildew.PROPERTY, Mildew.CLEAN) : earned;
    }

    /**
     * Copies the trim flags from {@code from} onto {@code to}, when both states actually carry
     * them. States that don't (vanilla wheat, or one of our own upper segments) come back untouched,
     * which is what makes this safe to call from the bee mixin on any crop in the game.
     *
     * <p>This exists because several things rebuild a crop's state from
     * {@code defaultBlockState()} rather than mutating the state in place — most importantly
     * {@link net.minecraft.world.level.block.CropBlock#getStateForAge(int)}, which is what a pollinating bee writes
     * through. Without this the flags would silently reset to {@code false} and the player's work
     * would vanish with no feedback.
     */
    public static BlockState carryOver(BlockState from, BlockState to) {
        if (!from.hasProperty(TRIMMED_EARLY) || !to.hasProperty(TRIMMED_EARLY)) {
            return to;
        }
        BlockState carried = to.setValue(TRIMMED_EARLY, from.getValue(TRIMMED_EARLY))
                .setValue(TRIMMED_LATE, from.getValue(TRIMMED_LATE))
                .setValue(RUBBED, from.getValue(RUBBED))
                .setValue(GrowLight.PROPERTY, from.getValue(GrowLight.PROPERTY));
        return from.hasProperty(Mildew.PROPERTY) && to.hasProperty(Mildew.PROPERTY)
                ? carried.setValue(Mildew.PROPERTY, from.getValue(Mildew.PROPERTY)) : carried;
    }

    /**
     * How many of the two trims this plant has had — 0, 1 or 2. The rub is deliberately not counted:
     * it takes a leaf but moves no buds. Read by {@code HarvestHempCriterion}.
     */
    public static int cutCount(BlockState lowerState) {
        return (lowerState.getValue(TRIMMED_EARLY) ? 1 : 0) + (lowerState.getValue(TRIMMED_LATE) ? 1 : 0);
    }

    /**
     * Handles a right-click on a hemp crop, having already resolved the plant down to its LOWER
     * segment. Returns {@code null} when nothing happens — not shears, wrong age, or this plant's
     * window has already been spent — leaving the caller to fall through to the default block
     * interaction.
     *
     * <p><b>Three windows live here, not two</b>, and this is the only place any of them is
     * evaluated. All three cut one leaf; ages 6–7 also roll for resin. Keeping the rub in this function
     * rather than beside it is what stops the shears check, the age arithmetic, the spent-window
     * guard, the durability cost and the two-sided sound being written twice — and both crops
     * already call exactly this one entry point.
     *
     * <p>Deliberately <b>not</b> Fortune-scaled: Fortune can't be applied to shears in vanilla, so
     * scaling this drop by it would be balancing against an enchantment the player can't get.
     * Fortune still applies to the crop's own harvest, which is broken with a hoe. The same goes
     * for the {@link #CHARAS_CHANCE_ONE_IN} roll.
     */
    @Nullable
    public static ItemInteractionResult tryCut(Level world, BlockPos lowerPos, BlockState lowerState,
                                          int age, ItemStack stack, @Nullable Player player,
                                          @Nullable InteractionHand hand) {
        // A tag rather than Items.SHEARS, so a modded pair of shears works too: #hempdustry:shears
        // holds vanilla's and every convention's (#c:tools/shear, #c:shears, #forge:shears).
        if (!stack.getItem().is(ModTags.Items.SHEARS)) {
            return null;
        }

        // Three windows, one flag each, and the flag is what closes the window. Which window an age
        // falls in decides both what comes off the plant and whether it is certain.
        BooleanProperty window;
        boolean rub;
        if (age >= EARLY_MIN_AGE && age <= EARLY_MAX_AGE) {
            window = TRIMMED_EARLY;
            rub = false;
        } else if (age >= LATE_MIN_AGE && age <= LATE_MAX_AGE) {
            window = TRIMMED_LATE;
            rub = false;
        } else if (age >= RUB_MIN_AGE && age <= RUB_MAX_AGE) {
            window = RUBBED;
            rub = true;
        } else {
            if (age < EARLY_MIN_AGE) {
                refuse(world, player, "hempdustry.trim.too_young");
            }
            return null;
        }
        if (lowerState.getValue(window)) {
            refuse(world, player, rub ? "hempdustry.trim.already_rubbed" : "hempdustry.trim.already");
            return null;
        }

        if (!world.isClientSide) {
            // The flag first, then the leaf. The flag is what the loot table reads to take this leaf
            // back off the harvest, so the leaf is only ever handed over together with it.
            world.setBlock(lowerPos, lowerState.setValue(window, true), BlockFlags.UPDATE_CLIENTS);
            // A trim of a mildewed plant takes the diseased leaves away: the mildew goes, the cut
            // still counts as the window's trim, and no leaf is handed over -- the harvest still takes
            // its leaf back for the flag, so the sick leaf is lost, as it is in a real grow room.
            boolean cure = !rub && lowerState.hasProperty(Mildew.PROPERTY)
                    && lowerState.getValue(Mildew.PROPERTY) == Mildew.MILDEWED;
            if (cure) {
                Mildew.write(world, lowerPos, Mildew.CLEAN);
            }
            // A Grow Lamp plant has leaf to spare: a TRIM of one hands over a second leaf, which the
            // harvest does not take back. Read off the plant's record, never off the lamp.
            GrowLight light = lowerState.getValue(GrowLight.PROPERTY);
            int leaves = cure ? 0 : !rub && light == GrowLight.GROW_LAMP ? 2 : 1;
            // What comes off the plant is the plant's chemotype.
            Chemotype chemotype = Chemotypes.ofPlant(lowerState.getBlock(), DataRegistries.of(world));
            if (leaves > 0) {
                ItemStack leaf = Chemotypes.stamp(new ItemStack(ModItems.HEMP_LEAF, leaves), chemotype);
                // And of a high or extra-high plant, it is marked: asked of the plant's record.
                if (Bands.marksLeaf(PlantRecordBlockEntity.bandAt(world, lowerPos))) {
                    Bands.stamp(leaf, PotencyBand.HIGH);
                }
                Block.popResource(world, lowerPos, leaf);
            }
            if (rub) {
                // The age is untouched, and the charas is a roll on top of the leaf.
                //
                // THE ROLL AND THE SOUND THAT REPORTS IT ARE BOTH SERVER-SIDE, and they have to be.
                // A rub that yields nothing still costs a durability point and still closes the
                // window, so it must sound different from one that pays out or the player is
                // guessing -- but the outcome is a server roll, and `world.getRandom()` on a client
                // is a DIFFERENT generator. Rolling on both sides to get an immediate sound (which
                // this did at first) means the client picks its own answer and plays the wrong noise
                // about a third of the time, on an integrated server as readily as a dedicated one.
                //
                // So it is emitted from the server with a null "except" player, which costs the
                // actor about a tick of latency and is exactly what SiftingBoxBlock does for the same
                // success-or-not distinction (COMPOSTER_FILL vs COMPOSTER_FILL_SUCCESS), and what
                // vanilla's composter does before it. Honey is the mod's resin sound -- a hashish
                // bar is cut to it too -- so "that noise means resin" is one thing to learn.
                // A plant with no cannabinoids has no resin to rub off: the roll is still taken, and never pays.
                // The plant's resin sets the odds (charasChance); one draw, whatever they are.
                boolean gotCharas = world.getRandom().nextFloat() < charasChance(world, lowerPos, lowerState)
                        && chemotype != Chemotype.CANNABINOID_FREE;
                if (gotCharas) {
                    Block.popResource(world, lowerPos, Chemotypes.stamp(new ItemStack(ModItems.CHARAS), chemotype));
                }
                world.playSound(null, lowerPos,
                        gotCharas ? SoundEvents.HONEY_BLOCK_BREAK
                                : SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                        SoundSource.BLOCKS, gotCharas ? 0.8F : 1.0F,
                        (gotCharas ? 0.7F : 0.6F) + world.getRandom().nextFloat() * 0.2F);
            }
            if (player != null) {
                stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
            } else if (world instanceof ServerLevel server && stack.hurt(1, server.getRandom(), null)) {
                // A dispenser's shears, worn as vanilla's dispenser wears them: no one to tell of the break.
                stack.setCount(0);
            }
        }

        // A TRIM's sound is unconditional, so it keeps the two-sided immediate pattern: passing the
        // player means their own client plays it on the frame they clicked instead of waiting for
        // the server to echo it back, and the server's broadcast excludes them. Every listener
        // hears exactly one, and the randomised pitch differing between the two sides is invisible
        // because only one of them ever reaches a given pair of ears.
        if (!rub) {
            world.playSound(player, lowerPos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.BLOCKS, 1.0F, 0.8F + world.getRandom().nextFloat() * 0.4F);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }

    /**
     * Says on the action bar why the shears did nothing. A plant's age is its model, so strictly
     * the world already answers; but the trim windows are the mechanic a player is least likely to
     * find by looking, and the refused click is the one moment they are testing it. Server side
     * only, or the line would arrive twice.
     */
    private static void refuse(Level world, @Nullable Player player, String key) {
        if (!world.isClientSide() && player != null) {
            player.displayClientMessage(new TranslatableComponent(key), true);
        }
    }

    /** A crop shears work on: where its record lives, for a block of it at {@code pos}. */
    public interface Trimmable {
        /** The root of the plant one of whose blocks is {@code state} at {@code pos}, if shears work on this plant at all. */
        @Nullable
        BlockPos trimRoot(Level world, BlockPos pos, BlockState state);
    }

    /**
     * Whether a dispenser holding shears would trim the plant at {@code pos}: one of ours that shears work on, in a
     * trim window it has not used. Never the rub at 6–7: rubbing the resin off is a hand's work.
     */
    public static boolean dispenserCanTrim(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof Trimmable plant)) {
            return false;
        }
        BlockPos root = plant.trimRoot(world, pos, state);
        if (root == null) {
            return false;
        }
        BlockState lower = world.getBlockState(root);
        int age = lower.getValue(BlockStateProperties.AGE_7);
        return age >= EARLY_MIN_AGE && age <= EARLY_MAX_AGE && !lower.getValue(TRIMMED_EARLY)
                || age >= LATE_MIN_AGE && age <= LATE_MAX_AGE && !lower.getValue(TRIMMED_LATE);
    }

    /**
     * A dispenser's shears on the plant at {@code pos}: the trim a player's would give, its leaf dropped in front of
     * the dispenser, the shears worn a point. So observers on a plant's age and a dispenser beside it are a care farm
     * with nothing but vanilla parts. Whether it trimmed.
     */
    public static boolean trimByDispenser(ServerLevel world, BlockPos pos, ItemStack shears) {
        if (!dispenserCanTrim(world, pos)) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        BlockPos root = ((Trimmable) state.getBlock()).trimRoot(world, pos, state);
        BlockState lower = world.getBlockState(root);
        return tryCut(world, root, lower, lower.getValue(BlockStateProperties.AGE_7), shears, null, null) != null;
    }
}

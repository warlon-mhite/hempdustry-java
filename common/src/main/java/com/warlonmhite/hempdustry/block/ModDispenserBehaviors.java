package com.warlonmhite.hempdustry.block;

import com.mojang.serialization.MapCodec;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.GrowPotBlock;
import com.warlonmhite.hempdustry.block.custom.HydroTrayBlock;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.util.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A dispenser pours milk into an Infuser in front of it, and keeps the empty bucket — and, below, fills
 * a Hydro Tray, waters a Grow Pot and trims hemp the same way.
 *
 * <p>This is the Infuser's milk automation. Milk used to go in through a slot a hopper could feed;
 * it is poured by hand now, and the vanilla way to automate "use this item on that block" is a
 * dispenser — it charges a respawn anchor with glowstone, fills bottles at a beehive, and scoops
 * fluid into buckets it then keeps. A comparator behind the tub reads 0 once a batch is collected,
 * so a dispenser can refill it on its own.
 *
 * <p><b>Tried first, and never in place of anything.</b> Since 26.4 what a dispenser does with an item is a list of
 * behaviours the item names in its {@code dispense_behavior} component, tried in order until one does not answer
 * {@code failure}. Ours go in front of whatever list the stack has ({@link #before}, called by
 * {@code DispenserBlockMixin}) and answer {@code failure} unless the block in front is one of ours, so the item's own
 * list, a data pack's or another mod's, does everything else as before. The component itself is left alone: it holds
 * one list, and naming ours there would undo any other mod's change to the same bucket.
 *
 * <p><b>Refusing keeps the bucket.</b> A full tub, or milk with no recipe to go into, answers
 * {@code stoppingFailure}: the dispenser's failure click, and the milk stays put — spitting it out in front of a
 * busy tub would be the worse outcome.
 */
public final class ModDispenserBehaviors {
    private static final Behavior POUR_INTO_INFUSER = (source, front, stack) -> {
        if (!(source.level().getBlockEntity(front) instanceof InfuserBlockEntity infuser)) {
            return DispenseBehavior.DispenseResult.failure();
        }
        ItemStack empty = InfuserBlockEntity.emptiedContainer(stack);
        return infuser.fill(stack, null)
                ? DispenseBehavior.consumeWithRemainder(source, stack, empty)
                : DispenseBehavior.DispenseResult.stoppingFailure();
    };

    /**
     * A dispenser fills a Hydro Tray in front of it and keeps the empty bucket — the tray's own
     * refill, automated the vanilla way, exactly as the Infuser's milk is above. Only a tray with room takes the
     * pour; in front of anything else the bucket places its water as it always did.
     */
    private static final Behavior FILL_HYDRO_TRAY = (source, front, stack) -> {
        Level world = source.level();
        BlockState state = world.getBlockState(front);
        if (!(state.getBlock() instanceof HydroTrayBlock) || state.getValue(HydroTrayBlock.LEVEL) >= HydroTrayBlock.MAX_LEVEL) {
            return DispenseBehavior.DispenseResult.failure();
        }
        return HydroTrayBlock.fill(world, front, state)
                ? DispenseBehavior.consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET))
                : DispenseBehavior.DispenseResult.stoppingFailure();
    };

    /**
     * A dispenser pours a water bottle into a Grow Pot in front of it and keeps the glass bottle — the
     * pot's drip line. It waters a wet pot too, exactly as a hand does, so a line that fires on a timer
     * overwaters. Anything else in front still gets vanilla's own bottle behaviour (mud).
     */
    private static final Behavior WATER_GROW_POT = (source, front, stack) -> {
        Level world = source.level();
        BlockState state = world.getBlockState(front);
        if (!GrowPotBlock.isWaterBottle(stack) || !GrowPotBlock.isPot(state)) {
            return DispenseBehavior.DispenseResult.failure();
        }
        GrowPotBlock.water(world, front, state, world.getRandom());
        return DispenseBehavior.consumeWithRemainder(source, stack, new ItemStack(Items.GLASS_BOTTLE));
    };

    /**
     * A trim, as a player's shears give it: the dispenser's click, and a shearing for the sculk to hear. Only a hemp
     * plant in a trim window it has not used is ours; everything else is sheared as before (vanilla's shears shear
     * sheep, harvest beehives and cut leashes).
     */
    private static final Behavior TRIM_HEMP = (source, front, stack) -> {
        if (!Defoliation.dispenserCanTrim(source.level(), front)) {
            return DispenseBehavior.DispenseResult.failure();
        }
        if (!Defoliation.trimByDispenser(source.level(), front, stack)) {
            return DispenseBehavior.DispenseResult.stoppingFailure();
        }
        source.level().gameEvent(null, GameEvent.SHEAR, front);
        return DispenseBehavior.DispenseResult.success(stack);
    };

    private ModDispenserBehaviors() {
    }

    /** What a dispenser tries with {@code stack}: ours for that item, then {@code own}, the list it would have tried. */
    public static List<DispenseBehavior> before(ItemStack stack, List<DispenseBehavior> own) {
        Behavior ours = of(stack);
        if (ours == null) {
            return own;
        }
        List<DispenseBehavior> behaviors = new ArrayList<>(own.size() + 1);
        behaviors.add(ours);
        behaviors.addAll(own);
        return behaviors;
    }

    private static Behavior of(ItemStack stack) {
        if (stack.is(ModTags.Items.MILK_BUCKETS)) {
            return POUR_INTO_INFUSER;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            return FILL_HYDRO_TRAY;
        }
        if (stack.is(Items.POTION)) {
            return WATER_GROW_POT;
        }
        return trimsWith(stack) ? TRIM_HEMP : null;
    }

    /**
     * Whether a dispenser holding {@code shears} trims hemp. A hand trims with anything in {@code #c:tools/shear}, so
     * another mod's shears do too — if a dispenser uses them at all: a pair it only throws out (the default list)
     * shears no sheep either, and is thrown out as before.
     */
    public static boolean trimsWith(ItemStack shears) {
        if (!shears.is(ModTags.Conventional.SHEAR_TOOLS)) {
            return false;
        }
        Holder<List<DispenseBehavior>> own = shears.get(DataComponents.DISPENSE_BEHAVIOR);
        return own != null && !own.is(DispenseBehaviorIds.DEFAULT);
    }

    /** One of ours, told the block in front of the dispenser. */
    @FunctionalInterface
    private interface Behavior extends DispenseBehavior {
        DispenseResult use(BlockSource source, BlockPos front, ItemStack stack);

        @Override
        default DispenseResult execute(BlockSource source, ItemStack stack) {
            return use(source, source.pos().relative(source.state().getValue(DispenserBlock.FACING)), stack);
        }

        /** Never registered and never written: these are only ever added to the list a dispenser is about to try. */
        @Override
        default MapCodec<? extends DispenseBehavior> codec() {
            throw new UnsupportedOperationException("a dispenser behaviour of the mod's, never written");
        }
    }
}

package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What pipes have paid toward the next level of a Hydro Tray or the bottle of a Grow Pot. The water itself is the
 * block's, in its state, where the plant and the model read it.
 *
 * <p>It is also what makes the two an end of a pipe: Forge 47 keeps a fluid handler on a block entity and nowhere else,
 * and Create's pumps look for one on Fabric too before they ask a block for its fluid storage. A tray or a pot from before it had one gets it the first time anything asks.
 */
public class GrowMediumBlockEntity extends BlockEntity implements PipeFill.Held {
    private final PipedPart part = new PipedPart();

    public GrowMediumBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GROW_MEDIUM, pos, state);
    }

    @Override
    public long held(WaterUnits units) {
        return part.in(units);
    }

    @Override
    public void hold(long amount, WaterUnits units) {
        if (part.set(amount, units)) {
            setChanged();
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        part.load(nbt);
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        part.save(nbt);
    }
}

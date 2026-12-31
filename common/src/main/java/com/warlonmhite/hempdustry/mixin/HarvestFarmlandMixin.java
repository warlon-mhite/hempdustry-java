package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.util.BlockFlags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A farmer sows the hemp it carries. It already reaps ripe hemp, as any crop, and on 1.16.5 plants only the four
 * seeds vanilla names in code, so a hemp field it worked was cut down and left bare. Asked where vanilla has found
 * empty farmland and is about to look for seeds: the first seed in the farmer's inventory is the one sown, as with
 * vanilla's own, and one of ours is sown here in vanilla's place.
 */
@Mixin(HarvestFarmland.class)
public abstract class HarvestFarmlandMixin {
    @Shadow
    private BlockPos aboveFarmlandPos;
    @Shadow
    private int timeWorkedSoFar;

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;J)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/Villager;hasFarmSeeds()Z"), cancellable = true)
    private void hempdustry$sowHemp(ServerLevel level, Villager farmer, long gameTime, CallbackInfo info) {
        SimpleContainer inventory = farmer.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            Item item = stack.getItem();
            if (item == Items.WHEAT_SEEDS || item == Items.POTATO || item == Items.CARROT || item == Items.BEETROOT_SEEDS) {
                return; // vanilla's to sow
            }
            if (stack.isEmpty() || !ModCrops.sownOnFarmland(item) || !(item instanceof BlockItem)) {
                continue;
            }
            level.setBlock(aboveFarmlandPos, ((BlockItem) item).getBlock().defaultBlockState(), BlockFlags.UPDATE_ALL);
            level.playSound(null, aboveFarmlandPos.getX(), aboveFarmlandPos.getY(), aboveFarmlandPos.getZ(),
                    SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.shrink(1);
            if (stack.isEmpty()) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
            timeWorkedSoFar++;
            info.cancel();
            return;
        }
    }
}

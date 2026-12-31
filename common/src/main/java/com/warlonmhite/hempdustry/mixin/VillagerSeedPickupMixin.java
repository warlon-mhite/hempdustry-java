package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.block.ModCrops;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A farmer picks up the hemp seeds it sows ({@code HarvestFarmlandMixin}), as it does vanilla's: 1.16.5 names the
 * items a villager wants in code, and has no tag for the seeds a farmer plants.
 */
@Mixin(Villager.class)
public abstract class VillagerSeedPickupMixin {

    @Inject(method = "wantsToPickUp", at = @At("RETURN"), cancellable = true)
    private void hempdustry$farmerTakesPlantableSeeds(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !ModCrops.sownOnFarmland(stack.getItem())) {
            return;
        }
        Villager villager = (Villager) (Object) this;
        cir.setReturnValue(villager.getVillagerData().getProfession() == VillagerProfession.FARMER
                && villager.getInventory().canAddItem(stack));
    }
}

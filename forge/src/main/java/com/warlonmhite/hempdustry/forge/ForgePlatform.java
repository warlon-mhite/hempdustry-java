package com.warlonmhite.hempdustry.forge;

import java.util.Optional;
import net.minecraft.world.item.crafting.Ingredient;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.EnderMan;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.forge.compat.CuriosSlots;
import com.warlonmhite.hempdustry.forge.compat.TravelersBackSlot;
import com.warlonmhite.hempdustry.platform.ModReader;
import com.warlonmhite.hempdustry.platform.Platform;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.IPlantable;

import java.nio.file.Path;
import java.util.function.Consumer;

public final class ForgePlatform implements Platform {
    /** Forge's own form of the stare test's disguise, which asks every mask, and its anger event. */
    @Override
    public boolean disguisedFrom(Player player, EnderMan enderman) {
        return ForgeHooks.shouldSuppressEnderManAnger(enderman, player, player.getInventory().armor.get(3));
    }

    @Override
    public boolean isModLoaded(String id) {
        return ModList.get().isLoaded(id);
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public String modVersion() {
        return ModList.get().getModContainerById(Hempdustry.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("0.0.0");
    }

    @Override
    public String loaderName() {
        return "forge";
    }

    @Override
    public float cropGrowthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
        return VanillaCrop.growthSpeed(crop, level, pos);
    }

    @Override
    public boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean roll) {
        return ForgeHooks.onCropsGrowPre(level, pos, state, roll);
    }

    @Override
    public void cropGrew(Level level, BlockPos pos, BlockState before) {
        ForgeHooks.onCropsGrowPost(level, pos, before);
    }

    /** Never made: a crop only for the right to call the protected growth odds, Forge's form of them. */
    private static final class VanillaCrop extends CropBlock {
        private VanillaCrop() {
            super(null);
        }

        static float growthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
            if (crop.getBlock() instanceof IPlantable) {
                return getGrowthSpeed(crop.getBlock(), level, pos);
            }
            return soilSum(level, pos);
        }

        /**
         * Forge's sum with no crowding, for a caller that hands over a block no crop can stand
         * beside to skip the halving (Industrial Hemp hands void air). Forge's own form casts the
         * block it is handed to {@link IPlantable} to ask each soil, so it is replayed here asking
         * as wheat: farmland takes any crop, and nothing else of the sum depends on the plant.
         */
        private static float soilSum(BlockGetter level, BlockPos pos) {
            IPlantable asked = (IPlantable) Blocks.WHEAT;
            BlockPos below = pos.below();
            float sum = 1.0F;
            for (int x = -1; x <= 1; ++x) {
                for (int z = -1; z <= 1; ++z) {
                    float soil = 0.0F;
                    BlockPos at = below.offset(x, 0, z);
                    BlockState floor = level.getBlockState(at);
                    if (floor.canSustainPlant(level, at, Direction.UP, asked)) {
                        soil = floor.isFertile(level, pos.offset(x, 0, z)) ? 3.0F : 1.0F;
                    }
                    sum += x != 0 || z != 0 ? soil / 4.0F : soil;
                }
            }
            return sum;
        }
    }

    @Override
    public Biome.ClimateSettings climateOf(Biome biome) {
        return biome.getModifiedClimateSettings();
    }

    @Override
    public int fluidTemperature(FluidState fluid) {
        return fluid.getFluidType().getTemperature();
    }

    @Override
    public boolean isOwnPack(String packId) {
        // Forge 47 names a mod's pack after the mod's file: the jar's name, or the source set's folder in a
        // development run.
        return ModList.get().getModFileById(Hempdustry.MOD_ID).getFile().getFileName().equals(packId);
    }

    @Override
    public void wornAccessories(Player player, Consumer<ItemStack> out) {
        if (ModList.get().isLoaded("curios")) {
            CURIOS.read(() -> CuriosSlots.wornBy(player, out));
        }
        if (ModList.get().isLoaded("travelersbackpack")) {
            TRAVELERS_SLOT.read(() -> TravelersBackSlot.wornBy(player, out));
        }
    }

    @Override
    public Ingredient chemotypeIngredient(ChemotypeIngredient rule) {
        return new ForgeChemotypeIngredient(rule);
    }

    @Override
    public Optional<ChemotypeIngredient> chemotypeIngredientOf(Ingredient ingredient) {
        return ingredient instanceof ForgeChemotypeIngredient custom ? Optional.of(custom.rule()) : Optional.empty();
    }

    // Each compiled against one build of its mod: another build that lacks what they call is left off (ModReader).
    private static final ModReader CURIOS = new ModReader("Curios");
    private static final ModReader TRAVELERS_SLOT = new ModReader("Traveler's Backpack");

}

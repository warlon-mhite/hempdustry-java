package com.warlonmhite.hempdustry.fabric;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.fabric.compat.TravelersBackSlot;
import com.warlonmhite.hempdustry.fabric.compat.TrinketsSlots;
import com.warlonmhite.hempdustry.platform.ModReader;
import com.warlonmhite.hempdustry.platform.Platform;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

public final class FabricPlatform implements Platform {
    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    @Override
    public String modVersion() {
        return FabricLoader.getInstance()
                .getModContainer(Hempdustry.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("0.0.0");
    }

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public float cropGrowthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
        return VanillaCrop.growthSpeed(crop, level, pos);
    }

    @Override
    public boolean disguisedFrom(Player player, EnderMan enderman) {
        // Vanilla's own stare test on this version (EnderMan#isLookingAtMe): a carved pumpkin on the head.
        return player.getInventory().armor.get(3).is(Blocks.CARVED_PUMPKIN.asItem());
    }

    @Override
    public boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean roll) {
        return roll;
    }

    @Override
    public Optional<Boolean> soilDecides(BlockGetter level, BlockPos floor, BlockState plant) {
        return Optional.empty();
    }

    @Override
    public void cropGrew(Level level, BlockPos pos, BlockState before) {
    }

    @Override
    public Biome.ClimateSettings climateOf(Biome biome) {
        return biome.climateSettings;
    }

    @Override
    public int fluidTemperature(FluidState fluid) {
        // A variant is made of the still fluid; flowing lava is as hot as its source.
        return fluid.isEmpty() ? FluidConstants.WATER_TEMPERATURE : FluidVariantAttributes.getTemperature(FluidVariant.of(fluid.getType()));
    }

    @Override
    public void invalidateCapabilities(Level level, BlockPos pos) {
        // BlockApiCache reads the block state on each find and picks the provider again when it has changed.
    }

    @Override
    public boolean isOwnPack(KnownPack pack) {
        // Fabric API on this version files every mod's pack under the namespace "fabric" (not the game's own,
        // "minecraft"), by the mod's id.
        return pack.namespace().equals("fabric") && pack.id().equals(Hempdustry.MOD_ID);
    }

    @Override
    public void wornAccessories(Player player, Consumer<ItemStack> out) {
        if (FabricLoader.getInstance().isModLoaded("trinkets")) {
            TRINKETS.read(() -> TrinketsSlots.wornBy(player, out));
        }
        if (FabricLoader.getInstance().isModLoaded("travelersbackpack")) {
            TRAVELERS_SLOT.read(() -> TravelersBackSlot.wornBy(player, out));
        }
    }

    // Each compiled against one build of its mod: another build that lacks what they call is left off (ModReader).
    private static final ModReader TRINKETS = new ModReader("Trinkets");
    private static final ModReader TRAVELERS_SLOT = new ModReader("Traveler's Backpack");

    /** Never made: a crop only for the right to call vanilla's protected growth odds. */
    private static final class VanillaCrop extends CropBlock {
        private VanillaCrop() {
            super(null);
        }

        static float growthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
            return getGrowthSpeed(crop.getBlock(), level, pos);
        }
    }

    @Override
    public Ingredient chemotypeIngredient(ChemotypeIngredient rule) {
        return new FabricChemotypeIngredient(rule).toVanilla();
    }

    @Override
    public Optional<ChemotypeIngredient> chemotypeIngredientOf(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof FabricChemotypeIngredient custom
                ? Optional.of(custom.rule()) : Optional.empty();
    }
}

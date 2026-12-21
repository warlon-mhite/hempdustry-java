package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.neoforge.compat.CuriosSlots;
import com.warlonmhite.hempdustry.neoforge.compat.TravelersBackSlot;
import com.warlonmhite.hempdustry.platform.ModReader;
import com.warlonmhite.hempdustry.platform.Platform;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;

public final class NeoForgePlatform implements Platform {
    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String id) {
        return ModList.get().isLoaded(id);
    }

    @Override
    public String modVersion() {
        return ModList.get().getModContainerById(Hempdustry.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("0.0.0");
    }

    @Override
    public String loaderName() {
        return "neoforge";
    }

    @Override
    public float cropGrowthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
        return VanillaCrop.growthSpeed(crop, level, pos);
    }

    /** NeoForge's own form of the stare test's disguise, which asks every mask, and its anger event. */
    @Override
    public boolean disguisedFrom(Player player, EnderMan enderman) {
        return CommonHooks.shouldSuppressEnderManAnger(enderman, player, player.getInventory().armor.get(3));
    }

    @Override
    public boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean roll) {
        return CommonHooks.canCropGrow(level, pos, state, roll);
    }

    @Override
    public Optional<Boolean> soilDecides(BlockGetter level, BlockPos floor, BlockState plant) {
        TriState decision = level.getBlockState(floor).canSustainPlant(level, floor, Direction.UP, plant);
        return decision.isDefault() ? Optional.empty() : Optional.of(decision.isTrue());
    }

    @Override
    public void cropGrew(Level level, BlockPos pos, BlockState before) {
        CommonHooks.fireCropGrowPost(level, pos, before);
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
    public void invalidateCapabilities(Level level, BlockPos pos) {
        level.invalidateCapabilities(pos);
    }

    @Override
    public boolean isOwnPack(KnownPack pack) {
        // NeoForge names a jar's pack "mod/" and the ids of the mods in it, joined by commas.
        return pack.namespace().equals("neoforge") && pack.id().startsWith("mod/")
                && Arrays.asList(pack.id().substring("mod/".length()).split(",")).contains(Hempdustry.MOD_ID);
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

    // Each compiled against one build of its mod: another build that lacks what they call is left off (ModReader).
    private static final ModReader CURIOS = new ModReader("Curios");
    private static final ModReader TRAVELERS_SLOT = new ModReader("Traveler's Backpack");

    /** Never made: a crop only for the right to call the protected growth odds, NeoForge's form of them. */
    private static final class VanillaCrop extends CropBlock {
        private VanillaCrop() {
            super(null);
        }

        static float growthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
            return getGrowthSpeed(crop, level, pos);
        }
    }

    @Override
    public Ingredient chemotypeIngredient(ChemotypeIngredient rule) {
        return new NeoForgeChemotypeIngredient(rule).toVanilla();
    }

    @Override
    public Optional<ChemotypeIngredient> chemotypeIngredientOf(Ingredient ingredient) {
        return ingredient.isCustom() && ingredient.getCustomIngredient() instanceof NeoForgeChemotypeIngredient custom
                ? Optional.of(custom.rule()) : Optional.empty();
    }
}

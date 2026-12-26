package com.warlonmhite.hempdustry.neoforge;

import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.neoforged.neoforge.registries.datamaps.builtin.FluidTemperature;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.neoforge.compat.CuriosSlots;
import com.warlonmhite.hempdustry.platform.ModReader;
import com.warlonmhite.hempdustry.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.CommonHooks;

import java.nio.file.Path;
import java.util.Arrays;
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
    public boolean disguisedFrom(Player player, Enderman enderman) {
        return !LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM_FOR_TARGET.test(player, enderman)
                || CommonHooks.shouldSuppressEnderManAnger(enderman, player);
    }

    @Override
    public boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean roll) {
        return CommonHooks.canCropGrow(level, pos, state, roll);
    }

    @Override
    public void cropGrew(Level level, BlockPos pos, BlockState before) {
        CommonHooks.fireCropGrowPost(level, pos, before);
    }

    @Override
    public boolean holdsOnPlaceBack(Level level) {
        return level.captureBlockSnapshots;
    }

    @Override
    public Biome.ClimateSettings climateOf(Biome biome) {
        return biome.getModifiedClimateSettings();
    }

    @Override
    public int fluidTemperature(FluidState fluid) {
        // Data since 26.4, NeoForge's own map: a fluid nobody gave a temperature is as warm as water.
        FluidTemperature temperature = fluid.getType().builtInRegistryHolder().getData(NeoForgeDataMaps.FLUID_TEMPERATURES);
        return temperature == null ? FluidTemperature.WATER_TEMPERATURE : temperature.kelvin();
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
    }

    // Compiled against one build of Curios: another build that lacks what it calls is left off (ModReader).
    private static final ModReader CURIOS = new ModReader("Curios");

    /** Never made: a crop only for the right to call the protected growth odds, NeoForge's form of them. */
    private static final class VanillaCrop extends CropBlock {
        private VanillaCrop() {
            super(null);
        }

        static float growthSpeed(BlockState crop, BlockGetter level, BlockPos pos) {
            return getGrowthSpeed(crop, level, pos);
        }
    }
}

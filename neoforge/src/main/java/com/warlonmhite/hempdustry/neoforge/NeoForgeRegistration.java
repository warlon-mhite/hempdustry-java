package com.warlonmhite.hempdustry.neoforge;

import com.mojang.serialization.Codec;
import com.warlonmhite.hempdustry.item.ModFuelAndCompost;
import com.warlonmhite.hempdustry.platform.Registration;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * NeoForge takes most of these in an event of its own, fired at a set point while the game starts;
 * the mod registers in one pass ({@code Hempdustry.init}). So what cannot be done on the spot is kept
 * here and handed over when its event comes ({@link Pending}), and a call that arrives after its event
 * has gone fails loudly rather than doing nothing.
 *
 * <p>The features added to biomes are data on NeoForge, read from the mod's datapack, so here they
 * are only written down: the data generator turns them into those files ({@code NeoForgeData}), and
 * the files are committed. Compost chances and fuel times were data maps too until 26.3 made them
 * item components, set here as each item's defaults ({@link ModFuelAndCompost}).
 */
public final class NeoForgeRegistration implements Registration {
    private final Pending<NewDatapackRegistryEvent> dynamicRegistries = new Pending<>("datapack registries");
    private final Pending<BlockEntityTypeAddBlocksEvent> validBlocks = new Pending<>("block entity blocks");
    private final Set<RecipeType<?>> syncedRecipes = new LinkedHashSet<>();
    private final List<Feature> features = new ArrayList<>();

    /** A feature added to every biome in a tag, at a step: what one biome modifier file says. */
    /** A feature for the biomes of one tag, less those of another ({@code except}, none if null). */
    public record Feature(TagKey<Biome> biomes, @Nullable TagKey<Biome> except, GenerationStep.Decoration step,
                          ResourceKey<PlacedFeature> feature) {
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<? extends T> factory, Block... blocks) {
        return new BlockEntityType<>(factory::create, Set.of(blocks));
    }

    @Override
    public void addValidBlocks(BlockEntityType<?> type, Block... blocks) {
        validBlocks.add(event -> event.modify(type, blocks));
    }

    @Override
    public BlockSetType registerBlockSetType(Identifier id, BlockSetType template) {
        return BlockSetType.register(new BlockSetType(id.toString(), template.canOpenByHand(),
                template.canOpenByWindCharge(), template.canButtonBeActivatedByArrows(),
                template.pressurePlateSensitivity(), template.soundType(), template.doorClose(), template.doorOpen(),
                template.trapdoorClose(), template.trapdoorOpen(), template.pressurePlateClickOff(),
                template.pressurePlateClickOn(), template.buttonClickOff(), template.buttonClickOn()));
    }

    @Override
    public WoodType registerWoodType(Identifier id, WoodType template, BlockSetType setType) {
        return WoodType.register(new WoodType(id.toString(), setType, template.soundType(),
                template.hangingSignSoundType(), template.fenceGateClose(), template.fenceGateOpen()));
    }

    @Override
    public <T> void registerSyncedDynamicRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
        dynamicRegistries.add(event -> event.worldRegistry(key, codec, codec));
    }

    @Override
    public void syncRecipes(RecipeType<?> type, RecipeSerializer<?> serializer) {
        syncedRecipes.add(type);
    }

    /** Whether {@link #syncRecipes} was asked for {@code type}: what the game tests read. */
    public boolean sendsRecipes(RecipeType<?> type) {
        return syncedRecipes.contains(type);
    }

    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return CreativeModeTab.builder();
    }

    @Override
    public void flammable(Block block, int igniteOdds, int burnOdds) {
        // Vanilla's own table, which NeoForge's fire reads unless a block says otherwise.
        ((FireBlock) Blocks.FIRE).setFlammable(block, igniteOdds, burnOdds);
    }

    @Override
    public void addFeature(TagKey<Biome> biomes, @Nullable TagKey<Biome> except, GenerationStep.Decoration step,
                           ResourceKey<PlacedFeature> feature) {
        features.add(new Feature(biomes, except, step, feature));
    }

    void onNewDatapackRegistries(NewDatapackRegistryEvent event) {
        dynamicRegistries.handOver(event);
    }

    void onAddBlocks(BlockEntityTypeAddBlocksEvent event) {
        validBlocks.handOver(event);
    }

    void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(syncedRecipes);
    }

    void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        ModFuelAndCompost.defaults(new ModFuelAndCompost.DefaultComponents() {
            @Override
            public <T> void set(Item item, DataComponentType<T> type, T value) {
                event.modify(item, (builder, registries, ignored) -> builder.set(type, value));
            }
        });
    }

    public List<Feature> features() {
        return Collections.unmodifiableList(features);
    }
}

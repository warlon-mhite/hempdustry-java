package com.warlonmhite.hempdustry.fabric.client;

import net.minecraft.core.WritableRegistry;
import net.minecraft.core.Registry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import com.mojang.serialization.MapCodec;
import com.warlonmhite.hempdustry.platform.client.ClientRegistration;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public final class FabricClientRegistration implements ClientRegistration {
    /** The registry as vanilla's own {@code register} methods take it: every built-in registry is one that is written to. */
    private static <T> WritableRegistry<T> writable(Registry<T> registry) {
        return (WritableRegistry<T>) registry;
    }

    @Override
    public void modelLayer(ModelLayerLocation layer, Supplier<LayerDefinition> definition) {
        ModelLayerRegistry.registerModelLayer(layer, definition::get);
    }

    @Override
    public <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, renderer);
    }

    @Override
    public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> renderer) {
        BlockEntityRenderers.register(writable(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER), type, renderer);
    }

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void menuScreen(
            MenuType<? extends M> type, ScreenFactory<M, U> screen) {
        MenuScreens.<M, U>register(writable(BuiltInClientRegistries.MENU_SCREEN), type, screen::create);
    }

    @Override
    public <T extends ParticleOptions> void particleProvider(
            ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> provider) {
        ParticleProviderRegistry.getInstance().register(type, provider::apply);
    }

    @Override
    public void blockTint(List<BlockTintSource> tints, Block... blocks) {
        BlockColorRegistry.register(tints, blocks);
    }

    @Override
    public void rangeSelectProperty(Identifier id, MapCodec<? extends RangeSelectItemModelProperty> codec) {
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, codec);
    }

    @Override
    public void itemTintSource(Identifier id, MapCodec<? extends ItemTintSource> codec) {
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, codec);
    }

    @Override
    public <T extends TooltipComponent> void tooltipComponent(Class<T> type,
                                                              Function<? super T, ? extends ClientTooltipComponent> factory) {
        ClientTooltipComponentCallback.EVENT.register(data -> type.isInstance(data) ? factory.apply(type.cast(data)) : null);
    }

    @Override
    public void onJoinWorld(Runnable listener) {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> listener.run());
    }

    @Override
    public void onLeaveWorld(Runnable listener) {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> listener.run());
    }
}

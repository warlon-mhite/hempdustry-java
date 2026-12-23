package com.warlonmhite.hempdustry.neoforge.client;

import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import com.mojang.serialization.MapCodec;
import com.warlonmhite.hempdustry.HempdustryClient;
import com.warlonmhite.hempdustry.neoforge.Pending;
import com.warlonmhite.hempdustry.platform.client.ClientRegistration;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Each of these has a moment of its own on NeoForge, once while the client starts: an event, or since 26.4 the
 * {@link RegisterEvent} of one of the game's client registries ({@link ClientRegistries}). The mod's client registers
 * in one pass ({@link HempdustryClient#init}), at the first of them -- the client registries come after every other,
 * so every block and item exists -- and each then takes what was left for it ({@link Pending}).
 */
public final class NeoForgeClientRegistration implements ClientRegistration {
    private final Pending<EntityRenderersEvent.RegisterLayerDefinitions> modelLayers = new Pending<>("model layers");
    private final Map<ResourceKey<? extends Registry<?>>, Pending<RegisterEvent>> registries = Map.of(
            ClientRegistries.ENTITY_RENDERER, new Pending<>("entity renderers"),
            ClientRegistries.BLOCK_ENTITY_RENDERER, new Pending<>("block entity renderers"),
            ClientRegistries.MENU_SCREEN, new Pending<>("menu screens"),
            ClientRegistries.PARTICLE_PROVIDER, new Pending<>("particle providers"),
            ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, new Pending<>("item model properties"),
            ClientRegistries.ITEM_TINT_SOURCE_TYPE, new Pending<>("item tint sources"));
    private final Pending<RegisterColorHandlersEvent.BlockTintSources> blockTints = new Pending<>("block tints");
    private final Pending<RegisterClientTooltipComponentFactoriesEvent> tooltips = new Pending<>("tooltip components");
    private boolean registered;

    /** Listens for every event the client's registrations go to; called by the client's entry point. */
    void listen(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> init());
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event -> init().modelLayers.handOver(event));
        modBus.addListener(RegisterEvent.class, event -> {
            if (registries.containsKey(event.getRegistryKey())) {
                init().registries.get(event.getRegistryKey()).handOver(event);
            }
        });
        modBus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, event -> init().blockTints.handOver(event));
        modBus.addListener(RegisterClientTooltipComponentFactoriesEvent.class, event -> init().tooltips.handOver(event));
    }

    private synchronized NeoForgeClientRegistration init() {
        if (!registered) {
            registered = true;
            HempdustryClient.init();
        }
        return this;
    }

    /** Leaves {@code value} for {@code registry}'s own moment, under {@code id}. */
    private <T> void register(ResourceKey<Registry<T>> registry, Identifier id, Supplier<T> value) {
        registries.get(registry).add(event -> event.register(registry, id, value));
    }

    /** The name of {@code object}, which its renderer, screen or provider is registered under: how the game pairs them. */
    private static <T> Identifier nameOf(Registry<T> registry, T object) {
        return Objects.requireNonNull(registry.getKey(object), () -> object + " is not registered");
    }

    @Override
    public void modelLayer(ModelLayerLocation layer, Supplier<LayerDefinition> definition) {
        modelLayers.add(event -> event.registerLayerDefinition(layer, definition));
    }

    @Override
    public <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
        register(ClientRegistries.ENTITY_RENDERER, nameOf(BuiltInRegistries.ENTITY_TYPE, type), () -> renderer);
    }

    @Override
    public <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntityRenderer(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> renderer) {
        register(ClientRegistries.BLOCK_ENTITY_RENDERER, nameOf(BuiltInRegistries.BLOCK_ENTITY_TYPE, type), () -> renderer);
    }

    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void menuScreen(
            MenuType<? extends M> type, ScreenFactory<M, U> screen) {
        MenuScreens.ScreenConstructor<M, U> constructor = screen::create;
        register(ClientRegistries.MENU_SCREEN, nameOf(BuiltInRegistries.MENU, type), () -> constructor);
    }

    @Override
    public <T extends ParticleOptions> void particleProvider(
            ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> provider) {
        register(ClientRegistries.PARTICLE_PROVIDER, nameOf(BuiltInRegistries.PARTICLE_TYPE, type),
                () -> ParticleResources.instantiateSpriteParticleRegistration(type, provider::apply));
    }

    @Override
    public void blockTint(List<BlockTintSource> tints, Block... blocks) {
        blockTints.add(event -> event.register(tints, blocks));
    }

    @Override
    public void rangeSelectProperty(Identifier id, MapCodec<? extends RangeSelectItemModelProperty> codec) {
        register(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, () -> codec);
    }

    @Override
    public void itemTintSource(Identifier id, MapCodec<? extends ItemTintSource> codec) {
        register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, id, () -> codec);
    }

    @Override
    public <T extends TooltipComponent> void tooltipComponent(Class<T> type,
                                                              Function<? super T, ? extends ClientTooltipComponent> factory) {
        tooltips.add(event -> event.register(type, factory));
    }

    @Override
    public void onJoinWorld(Runnable listener) {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> listener.run());
    }

    @Override
    public void onLeaveWorld(Runnable listener) {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> listener.run());
    }
}

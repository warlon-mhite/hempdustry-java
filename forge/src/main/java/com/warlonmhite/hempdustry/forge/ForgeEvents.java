package com.warlonmhite.hempdustry.forge;

import com.mojang.brigadier.CommandDispatcher;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.forge.mixin.LootPoolAccessor;
import com.warlonmhite.hempdustry.forge.mixin.LootTableAccessor;
import com.warlonmhite.hempdustry.loot.LootTableOrigin;
import com.warlonmhite.hempdustry.platform.Events;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.eventbus.api.EventPriority;
import org.apache.commons.lang3.ArrayUtils;
import java.util.function.Consumer;

/** The mod's lifecycle hooks, on Forge 36's game event bus. */
public final class ForgeEvents implements Events {

    @Override
    public void onServerTickEnd(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                // 1.16.5's tick event carries no server; there is only ever one.
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server != null) {
                    listener.accept(server);
                }
            }
        });
    }

    @Override
    public void onServerStarted(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerStartedEvent event) -> listener.accept(event.getServer()));
    }

    @Override
    public void onServerStarting(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerStartingEvent event) -> listener.accept(event.getServer()));
    }

    @Override
    public void onServerStopped(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerStoppedEvent event) -> listener.accept(event.getServer()));
    }

    @Override
    public void onPlayerRespawn(RespawnListener listener) {
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player) {
                listener.onRespawn(player, event.isEndConquered());
            }
        });
    }

    @Override
    public void onRegisterCommands(Consumer<CommandDispatcher<CommandSourceStack>> listener) {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> listener.accept(event.getDispatcher()));
    }

    /** The mod's own loot listeners, for the tables Forge loads without its event (ForgeHooksLootMixin). */
    private static final List<LootTableListener> LOOT_LISTENERS = new CopyOnWriteArrayList<>();

    /**
     * The listener runs twice per table. At the event's normal priority it adds its entries to the table's own pools;
     * last of all, its pools of its own. Another mod may put an entry into every pool of a vanilla chest after the normal
     * priority, and a pool of ours already there would take it too: a seed stash that gives mostly that mod's seeds.
     */
    @Override
    public void onLootTableLoad(LootTableListener listener) {
        // The strains the loot reads were loaded from the same resources just before the tables
        // (LootTablesMixin), so the server's registries are current here.
        LOOT_LISTENERS.add(listener);
        MinecraftForge.EVENT_BUS.addListener((LootTableLoadEvent event) -> listener.onLoad(
                event.getName(), LootTableOrigin.fromTheGameOrAMod(event.getName()), DataRegistries.SERVER,
                new Editor(event.getTable(), false)));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LootTableLoadEvent event) -> listener.onLoad(
                event.getName(), LootTableOrigin.fromTheGameOrAMod(event.getName()), DataRegistries.SERVER,
                new Editor(event.getTable(), true)));
    }

    /**
     * A table Forge 36 read without firing its event -- any file not from vanilla's own pack, Forge's
     * {@code tall_grass} among them -- handed to the mod's listeners as the event would have.
     */
    public static void loadedWithoutEvent(ResourceLocation name, LootTable table) {
        boolean builtIn = LootTableOrigin.fromTheGameOrAMod(name);
        for (LootTableListener listener : LOOT_LISTENERS) {
            listener.onLoad(name, builtIn, DataRegistries.SERVER, new Editor(table, false));
            listener.onLoad(name, builtIn, DataRegistries.SERVER, new Editor(table, true));
        }
    }

    /**
     * Forge hands over a table already built; a pool it adds needs a name of its own, {@code hempdustry:<kind>}. A
     * name by kind rather than by count keeps a pool's name when a loot switch takes another pool out. An editor holds
     * one half of the listener's work: {@code ownPools} adds only pools, otherwise only entries.
     */
    private static final class Editor implements LootTableEditor {
        private final LootTable table;
        private final boolean ownPools;

        Editor(LootTable table, boolean ownPools) {
            this.table = table;
            this.ownPools = ownPools;
        }

        @Override
        public void addPool(String name, LootPool.Builder pool) {
            if (ownPools) {
                table.addPool(pool.name(Hempdustry.MOD_ID + ":" + name).build());
            }
        }

        @Override
        public void addToEveryPool(LootPoolEntryContainer.Builder<?> entry) {
            if (ownPools) {
                return;
            }
            LootPoolEntryContainer built = entry.build();
            for (LootPool pool : ((LootTableAccessor) table).hempdustry$pools()) {
                ((LootPoolAccessor) pool).hempdustry$entries().add(built);
            }
        }
    }
}

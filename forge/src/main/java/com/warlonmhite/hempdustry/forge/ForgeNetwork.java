package com.warlonmhite.hempdustry.forge;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import com.warlonmhite.hempdustry.network.ServerSettings;
import com.warlonmhite.hempdustry.network.Payload;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.platform.Network;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import com.google.common.collect.ImmutableList;

public final class ForgeNetwork implements Network {
    private static final String VERSION = "1";

    /**
     * What a client does with a gesture the server sent — set by the client entry point, a no-op on a
     * dedicated server. A channel's handler is registered with it, on both sides, so the client's half
     * is handed in from the client's side.
     */
    public static Consumer<PlayerGesture> onGesture = gesture -> {};

    /** The same for the server's displayed settings: what a client shows is its own half, set by its entry point. */
    public static Consumer<ServerSettings> onSettings = settings -> {};

    /**
     * The gesture's channel. Optional both ways, so a connection without it is not refused for it; it is
     * never sent there.
     */
    private static final SimpleChannel GESTURES = NetworkRegistry.ChannelBuilder.named(PlayerGesture.ID)
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .simpleChannel();

    /** The server's displayed settings' channel, optional both ways as the gesture's. */
    private static final SimpleChannel SETTINGS = NetworkRegistry.ChannelBuilder.named(ServerSettings.ID)
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .simpleChannel();

    /** Opens the mod's channels; from the mod's constructor, as Forge wants them before the game connects. */
    public static void register() {
        GESTURES.registerMessage(0, PlayerGesture.class, PlayerGesture::write, PlayerGesture::read,
                (gesture, context) -> handle(context, () -> onGesture.accept(gesture)),
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // The server's displayed values go out as a player joins, with the mod's own registries and just before the
        // recipes, which is when the recipe viewer builds its pages (ForgeDataSync), and again after
        // /hempdustry reload.
        SETTINGS.registerMessage(0, ServerSettings.class, ServerSettings::write, ServerSettings::read,
                (settings, context) -> handle(context, () -> onSettings.accept(settings)),
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void handle(Supplier<NetworkEvent.Context> context, Runnable work) {
        context.get().enqueueWork(work);
        context.get().setPacketHandled(true);
    }

    @Override
    public void sendToTracking(Entity entity, Payload payload, boolean andSelf) {
        if (!(entity.level instanceof ServerLevel level)) {
            return;
        }
        // Forge's tracking target sends to every tracker unasked; the trackers are read from vanilla's own
        // table instead, the one its broadcast sends to, so each is asked first. It leaves the entity itself out.
        ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.get(entity.getId());
        List<ServerPlayer> trackers = tracked == null ? ImmutableList.of() : ImmutableList.copyOf(tracked.seenBy);
        for (ServerPlayer tracker : trackers) {
            sendTo(tracker, payload);
        }
        if (andSelf && entity instanceof ServerPlayer self) {
            sendTo(self, payload);
        }
    }

    @Override
    public void sendTo(ServerPlayer player, Payload payload) {
        SimpleChannel channel = channelOf(payload);
        if (hears(player, channel)) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }

    /** The channel each kind of payload travels on. */
    private static SimpleChannel channelOf(Payload payload) {
        if (payload instanceof PlayerGesture) {
            return GESTURES;
        }
        if (payload instanceof ServerSettings) {
            return SETTINGS;
        }
        throw new IllegalArgumentException("no Forge channel is open for " + payload.id());
    }

    /**
     * Whether {@code player}'s connection took {@code channel}. A connection with no network channel under it (a
     * fake player's, as a Create deployer's) never did: Forge reads the answer off that channel and
     * throws without one, so it is never asked.
     */
    private static boolean hears(ServerPlayer player, SimpleChannel channel) {
        Connection connection = player.connection == null ? null : player.connection.connection;
        return connection != null && connection.channel() != null && channel.isRemotePresent(connection);
    }
}

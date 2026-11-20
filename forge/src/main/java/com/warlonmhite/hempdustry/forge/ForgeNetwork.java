package com.warlonmhite.hempdustry.forge;

import com.warlonmhite.hempdustry.network.Payload;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.platform.Network;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ForgeNetwork implements Network {
    private static final String VERSION = "1";

    /**
     * What a client does with a gesture the server sent — set by the client entry point, a no-op on a
     * dedicated server. A channel's handler is registered with it, on both sides, so the client's half
     * is handed in from the client's side.
     */
    public static Consumer<PlayerGesture> onGesture = gesture -> {};

    /**
     * The gesture's channel. Optional both ways, so a connection without it is not refused for it; it is
     * never sent there.
     */
    private static final SimpleChannel GESTURES = NetworkRegistry.ChannelBuilder.named(PlayerGesture.ID)
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .simpleChannel();

    /** Opens the mod's channels; from the mod's constructor, as Forge wants them before the game connects. */
    public static void register() {
        GESTURES.messageBuilder(PlayerGesture.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerGesture::write)
                .decoder(PlayerGesture::read)
                .consumerMainThread((gesture, context) -> onGesture.accept(gesture))
                .add();
    }

    @Override
    public void sendToTracking(Entity entity, Payload payload, boolean andSelf) {
        if (!(payload instanceof PlayerGesture gesture)) {
            throw new IllegalArgumentException("no Forge channel is open for " + payload.id());
        }
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        // Forge's tracking target sends to every tracker unasked; the trackers are read from vanilla's own
        // table instead, the one its broadcast sends to, so each is asked first. It leaves the entity itself out.
        ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.get(entity.getId());
        List<ServerPlayerConnection> trackers = tracked == null ? List.of() : List.copyOf(tracked.seenBy);
        for (ServerPlayerConnection tracker : trackers) {
            send(tracker.getPlayer(), gesture);
        }
        if (andSelf && entity instanceof ServerPlayer self) {
            send(self, gesture);
        }
    }

    private static void send(ServerPlayer player, PlayerGesture gesture) {
        if (hears(player)) {
            GESTURES.send(PacketDistributor.PLAYER.with(() -> player), gesture);
        }
    }

    /**
     * Whether {@code player}'s connection took the channel. A connection with no network channel under it (a
     * fake player's, as a Create deployer's) never did: Forge 47 reads the answer off that channel and
     * throws without one, so it is never asked.
     */
    private static boolean hears(ServerPlayer player) {
        Connection connection = player.connection == null ? null : player.connection.connection;
        return connection != null && connection.channel() != null && GESTURES.isRemotePresent(connection);
    }
}

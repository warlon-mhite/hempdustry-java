package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.network.ServerSettings;
import com.warlonmhite.hempdustry.platform.Network;
import java.util.function.Consumer;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class NeoForgeNetwork implements Network {
    /**
     * What a client does with a gesture the server sent — set by the client entry point, a no-op on a
     * dedicated server. NeoForge 21.1 takes a payload's handler with its registration, which both sides
     * run, so the client's half is handed in from the client's side.
     */
    public static Consumer<PlayerGesture> onGesture = gesture -> {};

    /** The same for the server's displayed settings: what a client shows is its own half, set by its entry point. */
    public static Consumer<ServerSettings> onSettings = settings -> {};

    @Override
    public void sendToTracking(Entity entity, CustomPacketPayload payload, boolean andSelf) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        // NeoForge throws on a payload sent to a connection that never agreed to its channel, optional or not
        // (a game test's player, a fake player): each one is asked first. NeoForge's own list of the players
        // tracking an entity is the one vanilla's broadcast sends to; it leaves the entity itself out.
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayersWatching(entity)) {
            if (hears(player, payload)) {
                player.connection.send(new ClientboundCustomPayloadPacket(payload));
            }
        }
        if (andSelf && entity instanceof ServerPlayer self) {
            sendTo(self, payload);
        }
    }

    @Override
    public void sendTo(ServerPlayer player, CustomPacketPayload payload) {
        if (hears(player, payload)) {
            player.connection.send(new ClientboundCustomPayloadPacket(payload));
        }
    }

    /**
     * Whether {@code player}'s connection took the channel. A connection with no network channel under it (a
     * fake player's, as a Create deployer's) never did: NeoForge 21.1 reads the answer off that channel and
     * throws without one, so it is never asked.
     */
    private static boolean hears(ServerPlayer player, CustomPacketPayload payload) {
        return player.connection != null && player.connection.getConnection().channel() != null
                && player.connection.hasChannel(payload);
    }
}

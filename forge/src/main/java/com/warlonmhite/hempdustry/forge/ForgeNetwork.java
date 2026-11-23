package com.warlonmhite.hempdustry.forge;

import org.apache.commons.lang3.tuple.Pair;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.network.ServerSettings;
import com.warlonmhite.hempdustry.network.Payload;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.platform.Network;
import java.util.List;
import java.util.function.IntSupplier;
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
        GESTURES.messageBuilder(PlayerGesture.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerGesture::write)
                .decoder(PlayerGesture::read)
                .consumerMainThread((gesture, context) -> onGesture.accept(gesture))
                .add();
        // The server's displayed values go out while the connection logs in, before the recipe viewers build their
        // pages (this version has no configuration phase), and again in play after /hempdustry reload. Forge sends a
        // login packet to every modded client, ours or not; one without the channel answers it with nothing, and
        // Forge lets that pass only for a packet that asked for no answer -- noResponse() keeps such a client in.
        SETTINGS.messageBuilder(LoginSettings.class, 0, NetworkDirection.LOGIN_TO_CLIENT)
                .loginIndex(LoginSettings::loginIndex, LoginSettings::setLoginIndex)
                .encoder((message, buf) -> message.settings().write(buf))
                .decoder(buf -> new LoginSettings(ServerSettings.read(buf)))
                .buildLoginPacketList(local -> List.of(Pair.of(ServerSettings.ID.toString(),
                        new LoginSettings(ServerSettings.of(HempdustryConfig.get())))))
                .noResponse()
                .consumerNetworkThread((message, context) -> {
                    onSettings.accept(message.settings());
                    context.get().setPacketHandled(true);
                })
                .add();
        SETTINGS.messageBuilder(ServerSettings.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ServerSettings::write)
                .decoder(ServerSettings::read)
                .consumerNetworkThread((settings, context) -> {
                    onSettings.accept(settings);
                    context.get().setPacketHandled(true);
                })
                .add();
    }

    /**
     * The settings as a login packet: Forge numbers each login packet, keeps the number on the message, and reads it
     * back as an {@link IntSupplier} (a type that is not one is refused when the channel opens).
     */
    private static final class LoginSettings implements IntSupplier {
        private final ServerSettings settings;
        private int loginIndex;

        LoginSettings(ServerSettings settings) {
            this.settings = settings;
        }

        ServerSettings settings() {
            return settings;
        }

        int loginIndex() {
            return loginIndex;
        }

        void setLoginIndex(int loginIndex) {
            this.loginIndex = loginIndex;
        }

        @Override
        public int getAsInt() {
            return loginIndex;
        }
    }

    @Override
    public void sendToTracking(Entity entity, Payload payload, boolean andSelf) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        // Forge's tracking target sends to every tracker unasked; the trackers are read from vanilla's own
        // table instead, the one its broadcast sends to, so each is asked first. It leaves the entity itself out.
        ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.get(entity.getId());
        List<ServerPlayerConnection> trackers = tracked == null ? List.of() : List.copyOf(tracked.seenBy);
        for (ServerPlayerConnection tracker : trackers) {
            sendTo(tracker.getPlayer(), payload);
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
     * fake player's, as a Create deployer's) never did: Forge 47 reads the answer off that channel and
     * throws without one, so it is never asked.
     */
    private static boolean hears(ServerPlayer player, SimpleChannel channel) {
        Connection connection = player.connection == null ? null : player.connection.connection;
        return connection != null && connection.channel() != null && channel.isRemotePresent(connection);
    }
}

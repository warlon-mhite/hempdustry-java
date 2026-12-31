package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;

/**
 * The player gesture on this version's wire. The game has no payload type for a mod's message here, so the
 * gesture writes and reads itself, and each loader's sender asks every connection before it sends.
 */
public final class GestureGameTest {
    /**
     * Every move, for any player id, comes off the wire as it went on, with nothing left over; a move this
     * build does not know (a newer server's) reads as the first, as the newer lines' index codec reads it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void aGestureCrossesTheWireWhole(GameTestHelper context) {
        for (PlayerGesture.Kind kind : PlayerGesture.Kind.values()) {
            for (int id : new int[]{0, 1, 300, Integer.MAX_VALUE}) {
                PlayerGesture sent = new PlayerGesture(id, kind);
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                sent.write(buf);
                PlayerGesture read = PlayerGesture.read(buf);
                context.assertTrue(read.equals(sent), sent + " came off the wire as " + read);
                context.assertTrue(buf.readableBytes() == 0, sent + " left " + buf.readableBytes() + " bytes unread");
            }
        }
        FriendlyByteBuf unknown = new FriendlyByteBuf(Unpooled.buffer());
        unknown.writeVarInt(7);
        unknown.writeVarInt(PlayerGesture.Kind.values().length);
        PlayerGesture read = PlayerGesture.read(unknown);
        context.assertTrue(read.kind() == PlayerGesture.Kind.values()[0], "an unknown move read as " + read.kind());
        context.succeed();
    }

    /**
     * A client that never took the gesture's channel is sent nothing, whether it watches the player who
     * coughs or is that player: here both are connections with no channel registered, as a client without
     * the mod would be. The watcher is first seen in vanilla's own table of the cougher's trackers, so the
     * send walked past it rather than never reaching it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aClientWithoutTheChannelHearsNoGesture(GameTestHelper context) {
        Players.Watched cougher = Players.watched(context);
        Players.Watched watcher = Players.watched(context);
        Vec3 at = Vec3.atBottomCenterOf(context.absolutePos(new BlockPos(2, 1, 2)));
        cougher.player().teleportTo(context.getLevel(), at.x, at.y, at.z, 0.0F, 0.0F);
        watcher.player().teleportTo(context.getLevel(), at.x + 2.0, at.y, at.z, 180.0F, 0.0F);
        context.succeedWhen(() -> {
            ChunkMap.TrackedEntity tracked = context.getLevel().getChunkSource().chunkMap.entityMap
                    .get(cougher.player().getId());
            context.assertTrue(tracked != null && tracked.seenBy.contains(watcher.player()),
                    "test setup: the watcher does not track the cougher yet");
            cougher.sent();
            watcher.sent();
            PlayerGesture.send(cougher.player(), PlayerGesture.Kind.COUGH, true);
            for (Players.Watched who : ImmutableList.of(cougher, watcher)) {
                for (Packet<?> packet : who.sent()) {
                    context.assertFalse(packet instanceof ClientboundCustomPayloadPacket custom
                                    && Line.read(custom, "identifier").equals(PlayerGesture.ID),
                            "a cough reached " + (who == cougher ? "the cougher" : "a watcher")
                                    + ", whose client never took the gesture's channel");
                }
            }
        });
    }
}

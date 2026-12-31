package com.warlonmhite.hempdustry.network;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import com.github.bsideup.jabel.Desugar;

/**
 * A moment of a player's body that the game does not send on its own: a cough, a sniff at a jar,
 * a kick at a footbag. A draw needs none of this, since it is a use the game already syncs. Each
 * client that sees the player plays the move on its model; nothing in it changes the world.
 *
 * @param entityId the player (or any humanoid) making it, by its network id
 */
@Desugar
public record PlayerGesture(int entityId, Kind kind) implements Payload {
    public static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "player_gesture");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    /** The player's id, then the move by its index. */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(kind.ordinal());
    }

    /** What {@link #write} wrote; a move this build does not know reads as the first. */
    public static PlayerGesture read(FriendlyByteBuf buf) {
        return new PlayerGesture(buf.readVarInt(), Kind.byIndex(buf.readVarInt()));
    }

    /**
     * Shows {@code kind} on {@code entity} to everyone who sees it. The one making a kick has already
     * started it on their own client, at the click ({@code andSelf} false); a cough and a sniff are
     * the server's to decide, so the one making them hears of it like everyone else.
     */
    public static void send(Entity entity, Kind kind, boolean andSelf) {
        Services.NETWORK.sendToTracking(entity, new PlayerGesture(entity.getId(), kind), andSelf);
    }

    /** The moves, by the order they were added: the wire carries the index, so only add at the end. */
    public enum Kind {
        /** The smoke caught: two short jolts of the head. */
        COUGH,
        /** A jar opened by hand let its puff off: the head dips to it. */
        SNIFF,
        /** A footbag hit: a knee raise in place of the arm's swing. */
        KICK;

        private static final Kind[] VALUES = values();

        static Kind byIndex(int index) {
            return index >= 0 && index < VALUES.length ? VALUES[index] : VALUES[0];
        }
    }
}

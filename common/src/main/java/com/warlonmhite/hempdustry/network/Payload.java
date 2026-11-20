package com.warlonmhite.hempdustry.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * A message the server sends clients that the game itself does not. This game has no payload type of its
 * own for a mod's messages, so each one names its channel and writes itself; each loader opens the channel
 * its own way, at its entry points.
 */
public interface Payload {
    /** The channel it travels on, the same on both loaders. */
    ResourceLocation id();

    /** Writes it onto the wire; the receiving side reads it back in the same order. */
    void write(FriendlyByteBuf buf);
}

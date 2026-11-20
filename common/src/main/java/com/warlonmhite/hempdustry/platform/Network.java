package com.warlonmhite.hempdustry.platform;

import com.warlonmhite.hempdustry.network.Payload;
import net.minecraft.world.entity.Entity;

/**
 * What the server tells clients that the game itself does not. Each loader opens the mod's channels
 * its own way, at its entry points; this is only the sending.
 */
public interface Network {
    /**
     * Sends {@code payload} to every player whose client tracks {@code entity}, and to the entity
     * itself when {@code andSelf} and it is a player. A player whose connection never agreed to the
     * payload's channel (a fake player, a client without the mod) is passed over.
     */
    void sendToTracking(Entity entity, Payload payload, boolean andSelf);
}

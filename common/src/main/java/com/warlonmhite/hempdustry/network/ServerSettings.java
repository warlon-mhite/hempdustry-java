package com.warlonmhite.hempdustry.network;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.platform.Services;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import com.google.common.collect.ImmutableMap;
import com.github.bsideup.jabel.Desugar;

/**
 * The server's own config values that a client shows a player: how long the Decarboxylator, the Hemp Press and the
 * Infuser take, on the recipe viewers' pages and in the press's platen. The machines run on the server's file; a
 * client reading its own would show its own numbers on someone else's server. What a client does with these is
 * {@code ShownConfig}'s.
 *
 * <p>Sent while the connection is still logging in, before the client joins the world: the recipe viewers build their
 * pages as the recipes arrive, which is before anything sent on joining would land. This version has no configuration
 * phase, so each loader sends it in the login phase instead, asking for no answer it waits on. Sent again to every
 * player after {@code /hempdustry reload} ({@link #sendToAll}), so the press keeps the new rhythm at once; the viewers'
 * pages are built and stay as they are until the recipes are sent again.
 *
 * <p>The wire carries each value under its config key ({@code world.machineSpeedMultiplier}), not in a fixed order:
 * a build that sends one more or one fewer still talks with this one, a key it does not know is passed over, and a
 * key it did not send is the client's own. Values go through the same clamps as the file's.
 *
 * @param values each sent value, by its key in {@code config/hempdustry.json}
 */
@Desugar
public record ServerSettings(Map<String, Double> values) implements Payload {
    public static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "server_settings");

    public static final String MACHINE_SPEED = "world.machineSpeedMultiplier";
    public static final String INFUSER_MIN = "infuser.minTimeTicks";
    public static final String INFUSER_FULL = "infuser.fullTimeTicks";

    /** Far more keys than will ever be sent; a payload claiming more is refused rather than read. */
    private static final int MAX_KEYS = 256;

    public ServerSettings {
        values = ImmutableMap.copyOf(values);
    }

    /** What {@code config} says a client should show. */
    public static ServerSettings of(HempdustryConfig config) {
        Map<String, Double> values = new LinkedHashMap<>();
        values.put(MACHINE_SPEED, config.world().machineSpeedMultiplier());
        values.put(INFUSER_MIN, (double) config.infuser().minTimeTicks());
        values.put(INFUSER_FULL, (double) config.infuser().fullTimeTicks());
        return new ServerSettings(values);
    }

    /** The value sent under {@code key}, or {@code otherwise} when this one was not. */
    public double value(String key, double otherwise) {
        Double value = values.get(key);
        return value == null ? otherwise : value;
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    /** The count of keys, then each key and its value. Plain bytes: it is sent while logging in as well as in play. */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(values.size());
        values.forEach((key, value) -> {
            buf.writeUtf(key);
            buf.writeDouble(value);
        });
    }

    /** Reads what {@link #write} wrote; a count past {@link #MAX_KEYS} is refused before anything else is read. */
    public static ServerSettings read(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_KEYS) {
            throw new DecoderException("a settings payload claiming " + size + " keys");
        }
        Map<String, Double> values = new HashMap<>();
        for (int i = 0; i < size; i++) {
            values.put(buf.readUtf(), buf.readDouble());
        }
        return new ServerSettings(values);
    }

    /** Sends the running config's values to every player on {@code server} whose client has the mod. */
    public static void sendToAll(MinecraftServer server) {
        ServerSettings settings = of(HempdustryConfig.get());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Services.NETWORK.sendTo(player, settings);
        }
    }
}

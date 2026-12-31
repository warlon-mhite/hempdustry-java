package com.warlonmhite.hempdustry.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.github.bsideup.jabel.Desugar;
import com.warlonmhite.hempdustry.util.Codecs;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.core.Registry;
import net.minecraft.util.Mth;

/**
 * {@code hempdustry:fan_puff}: a faint puff of air off a running Grow Fan's grille, drifting down the lane the fan
 * blows on. It leaves the grille {@code blows}-ward and runs straight out of the fan's own block ({@code clear}
 * blocks), spreads {@code across} blocks to the side over the next block ({@link #SPREAD}, the lane's first; positive
 * is clockwise of {@code blows}, seen from above), then goes straight on and is gone {@code reach} blocks ahead of
 * where it started, at the lane's far edge. Spawned on the client by the fan itself ({@code GrowFanBlock#animateTick});
 * the path is here, in common code, so the lane it draws can be held to the lane the wind reaches.
 */
@Desugar
public record FanPuffOption(Direction blows, float clear, float across, float reach) implements ParticleOptions {
    /** How far a puff goes, once clear of the fan's block, to spread to its side: the lane's first block. */
    public static final double SPREAD = 1.0;

    private static final Codec<Direction> HORIZONTAL = Codecs.validate(Codecs.fromEnum(Direction::values), direction ->
            direction.getAxis().isHorizontal()
                    ? DataResult.success(direction)
                    : DataResult.error("a fan blows level, not " + direction.getSerializedName()));

    public static final Codec<FanPuffOption> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HORIZONTAL.fieldOf("blows").forGetter(FanPuffOption::blows),
            Codec.floatRange(0.0F, 1.0F).fieldOf("clear").forGetter(FanPuffOption::clear),
            Codec.floatRange(-16.0F, 16.0F).fieldOf("across").forGetter(FanPuffOption::across),
            Codec.floatRange(0.0F, 32.0F).fieldOf("reach").forGetter(FanPuffOption::reach)
    ).apply(instance, FanPuffOption::new));

    private static final SimpleCommandExceptionType NOT_A_PUFF = new SimpleCommandExceptionType(
            new TextComponent("a fan puff is a level direction, then clear (0 to 1), across (-16 to 16) and reach (0 to 32)"));

    /**
     * How the type reads one of these from a command and from a packet. In a command the direction and the three
     * distances follow the particle's id ({@code hempdustry:fan_puff north 0.5 2 9}), held to the codec's ranges.
     */
    public static final ParticleOptions.Deserializer<FanPuffOption> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public FanPuffOption fromCommand(ParticleType<FanPuffOption> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            Direction blows = Direction.byName(reader.readUnquotedString());
            reader.expect(' ');
            float clear = reader.readFloat();
            reader.expect(' ');
            float across = reader.readFloat();
            reader.expect(' ');
            float reach = reader.readFloat();
            if (blows == null || !blows.getAxis().isHorizontal() || clear < 0.0F || clear > 1.0F
                    || across < -16.0F || across > 16.0F || reach < 0.0F || reach > 32.0F) {
                throw NOT_A_PUFF.createWithContext(reader);
            }
            return new FanPuffOption(blows, clear, across, reach);
        }

        @Override
        public FanPuffOption fromNetwork(ParticleType<FanPuffOption> type, FriendlyByteBuf buf) {
            return new FanPuffOption(buf.readEnum(Direction.class), buf.readFloat(), buf.readFloat(), buf.readFloat());
        }
    };

    /**
     * Where the puff is, from where it started, once it has gone {@code travelled} blocks ahead: straight out of the
     * fan's block, then out to its side fast, easing into a straight line, as air leaving a fan widens and runs on.
     */
    public Vec3 offset(double travelled) {
        double ahead = net.minecraft.util.Mth.clamp(travelled, 0.0, this.reach);
        double spread = net.minecraft.util.Mth.clamp((ahead - this.clear) / SPREAD, 0.0, 1.0);
        double side = this.across * spread * (2.0 - spread);
        // Clockwise of the way it blows, seen from above: east of north, south of east. Written out rather than
        // asked of getClockWise(), which throws on a vertical direction a stream could still carry.
        return new Vec3(this.blows.getStepX() * ahead - this.blows.getStepZ() * side, 0.0,
                this.blows.getStepZ() * ahead + this.blows.getStepX() * side);
    }

    @Override
    public ParticleType<?> getType() {
        return ModParticles.FAN_PUFF;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeEnum(blows);
        buf.writeFloat(clear);
        buf.writeFloat(across);
        buf.writeFloat(reach);
    }

    @Override
    public String writeToString() {
        return Registry.PARTICLE_TYPE.getKey(getType()) + " " + blows.getSerializedName() + " " + clear + " " + across + " " + reach;
    }
}

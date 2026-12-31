package com.warlonmhite.hempdustry.util;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import java.util.function.Supplier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Registry;

/**
 * Codecs the newer lines take from Minecraft and its DataFixerUpper, written out for 1.16.5, so the
 * mod's data files read and write in the same shape on every line. Minecraft 1.16.5 has no
 * {@code ExtraCodecs}, so its few members the mod uses are here too.
 */
public final class Codecs {

    private Codecs() {
    }

    /** An enum written by its serialized name: the newer lines' one-argument {@code StringRepresentable.fromEnum}. */
    public static <E extends Enum<E> & StringRepresentable> Codec<E> fromEnum(Supplier<E[]> values) {
        return StringRepresentable.fromEnum(values, name -> {
            for (E value : values.get()) {
                if (value.getSerializedName().equals(name)) {
                    return value;
                }
            }
            return null;
        });
    }

    /** A registry key written as its id: the newer lines' {@code ResourceKey.codec}. */
    public static <T> Codec<ResourceKey<T>> key(ResourceKey<? extends Registry<T>> registry) {
        return ResourceLocation.CODEC.xmap(id -> ResourceKey.create(registry, id), ResourceKey::location);
    }

    /** A copy of {@code json} that shares nothing with it: Gson 2.8.0, 1.16.5's, keeps its own copy to itself. */
    public static JsonObject copy(JsonObject json) {
        return new JsonParser().parse(json.toString()).getAsJsonObject();
    }

    /** {@code value / divisor} rounded up, for positive numbers: the newer lines' {@code Mth.positiveCeilDiv}. */
    public static int positiveCeilDiv(int value, int divisor) {
        return -Math.floorDiv(-value, divisor);
    }

    /** Any int of 0 or more: the newer lines' {@code ExtraCodecs.NON_NEGATIVE_INT}. */
    public static final Codec<Integer> NON_NEGATIVE_INT = intAtLeast(0);

    /** Any int of 1 or more: the newer lines' {@code ExtraCodecs.POSITIVE_INT}. */
    public static final Codec<Integer> POSITIVE_INT = intAtLeast(1);

    /** Any float above 0: the newer lines' {@code ExtraCodecs.POSITIVE_FLOAT}. */
    public static final Codec<Float> POSITIVE_FLOAT = validate(Codec.FLOAT, value -> value > 0.0F
            ? DataResult.success(value)
            : DataResult.error("Value must be positive: " + value));

    private static Codec<Integer> intAtLeast(int min) {
        return validate(Codec.INT, value -> value >= min
                ? DataResult.success(value)
                : DataResult.error("Value must be " + (min == 0 ? "non-negative" : "positive") + ": " + value));
    }

    /** {@code codec}, refusing what {@code check} refuses both ways: the newer lines' {@code ExtraCodecs.validate}. */
    public static <A> Codec<A> validate(Codec<A> codec, Function<A, DataResult<A>> check) {
        return codec.flatXmap(check, check);
    }

    /** A list of {@code min} to {@code max} entries: newer DataFixerUpper's {@code listOf(min, max)}. */
    public static <E> Codec<List<E>> listOf(Codec<E> element, int min, int max) {
        return validate(element.listOf(), list -> list.size() < min || list.size() > max
                ? DataResult.error("expected " + (min == max ? String.valueOf(min) : min + " to " + max)
                        + " entries, got " + list.size())
                : DataResult.success(list));
    }

    /**
     * An optional field as newer DataFixerUpper reads one: absent is empty, but a value that is there and does
     * not parse is an error. 1.16.5's {@code optionalFieldOf} drops that error and reads the field as absent, so a
     * wrong value in a file would quietly become the default.
     */
    public static <A> MapCodec<Optional<A>> optionalField(Codec<A> codec, String name) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.of(ops.createString(name));
            }

            @Override
            public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
                T value = input.get(name);
                return value == null ? DataResult.success(Optional.empty()) : codec.parse(ops, value).map(Optional::of);
            }

            @Override
            public <T> RecordBuilder<T> encode(Optional<A> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return input.isPresent() ? prefix.add(name, codec.encodeStart(ops, input.get())) : prefix;
            }

            @Override
            public String toString() {
                return "StrictOptionalField[" + name + ": " + codec + "]";
            }
        };
    }

    /** {@link #optionalField(Codec, String)} with a default, left out on encode as {@code optionalFieldOf} leaves it. */
    public static <A> MapCodec<A> optionalField(Codec<A> codec, String name, A fallback) {
        return optionalField(codec, name).xmap(value -> value.orElse(fallback),
                value -> Objects.equals(value, fallback) ? Optional.empty() : Optional.of(value));
    }

    /**
     * A status effect as Minecraft 1.20.5 and later write one — {@code id}, then {@code amplifier} and
     * {@code duration} (0 when absent), {@code ambient}, {@code show_particles} and {@code show_icon}.
     * 1.16.5 has no codec for it.
     */
    public static final Codec<MobEffectInstance> MOB_EFFECT_INSTANCE = RecordCodecBuilder.create(instance -> instance.group(
            Registry.MOB_EFFECT.fieldOf("id").forGetter(MobEffectInstance::getEffect),
            optionalField(Codecs.NON_NEGATIVE_INT, "amplifier", 0).forGetter(MobEffectInstance::getAmplifier),
            optionalField(Codec.INT, "duration", 0).forGetter(MobEffectInstance::getDuration),
            optionalField(Codec.BOOL, "ambient", false).forGetter(MobEffectInstance::isAmbient),
            optionalField(Codec.BOOL, "show_particles", true).forGetter(MobEffectInstance::isVisible),
            optionalField(Codec.BOOL, "show_icon").forGetter(effect -> Optional.of(effect.showIcon()))
    ).apply(instance, (effect, amplifier, duration, ambient, particles, icon) ->
            new MobEffectInstance(effect, duration, amplifier, ambient, particles, icon.orElse(particles))));
}

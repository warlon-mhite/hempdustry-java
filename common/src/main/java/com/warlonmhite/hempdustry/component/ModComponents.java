package com.warlonmhite.hempdustry.component;

import com.mojang.serialization.Codec;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Custom data components — on 1.20.1, entries of the stack's tag under the same ids ({@link ModComponent}).
 *
 * <ul>
 *   <li>{@code charges} — hits left in a packed pipe/bong's bowl. Durability is the vanilla
 *       {@code minecraft:damage} component, so it survives the empty ⇄ packed conversions on its
 *       own; this only tracks the current bowl.</li>
 *   <li>{@code strength} / {@code quality} — cannabutter's two independent axes (see
 *       {@link Quality}). Strength is how much hemp went into the batch; Quality is how well it was
 *       made. They are separate components rather than one because they are genuinely orthogonal:
 *       a rushed batch can be strong, and a patient one can be weak.</li>
 * </ul>
 *
 * <p><b>Consequence worth knowing:</b> stacks differing in any component don't stack together, so
 * cannabutter of different grades won't merge. That is deliberate and vanilla-precedented —
 * potions and suspicious stew behave the same way — but it does mean a player juggling several
 * grades will use several inventory slots.
 */
public class ModComponents {

    /**
     * What is loaded in a spliff / pipe / bong. Absent or empty means an unpacked device.
     *
     * <p>This is the mod's {@code potion_contents}: one item per device carrying the strain as data,
     * rather than a registered item per device × strain. Kept separate from {@link #CHARGES} because
     * the two have different lifetimes — charges deplete per hit, contents don't.
     */
    public static final ModComponent<SmokeContents> SMOKE_CONTENTS = register("smoke_contents", SmokeContents.CODEC);

    /**
     * An edible's potency tier, 1–4. Distinct from {@link #STRENGTH}, which is cannabutter's raw
     * 1–24 hemp count: the tier is what the butter's strength collapses to, plus the edible's own
     * offset. Four values rather than twenty-four is what keeps edible stacks merging.
     */
    public static final ModComponent<Integer> POTENCY = register("potency", Codec.INT);

    public static final ModComponent<Integer> CHARGES = register("charges", Codec.INT);

    /**
     * World time at which this stack's smoking cooldown ends. Present only on the one stack the
     * player actually took a hit from, and cleared again the moment it lapses (see
     * {@link com.warlonmhite.hempdustry.item.custom.Smoking#expire}).
     *
     * <p>It is <b>not</b> what blocks the next hit — that is the vanilla {@link
     * net.minecraft.world.item.ItemCooldowns}, which a hit arms for every smokeable at
     * once. This exists purely so the cooldown <em>swipe</em> can be drawn on the stack that was
     * used and on nothing else: the cooldown manager is keyed by {@code Item}, so without a mark
     * living on the stack itself the overlay has no way to tell one packed pipe from the next.
     *
     * <p>Storing the end tick rather than the start is what keeps the client out of the config: it
     * needs no knowledge of how long the cooldown was to know whether this mark is still live.
     */
    public static final ModComponent<Long> COOLDOWN_UNTIL = register("cooldown_until", Codec.LONG);

    /** Total hemp items that went into the batch. Drives dose; see the Infuser. */
    public static final ModComponent<Integer> STRENGTH = register("strength", Codec.INT);

    /**
     * Cannabutter's CBD sum, beside {@link #STRENGTH}, which is its THC sum: one per CBD-dominant
     * hemp, half per balanced one, capped like strength. Absent is 0, every butter 2.1 made. Edibles
     * carry the tier it reads as in {@link #CBD_POTENCY}, as they carry strength's in {@link #POTENCY}.
     */
    public static final ModComponent<Integer> CBD_STRENGTH = register("cbd_strength", Codec.INT);

    /** An edible's CBD tier, 1–4, read off its butter's {@link #CBD_STRENGTH}. Absent: no CBD. */
    public static final ModComponent<Integer> CBD_POTENCY = register("cbd_potency", Codec.INT);

    /** How well the batch was made — patience plus ingredient prep. */
    public static final ModComponent<Quality> QUALITY = register("quality", Quality.CODEC);

    /**
     * What a piece of shared hemp matter carries from its plant: THC-dominant, balanced, CBD-dominant
     * and the two that make neither. Absent reads THC-dominant, everything 2.1 made, and that value is
     * never written ({@link com.warlonmhite.hempdustry.strain.internal.Chemotypes#stamp}). Leaves, schwag, decarboxylated and scorched hemp and the
     * whole hash family carry it, because the matter is the same item whatever plant it came from; a
     * bud and a seed never do, their strain is their chemotype. The stamped items, butter and the
     * edibles carry THC-dominant on their prototype (see {@link #putDefaulted}); a bud and a seed don't.
     */
    public static final ModComponent<Chemotype> CHEMOTYPE = register("chemotype", Chemotype.CODEC);

    /**
     * The potency band of the plant a bud came from, or a leaf's mark ({@code high}, from a high or
     * extra-high plant). Absent is mid, every bud and leaf 2.1 made; mid is never written, so a new mid
     * bud stacks with an old one. Nothing after the oven carries it. Buds and the leaf carry mid on their
     * prototype (see {@link #putDefaulted}). See {@link PotencyBand}.
     */
    public static final ModComponent<PotencyBand> POTENCY_BAND = register("potency_band", PotencyBand.CODEC);

    /**
     * The tier of the harvest a bud came from, or of the batch a piece of kief or hash was sifted in. Absent
     * is Dank, every bud and piece of hash 2.1 made; Dank is never written, so a new Dank bud stacks with an
     * old one. Buds and the tiered hash family carry Dank on their prototype (see {@link #putDefaulted});
     * {@code minecraft:rarity} goes with it. See {@link BudTier}.
     */
    public static final ModComponent<BudTier> BUD_TIER = register("bud_tier", BudTier.CODEC);

    /**
     * The resin step of the plant a bud came from: how much more (or less) kief it sifts into. Absent is the step a
     * bud sieved as before resin, average, or very rich for a bud in {@code #hempdustry:siftable/resinous}; that
     * step is never written, so a new bud of it stacks with an old one. Nothing after the sieve carries it, and no
     * prototype does. See {@link ResinStep}.
     */
    public static final ModComponent<ResinStep> RESIN_STEP = register("resin_step", ResinStep.CODEC);

    /** What a Stash Jar holds, on the item and in the placed block's entity. See {@link StashContents}. */
    public static final ModComponent<StashContents> STASH_CONTENTS = register("stash_contents", StashContents.CODEC);

    /**
     * Puts {@code value} on {@code stack} so that a default never costs a slot: the default removes
     * the key, any other value sets it. A stack holding no key of ours is the plain one 2.1 made, and
     * stacks with it.
     */
    public static <T> ItemStack putDefaulted(ItemStack stack, ModComponent<T> type, T value, T absent) {
        if (value.equals(absent)) {
            type.remove(stack);
        } else {
            type.set(stack, value);
        }
        return stack;
    }

    private static <T> ModComponent<T> register(String id, Codec<T> codec) {
        return new ModComponent<>(new ResourceLocation(Hempdustry.MOD_ID, id), codec);
    }

    public static void registerModComponents() {
        Hempdustry.LOGGER.info("Registering Data Components for " + Hempdustry.MOD_ID);
        // A stack's strain resolves against the running server's registries (StackRegistries).
        Services.EVENTS.onServerStarting(StackRegistries::serverStarting);
        Services.EVENTS.onServerStopped(server -> StackRegistries.serverStopped());
    }
}

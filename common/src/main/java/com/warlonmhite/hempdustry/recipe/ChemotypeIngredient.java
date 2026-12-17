package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/**
 * An ingredient that takes its items only of one chemotype: a CBD leaf, and never a THC one.
 *
 * <p>A furnace recipe writes its result, and a machine of another mod may copy that written result
 * rather than assemble it (Mekanism's smelter, Create's fan, Thermal's furnace, a cooking mod's oven).
 * One recipe for every leaf could only write one chemotype, so a CBD leaf came out THC scorched hemp in
 * those. With one recipe per chemotype, each taking only its own and writing its own, every machine that
 * tests the ingredient and copies the result is right without knowing anything about the mod.
 *
 * <p>The chemotype is asked as every machine of the mod asks it ({@link Stamping#matter}): a plant's bud
 * is its strain's, anything else its stamp, and no stamp is THC-dominant. A recipe viewer draws each item
 * stamped with the chemotype, so its tooltip names it.
 *
 * <p>Each loader keeps its own kind of custom ingredient, registered under {@link #ID}; this record is
 * the rule they share ({@link com.warlonmhite.hempdustry.platform.Recipes#chemotypeIngredient}). The
 * mod's recipes name it with a {@code chemotype} field of their own serializer, so one file loads on
 * both loaders; a datapack may also write it the loader's way.
 */
public record ChemotypeIngredient(HolderSet<Item> items, Chemotype chemotype) {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "chemotype");

    public static final MapCodec<ChemotypeIngredient> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.NON_AIR_HOLDER_SET_CODEC.fieldOf("items").forGetter(ChemotypeIngredient::items),
            Chemotype.CODEC.fieldOf("chemotype").forGetter(ChemotypeIngredient::chemotype)
    ).apply(instance, ChemotypeIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChemotypeIngredient> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderSet(Registries.ITEM), ChemotypeIngredient::items,
            Chemotype.PACKET_CODEC, ChemotypeIngredient::chemotype,
            ChemotypeIngredient::new);

    /** {@code base}'s items, taken only of {@code chemotype}. */
    public static Ingredient of(Ingredient base, Chemotype chemotype) {
        return new ChemotypeIngredient(HolderSet.direct(base.items().toList()), chemotype).toIngredient();
    }

    /** The rule inside {@code ingredient}, when it is one of these. */
    public static Optional<ChemotypeIngredient> in(Ingredient ingredient) {
        return Services.RECIPES.chemotypeIngredientOf(ingredient);
    }

    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && items.contains(stack.typeHolder()) && Stamping.matter(stack) == chemotype;
    }

    public Stream<Holder<Item>> itemHolders() {
        return items.stream();
    }

    /** Each item as it is taken: stamped with the chemotype, which THC-dominant never writes. */
    public List<ItemStackTemplate> templates() {
        DataComponentPatch.Builder stamp = DataComponentPatch.builder();
        if (chemotype != Chemotype.THC_DOMINANT) {
            stamp.set(ModComponents.CHEMOTYPE, chemotype);
        }
        DataComponentPatch patch = stamp.build();
        return items.stream().map(item -> new ItemStackTemplate(item, 1, patch)).toList();
    }

    public SlotDisplay display() {
        return new SlotDisplay.Composite(templates().stream()
                .<SlotDisplay>map(SlotDisplay.ItemStackSlotDisplay::new).toList());
    }

    /** The loader's ingredient that holds this rule. */
    public Ingredient toIngredient() {
        return Services.RECIPES.chemotypeIngredient(this);
    }
}

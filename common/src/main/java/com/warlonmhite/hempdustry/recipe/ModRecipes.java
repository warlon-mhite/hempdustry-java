package com.warlonmhite.hempdustry.recipe;

import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public class ModRecipes {

    public static final RecipeSerializer<PackingRecipe> PACKING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "packing"),
            new SimpleCraftingRecipeSerializer<>(PackingRecipe::new));

    /** A Stash Jar one size up with its contents kept (see {@link StashJarUpgradeRecipe}). */
    public static final RecipeSerializer<StashJarUpgradeRecipe> STASH_JAR_UPGRADE = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stash_jar_upgrade"),
            new SimpleCraftingRecipeSerializer<>(StashJarUpgradeRecipe::new));

    /**
     * Shapeless, but the ingredients' containers travel into the result rather than being handed
     * back. Bhang needs it: a milk bucket's remainder plus a bucket returned on drinking is one
     * bucket in and two out. See {@link ContainerCarriedRecipe}.
     */
    public static final RecipeSerializer<ContainerCarriedRecipe> CONTAINER_CARRIED = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "container_carried"),
            new ContainerCarriedRecipe.Serializer());

    /**
     * Shaped and shapeless recipes that carry cannabutter's potency and quality onto the edible they
     * bake. Real recipe types rather than special ones, so they stay visible to the recipe book and
     * to JEI/EMI — see {@link Infusion}.
     */
    public static final RecipeSerializer<InfusedShapedRecipe> INFUSED_SHAPED = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infused_shaped"),
            new InfusedShapedRecipe.Serializer());

    public static final RecipeSerializer<InfusedShapelessRecipe> INFUSED_SHAPELESS = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infused_shapeless"),
            new InfusedShapelessRecipe.Serializer());

    /**
     * The two machines' conversions, as real recipe types.
     *
     * <p>Both were item-identity comparisons in Java until this landed, which is where the mod's own
     * extensibility stopped: a third-party strain could reach the oven through the strain registry
     * and the tags and then had nowhere to go, no pack could rebalance the chain with KubeJS or
     * CraftTweaker, and no recipe viewer could show either machine. See {@link DecarboxylatingRecipe}
     * and {@link InfusingRecipe}.
     *
     * <p>A {@code RecipeType} is two registrations, not one — the type itself, which is what
     * {@code RecipeManager} files a loaded recipe under, and the serializer that reads its JSON.
     */
    public static final RecipeSerializer<StampedShapedRecipe> STAMPED_SHAPED = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stamped_shaped"),
            new StampedShapedRecipe.Serializer());

    public static final RecipeSerializer<StampedShapelessRecipe> STAMPED_SHAPELESS = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stamped_shapeless"),
            new StampedShapelessRecipe.Serializer());

    public static final RecipeSerializer<StampedSmeltingRecipe> STAMPED_SMELTING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stamped_smelting"),
            StampedSmeltingRecipe.serializer());

    public static final RecipeType<DecarboxylatingRecipe> DECARBOXYLATING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "decarboxylating"),
            recipeType("decarboxylating"));

    public static final RecipeSerializer<DecarboxylatingRecipe> DECARBOXYLATING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "decarboxylating"),
            new DecarboxylatingRecipe.Serializer());

    public static final RecipeType<InfusingRecipe> INFUSING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infusing"),
            recipeType("infusing"));

    public static final RecipeSerializer<InfusingRecipe> INFUSING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infusing"),
            new InfusingRecipe.Serializer());

    /** What the Hemp Press turns into what — the third machine recipe type. See {@link PressingRecipe}. */
    public static final RecipeType<PressingRecipe> PRESSING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "pressing"),
            recipeType("pressing"));

    public static final RecipeSerializer<PressingRecipe> PRESSING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "pressing"),
            new PressingRecipe.Serializer());

    /** What the Hemp Brake parts a stalk into. See {@link BreakingRecipe}. */
    public static final RecipeType<BreakingRecipe> BREAKING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "breaking"),
            recipeType("breaking"));

    public static final RecipeSerializer<BreakingRecipe> BREAKING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "breaking"),
            new BreakingRecipe.Serializer());

    /** What the Mortar Trough mixes a batch into. See {@link MixingRecipe}. */
    public static final RecipeType<MixingRecipe> MIXING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "mixing"),
            recipeType("mixing"));

    public static final RecipeSerializer<MixingRecipe> MIXING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "mixing"),
            new MixingRecipe.Serializer());

    /**
     * What the Sifting Box takes and how far each piece moves its screen. The box is a vessel, not a machine,
     * and has no screen or slot; its rates are recipes so a datapack or a pack script can set them and a
     * recipe viewer can read them. See {@link SiftingRecipe}.
     */
    public static final RecipeType<SiftingRecipe> SIFTING_TYPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting"),
            recipeType("sifting"));

    public static final RecipeSerializer<SiftingRecipe> SIFTING = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting"),
            new SiftingRecipe.Serializer());

    /**
     * A bare {@code RecipeType}, ready to be registered.
     *
     * <p><b>{@code RecipeType.register} cannot be used here</b>: it builds its own id with
     * {@code ResourceLocation.withDefaultNamespace}, so a namespaced string arrives as the
     * <em>path</em> and the game refuses it — {@code Non [a-z0-9/._-] character in path of location:
     * minecraft:hempdustry:decarboxylating}, thrown at class-load before anything else runs. All the
     * method adds over this is the {@code toString}, which is worth keeping for a crash report.
     */
    private static <T extends net.minecraft.world.item.crafting.Recipe<?>> RecipeType<T> recipeType(String path) {
        String name = Hempdustry.MOD_ID + ":" + path;
        return new RecipeType<>() {
            @Override
            public String toString() {
                return name;
            }
        };
    }

    public static void registerRecipes() {
        Hempdustry.LOGGER.info("Registering Recipe Serializers for " + Hempdustry.MOD_ID);
        Services.EVENTS.onServerStarted(DecarboxylatingRecipe::reportOverrides);
    }
}

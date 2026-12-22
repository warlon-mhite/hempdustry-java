package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.templates.Hook;
import com.mojang.datafixers.types.templates.Product;
import com.mojang.datafixers.types.templates.Sum;
import com.mojang.datafixers.types.templates.Tag;
import com.mojang.datafixers.types.templates.TypeTemplate;
import java.util.function.Supplier;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.util.datafix.schemas.V1460;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tells vanilla's data fixer that a Stash Jar carried in a world from before Minecraft 1.20.5 holds item stacks.
 *
 * <p>Minecraft 1.20.1 has no data components: the mod's build for it keeps a carried jar's buds in the stack's tag,
 * under {@code hempdustry:stash_contents}, each in that version's shape ({@code id}, {@code Count}, {@code tag}).
 * {@code ItemStackComponentizationFixMixin} moves the list to the component of the same id, but the stacks inside
 * went along as they were: this version reads an entry's {@code id} and nothing of its {@code tag}, so forty Top
 * Shelf buds came up as forty plain ones. Typed in the tag, as vanilla types a bundle's {@code Items}, every bud goes
 * through every fix by itself.
 *
 * <h2>Why here</h2>
 *
 * Schema 1460 is the last one that describes a stack with a tag; the later ones up to the componentization ask it
 * again and keep its answer. It builds the shape in place, with no method of its own to add to, so the shape is
 * opened as it is registered: the field named {@code tag} gets one more field, and nothing else of it changes.
 *
 * <p>{@code remap = false} because both methods are DFU's, not Minecraft's, and have no mapping.
 */
@Mixin(V1460.class)
public class OldItemTagSchemaMixin {
    @WrapOperation(method = "registerTypes", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/mojang/datafixers/schemas/Schema;registerType(ZLcom/mojang/datafixers/DSL$TypeReference;Ljava/util/function/Supplier;)V"))
    private void hempdustry$typeStashContents(Schema schema, boolean recursive, DSL.TypeReference type,
                                              Supplier<TypeTemplate> shape, Operation<Void> original) {
        original.call(schema, recursive, type, type == References.ITEM_STACK
                ? (Supplier<TypeTemplate>) () -> hempdustry$withStash(shape.get(), schema) : shape);
    }

    /** {@code shape} with a Stash Jar's list named in its {@code tag}, wherever in the shape that field is. */
    @Unique
    private static TypeTemplate hempdustry$withStash(TypeTemplate shape, Schema schema) {
        return switch (shape) {
            case Hook hook -> new Hook(hempdustry$withStash(hook.element(), schema), hook.preRead(), hook.postWrite());
            case Product both -> new Product(hempdustry$withStash(both.f(), schema), hempdustry$withStash(both.g(), schema));
            case Sum either -> new Sum(hempdustry$withStash(either.f(), schema), hempdustry$withStash(either.g(), schema));
            case Tag field when field.name().equals("tag") -> DSL.field("tag", DSL.optionalFields("hempdustry:stash_contents",
                    DSL.list(DSL.optionalFields("item", References.ITEM_STACK.in(schema))), field.element()));
            default -> shape;
        };
    }
}

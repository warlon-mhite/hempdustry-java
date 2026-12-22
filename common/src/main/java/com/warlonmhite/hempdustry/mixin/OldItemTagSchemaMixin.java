package com.warlonmhite.hempdustry.mixin;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.templates.TypeTemplate;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.util.datafix.schemas.V99;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells vanilla's data fixer that a Stash Jar carried in a world from before Minecraft 1.20.5 holds item stacks.
 *
 * <p>Minecraft 1.20.1 has no data components: the mod's build for it keeps a carried jar's buds in the stack's tag,
 * under {@code hempdustry:stash_contents}, each in that version's shape ({@code id}, {@code Count}, {@code tag}).
 * {@code ItemStackComponentizationFixMixin} moves the list to the component of the same id, but the stacks inside
 * went along as they were: this version reads an entry's {@code id} and nothing of its {@code tag}, so forty Top
 * Shelf buds came up as forty plain ones. {@link ItemComponentsSchemaMixin} is too late for them, since it names the
 * component, which exists only after that fix. Typed in the tag, as vanilla types a bundle's {@code Items}, every bud
 * goes through every fix by itself.
 *
 * <h2>Why here</h2>
 *
 * Every schema that describes a stack with a tag (99 to 1460) builds the tag's shape by calling
 * {@code V99.itemStackTag}, and the later ones up to the componentization keep it.
 */
@Mixin(V99.class)
public class OldItemTagSchemaMixin {
    @Inject(method = "itemStackTag", at = @At("RETURN"), cancellable = true)
    private static void hempdustry$typeStashContents(Schema schema, CallbackInfoReturnable<TypeTemplate> cir) {
        cir.setReturnValue(DSL.optionalFields("hempdustry:stash_contents",
                DSL.list(DSL.optionalFields("item", References.ITEM_STACK.in(schema))), cir.getReturnValue()));
    }
}

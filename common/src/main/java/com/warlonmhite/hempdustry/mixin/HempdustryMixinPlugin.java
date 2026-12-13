package com.warlonmhite.hempdustry.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Adds the mixins into another mod only when that mod is there. Listed in the config, a mixin whose target
 * class is missing makes Mixin warn on every start ("Error loading class"); added here, it is never looked
 * at without its mod. The check reads the target's class file as a resource, so nothing is loaded early.
 */
public final class HempdustryMixinPlugin implements IMixinConfigPlugin {

    /** A mixin into another mod, and the class file it targets. */
    private record Optional(String mixin, String target) {
    }

    private static final List<Optional> OPTIONAL = List.of(
            new Optional("CreateCrafterMixin",
                    "com/simibubi/create/content/kinetics/crafter/RecipeGridHandler.class"),
            new Optional("RefinedStoragePatternMixin",
                    "com/refinedmods/refinedstorage/common/autocrafting/PatternResolver.class"));

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        ClassLoader loader = HempdustryMixinPlugin.class.getClassLoader();
        List<String> present = new ArrayList<>();
        for (Optional optional : OPTIONAL) {
            if (loader.getResource(optional.target()) != null) {
                present.add(optional.mixin());
            }
        }
        return present;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

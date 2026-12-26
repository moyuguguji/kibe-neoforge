package io.github.lucaargolo.kibe.mixin;

import net.minecraft.recipe.RawShapedRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RawShapedRecipe.class)
public interface RawShapedRecipeAccessor {

    @Invoker("matches")
    boolean kibe$matches(CraftingRecipeInput input, boolean mirrored);

}

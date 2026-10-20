package nexi.mixin.client;

import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import nexi.client.overlay.RecipeBookAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Native position follows recipe-book movement and resize; never hardcode inventory-specific offsets. */
@Mixin(AbstractRecipeBookScreen.class)
abstract class RecipeBookScreenMixin implements RecipeBookAccess {
    @Override @Invoker("getRecipeBookButtonPosition") public abstract ScreenPosition nexi$recipeBookButtonPosition();
}

package nexi.mixin.client;

import net.minecraft.client.ClientRecipeBook;
import nexi.client.recipe.RecipeCatalog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Limited servers unlock/remove recipe-book entries without sending a NeoForge recipe-map revision. */
@Mixin(ClientRecipeBook.class)
abstract class ClientRecipeBookMixin {
    @Inject(method = "rebuildCollections", at = @At("TAIL"))
    private void nexi$bookChanged(CallbackInfo callback) { RecipeCatalog.invalidate(); }
}

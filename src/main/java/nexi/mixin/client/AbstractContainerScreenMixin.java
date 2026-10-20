package nexi.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import nexi.client.overlay.InventorySidebar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractContainerScreen.class, AbstractRecipeBookScreen.class})
public abstract class AbstractContainerScreenMixin {
    /**
     * Cancelling only sidebar presses misses a drag that began in a native slot and ends over the index.
     * Treating that release as inside space lets vanilla reset drag state while keeping the carried stack.
     */
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void nexi$includeSidebar(double mouseX, double mouseY, int left, int top,
            CallbackInfoReturnable<Boolean> callback) {
        if (InventorySidebar.contains((AbstractContainerScreen<?>) (Object) this, mouseX, mouseY)) {
            callback.setReturnValue(false);
        }
    }
}

package nexi.mixin.client;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import nexi.client.overlay.InventorySidebar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    @Shadow private boolean hasClickedOutside;

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void nexi$includeSidebar(double mouseX, double mouseY, int left, int top,
            CallbackInfoReturnable<Boolean> callback) {
        if (InventorySidebar.contains((CreativeModeInventoryScreen) (Object) this, mouseX, mouseY)) {
            // Creative inventory also stores this decision for its drop handler; the return alone would
            // leave a stale outside flag from an earlier gesture even though this release is inside.
            this.hasClickedOutside = false;
            callback.setReturnValue(false);
        }
    }
}

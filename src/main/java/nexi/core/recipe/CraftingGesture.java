package nexi.core.recipe;

import nexi.core.recipe.CraftingTakePlan.Destination;

/** Explicit craft gestures never replace the existing plain/Ctrl/Shift fill actions. */
public record CraftingGesture(Destination destination, boolean all) {
    public static CraftingGesture mouse(int button, boolean alt, boolean shift, boolean control, boolean enabled) {
        if (!enabled || !alt || button < 0 || button > 1) return null;
        return new CraftingGesture(button == 0 ? Destination.INVENTORY : Destination.CURSOR, shift && !control);
    }
}

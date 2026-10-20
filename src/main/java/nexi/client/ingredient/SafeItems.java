package nexi.client.ingredient;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.Nexi;

/** A bad model extraction disables that exact native variant until reload, not the whole viewer. */
public final class SafeItems {
    private static final Set<ItemResource> failed = new HashSet<>();
    private SafeItems() {}
    public static void clear() { failed.clear(); }
    public static void draw(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, boolean decorations) {
        if (stack.isEmpty()) return;
        var identity = ItemResource.of(stack);
        if (!failed.contains(identity)) {
            graphics.pose().pushMatrix();
            try {
                graphics.item(stack, x, y);
                if (decorations) graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
                return;
            } catch (RuntimeException | LinkageError exception) {
                failed.add(identity);
                Nexi.LOGGER.warn("NEXI disabled failed item model until reload: {}", identity, exception);
                nexi.client.ViewerDiagnostics.failure("item model " + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()), exception);
            } finally { graphics.pose().popMatrix(); }
        }
        graphics.text(Minecraft.getInstance().font, "?", x + 5, y + 4, 0xFFFF55FF);
    }
}

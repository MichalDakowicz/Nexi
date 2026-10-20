package nexi.client.search;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.catalog.ItemCatalog;
import nexi.client.compat.WorkspaceScreens;
import nexi.client.recipe.RecipeOverlay;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.search.SearchDocument;

/** Read-only native-slot tint. Virtual grids/covered embedded panes retain their own rendering and actions. */
public final class SearchHighlights {
    private record Visible(Slot slot, SearchDocument document) {}
    private SearchHighlights() {}

    public static void render(Screen screen, GuiGraphicsExtractor graphics) {
        if (!SearchController.highlighting() || SearchController.feedback().fatal() || RecipeOverlay.isOpen(screen)
                || !(screen instanceof AbstractContainerScreen<?> container) || !SearchController.query().hasTerms()) return;
        var excluded = WorkspaceScreens.exclusions(screen);
        var visible = new ArrayList<Visible>();
        Map<ItemResource, SearchDocument> documents = new HashMap<>();
        for (var slot : container.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem()) continue;
            var bounds = new Bounds(container.getLeftPos() + slot.x, container.getTopPos() + slot.y, 16, 16);
            if (bounds.x() < 0 || bounds.y() < 0 || bounds.x() + 16 > screen.width || bounds.y() + 16 > screen.height
                    || excluded.stream().anyMatch(bounds::intersects)) continue;
            try {
                // Rebuild only visible distinct stacks for this frame. Dynamic native tooltips/tags stay current,
                // and no registry or menu snapshot survives a close/reload/world change in this helper.
                var document = documents.computeIfAbsent(ItemResource.of(slot.getItem()),
                        ignored -> ItemCatalog.describe(Minecraft.getInstance(), slot.getItem()));
                visible.add(new Visible(slot, document));
            } catch (RuntimeException exception) {
                // A broken custom tooltip cannot break inventory rendering or turn a visual into an action.
            }
        }
        var matches = SearchController.query().scan(visible, Visible::document);
        if (matches.issue().fatal()) return;
        var selected = new HashSet<>(matches.items());
        graphics.nextStratum();
        for (var entry : visible) {
            int x = container.getLeftPos() + entry.slot().x, y = container.getTopPos() + entry.slot().y;
            graphics.fill(x, y, x + 16, y + 16, selected.contains(entry) ? 0x50FFDD55 : 0x99000000);
        }
    }
}

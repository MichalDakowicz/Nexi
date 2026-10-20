package nexi.client.recipe;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.library.SavedItems;
import nexi.core.recipe.CraftingPlanEntries;
import nexi.core.recipe.InventoryMaterialPlan;
import org.jspecify.annotations.Nullable;

/** One explicit, session-only crafting tree. Contains no menu/screen references or persistent entries. */
public final class CraftingPlan {
    private static @Nullable RecipeTreeModel active;
    private static @Nullable ClientLevel level;
    private static InventoryMaterialPlan.@Nullable Result<ItemResource> displayed;
    private static List<SavedItems.Display> entries = List.of();
    private static int revision;

    private CraftingPlan() {}

    static boolean active(RecipeTreeModel model) { return active == model; }

    static void toggle(RecipeTreeModel model) {
        if (active == model) clear();
        else {
            active = model;
            level = Minecraft.getInstance().level;
            displayed = null;
            revision++;
            refresh();
        }
    }

    public static void clear() {
        active = null;
        level = null;
        displayed = null;
        entries = List.of();
        revision++;
    }

    public static int revision() { refresh(); return revision; }
    public static List<SavedItems.Display> entries() { refresh(); return entries; }

    private static void refresh() {
        if (active == null) return;
        if (level != Minecraft.getInstance().level || Minecraft.getInstance().player == null) {
            clear();
            return;
        }
        if (active.revision() != RecipeCatalog.revision() || active.defaultsChanged()) active.refresh(RecipeCatalog.build());
        var progress = active.progress();
        if (displayed == progress) return;
        displayed = progress;
        var root = progress.nodes().get(active.plan().root());
        if (active.stockKnown() && root != null && root.remaining() == 0) {
            clear();
            return;
        }
        boolean known = active.stockKnown();
        entries = CraftingPlanEntries.create(active.plan(), progress).stream().map(entry -> known ? entry
                : new CraftingPlanEntries.Entry<>(entry.resource(), entry.recipe(), entry.total(), entry.remaining(),
                        entry.batches(), 0, CraftingPlanEntries.State.UNRESOLVED, entry.estimated())).map(entry -> new SavedItems.Display(
                entry.resource().toStack(), entry.recipe().orElse(null), false, entry)).toList();
        revision++;
    }
}

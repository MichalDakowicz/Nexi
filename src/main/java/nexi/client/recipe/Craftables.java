package nexi.client.recipe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.library.SavedItems;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.IncrementalFilter;
import nexi.recipe.CraftingTransfer.Status;
import org.jspecify.annotations.Nullable;

/** Incremental read-only native handler previews. Merely opening this page never requests station routing. */
public final class Craftables {
    private record Candidate(RecipeView recipe, int output, SavedItems.Display display) {}
    private static @Nullable Screen owner;
    private static @Nullable ClientLevel level;
    private static RecipeCatalog.@Nullable Snapshot catalog;
    private static List<Candidate> candidates = List.of();
    private static final IncrementalFilter<Candidate> scan = new IncrementalFilter<>();
    private static List<SavedItems.Display> entries = List.of();
    private static final EnumMap<RecipeView.Kind, List<Supply<ItemResource>>> stock = new EnumMap<>(RecipeView.Kind.class);
    private static int recipeRevision = -1;
    private static int revision;
    private static int menuState;
    private static long nextCheck;
    private static long lastPass;
    private static long lastSlice;

    private Craftables() {}

    public static void clear() {
        owner = null;
        level = null;
        catalog = null;
        candidates = List.of();
        entries = List.of();
        scan.restart(List.of(), false);
        stock.clear();
        recipeRevision = -1;
        lastSlice = 0;
        nextCheck = 0;
        revision++;
    }

    public static void close(Screen screen) { if (owner == screen) clear(); }

    public static int revision(Screen screen) { refresh(screen); return revision; }
    public static List<SavedItems.Display> entries() { return entries; }
    public static boolean scanning() { return scan.scanning(); }

    private static void refresh(Screen screen) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null) { clear(); return; }
        if (owner != screen || level != client.level || recipeRevision != RecipeCatalog.revision()) {
            clear();
            owner = screen;
            level = client.level;
            catalog = RecipeCatalog.build();
            recipeRevision = RecipeCatalog.revision();
            var source = new ArrayList<Candidate>();
            for (var recipe : catalog.recipes()) {
                if (recipe.informational()) continue;
                if (RecipeCatalog.transferRecipe(recipe.id()) == null) continue;
                for (int index = 0; index < recipe.result().stacks().size(); index++) source.add(new Candidate(recipe, index,
                        new SavedItems.Display(recipe.result().stacks().get(index).copy(), recipe.id(), false)));
            }
            candidates = List.copyOf(source);
            scan.restart(candidates, false);
        }
        long now = System.nanoTime();
        if (now >= nextCheck) {
            var current = new EnumMap<RecipeView.Kind, List<Supply<ItemResource>>>(RecipeView.Kind.class);
            for (var recipe : catalog.recipes()) {
                if (recipe.informational()) continue;
                if (current.containsKey(recipe.kind())) continue;
                try { current.put(recipe.kind(), List.copyOf(RecipeAvailability.stock(recipe))); }
                catch (RuntimeException exception) { current.put(recipe.kind(), List.of()); }
            }
            int state = client.player.containerMenu.getStateId();
            // Menu state also catches carried-stack/permission-sensitive previews that a stock-only
            // comparison misses. A completed pass is periodically rechecked for external handler state.
            boolean changed = !stock.equals(current) || menuState != state;
            if (changed || !scanning() && now - lastPass > 2_000_000_000L) {
                stock.clear();
                stock.putAll(current);
                menuState = state;
                scan.restart(candidates, !changed);
                if (candidates.isEmpty()) lastPass = now;
                if (changed) entries = List.of();
                revision++;
            }
            nextCheck = now + 500_000_000L;
        }
        // Hit testing/rendering can query a sidebar repeatedly in one frame. Spend one short slice,
        // rather than restarting a whole catalog scan from every access or blocking a large mod pack.
        if (!scanning() || now - lastSlice < 8_000_000L) return;
        lastSlice = now;
        int checked = 0;
        long deadline = now + 2_000_000L;
        while (scanning() && checked++ < 12 && System.nanoTime() < deadline) {
            scan.step(1, candidate -> RecipeFiller.status(screen, candidate.recipe(), candidate.output()) == Status.READY);
        }
        if (!scanning()) lastPass = now;
        var replacement = scan.publish().stream().map(Candidate::display).toList();
        if (!entries.equals(replacement)) { entries = replacement; revision++; }
    }
}

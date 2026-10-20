package nexi.client.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import nexi.api.client.NexiPlugin;
import nexi.api.client.NexiRegistry;
import nexi.api.client.ScreenHooks;
import nexi.client.ingredient.Ingredients;
import nexi.core.ingredient.IngredientValue;
import nexi.core.grid.SidebarLayout.Bounds;
import vpipes.client.screen.VPFilterScreen;
import vpipes.settings.VPFilterSpec;

/** Only loaded when Vanilla Pipes is installed. Its native packet validates menu, slot and filter edit. */
final class VPipesPlugin implements NexiPlugin, ScreenHooks {
    @Override public String id() { return "nexi:vanilla_pipes"; }
    @Override public void register(NexiRegistry registry) { registry.screens(this); }
    @Override public boolean supports(Screen screen) { return screen instanceof VPFilterScreen; }
    @Override public List<Bounds> exclusions(Screen screen) {
        var filter = (VPFilterScreen) screen;
        return List.of(new Bounds(filter.getLeftPos(), filter.getTopPos(), filter.getImageWidth(), filter.getImageHeight()));
    }
    @Override public List<IngredientTarget> ingredientTargets(Screen screen, IngredientValue value) {
        var item = Ingredients.asItem(value);
        var fluid = Ingredients.asFluid(value);
        if (item.isEmpty() && fluid.isEmpty()) return List.of();
        // Preserve item components; bucket items stay items. Explicit fluid drags populate fluid filters.
        var entry = fluid.isEmpty() ? new VPFilterSpec.Entry(ItemResource.of(item), FluidResource.EMPTY, "")
                : new VPFilterSpec.Entry(ItemResource.EMPTY, FluidResource.of(fluid), "");
        var filter = (VPFilterScreen) screen;
        List<IngredientTarget> targets = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            int index = slot;
            var area = filter.ghostArea(slot);
            targets.add(new IngredientTarget(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()),
                    candidate -> Ingredients.matches(value, candidate), ignored -> filter.ghost(index, entry)));
        }
        return List.copyOf(targets);
    }
    @Override public IngredientValue hoveredIngredient(Screen screen, double x, double y) {
        var filter = (VPFilterScreen) screen;
        for (int slot = 0; slot < 9; slot++) {
            var area = filter.ghostArea(slot);
            if (!new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()).contains(x, y)) continue;
            var entry = filter.getMenu().spec().entries().get(slot);
            if (!entry.fluid().isEmpty()) return Ingredients.fluid(entry.fluid().toStack(1000));
            if (!entry.item().isEmpty()) return Ingredients.item(entry.item().toStack());
        }
        return null;
    }
}

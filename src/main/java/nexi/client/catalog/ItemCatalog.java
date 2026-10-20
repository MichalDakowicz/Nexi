package nexi.client.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import nexi.Nexi;
import nexi.core.search.SearchDocument;

/**
 * Snapshots are shared within a client level and reload revision. All invalidation drops decoded stacks,
 * translated tooltips and creative variants together; screen changes no longer rerun mod callbacks.
 */
public final class ItemCatalog {
    private static List<Entry> cached = List.of();
    private static net.minecraft.client.multiplayer.ClientLevel cachedLevel;
    private static int cachedRevision = -1;
    private static nexi.client.library.LibraryConfig.IndexSource cachedSource;
    private static boolean building;
    private static boolean cachedFluids;
    private static nexi.core.ingredient.FluidUnits cachedUnits;
    private ItemCatalog() {}

    public static void invalidate() {
        cached = List.of();
        cachedLevel = null;
        cachedRevision = -1;
        cachedSource = null;
    }

    public static List<Entry> build(Minecraft client) {
        var connection = client.getConnection();
        if (client.level == null || client.player == null || connection == null) {
            invalidate();
            return List.of();
        }
        var source = nexi.client.library.LibraryConfig.INDEX_SOURCE.get();
        boolean fluids = nexi.client.library.LibraryConfig.INDEX_FLUIDS.get();
        if (cachedSource != null && (cachedSource != source || cachedFluids != fluids || cachedUnits != nexi.client.library.LibraryConfig.FLUID_UNITS.get())) nexi.client.recipe.RecipeCatalog.invalidate();
        int revision = nexi.client.recipe.RecipeCatalog.revision();
        if (cachedLevel == client.level && cachedRevision == revision && cachedSource == source) return cached;
        if (building) throw new IllegalStateException("Cannot recursively build the NEXI item catalog during registration");
        building = true;
        try { return nexi.client.ViewerDiagnostics.task("ingredient index", () -> rebuild(client, source, revision)); }
        finally { building = false; }
    }

    private static List<Entry> rebuild(Minecraft client, nexi.client.library.LibraryConfig.IndexSource source, int revision) {
        var connection = client.getConnection();
        Set<ItemStack> candidates = ItemStackLinkedSet.createTypeAndComponentsSet();
        Set<Item> representedItems = new HashSet<>();
        var parameters = new CreativeModeTab.ItemDisplayParameters(
                connection.enabledFeatures(), false, client.level.registryAccess());

        // Search-tab entries retain potion, book and modded component variants that one default stack per
        // registry id would collapse. A broken tab must not stop the remaining tabs or registry fallback.
        for (CreativeModeTab tab : source == nexi.client.library.LibraryConfig.IndexSource.CREATIVE
                ? CreativeModeTabs.allTabs() : List.<CreativeModeTab>of()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                continue;
            }
            try {
                tab.buildContents(parameters);
                for (ItemStack stack : tab.getSearchTabDisplayItems()) {
                    addCandidate(candidates, representedItems, stack);
                }
            } catch (Exception exception) {
                Nexi.LOGGER.warn("NEXI could not index creative tab {}", tab.getDisplayName().getString(), exception);
            }
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (!representedItems.contains(item) && item.requiredFeatures().isSubsetOf(connection.enabledFeatures())) {
                try {
                    addCandidate(candidates, representedItems, item.getDefaultInstance());
                } catch (Exception exception) {
                    Nexi.LOGGER.warn("NEXI could not index item {}", BuiltInRegistries.ITEM.getKey(item), exception);
                }
            }
        }

        List<Entry> entries = new ArrayList<>();
        Map<String, String> modNames = new HashMap<>();
        List<ItemStack> ordered = new ArrayList<>(candidates);
        nexi.client.integration.NexiPlugins.index(ordered);
        nexi.client.data.ViewerResources.editIndex(ordered);
        for (ItemStack stack : ordered) {
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            try {
                if (!stack.getItem().requiredFeatures().isSubsetOf(connection.enabledFeatures())
                        || stack.typeHolder().is(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS)
                        || stack.getItem() instanceof BlockItem blockItem
                        && blockItem.getBlock().defaultBlockState().is(Tags.Blocks.HIDDEN_FROM_RECIPE_VIEWERS)) {
                    continue;
                }
                String modName = modNames.computeIfAbsent(id.getNamespace(), namespace -> ModList.get()
                        .getModContainerById(namespace).map(container -> container.getModInfo().getDisplayName())
                        .orElse(namespace));
                List<String> tooltip;
                try {
                    tooltip = stack.getTooltipLines(Item.TooltipContext.of(client.level, client.player),
                                    client.player, TooltipFlag.NORMAL).stream().skip(1).map(line -> line.getString()).toList();
                } catch (Exception exception) {
                    Nexi.LOGGER.warn("NEXI could not read tooltip for {}", id, exception);
                    tooltip = List.of();
                }
                var document = new SearchDocument(id.toString(), stack.getHoverName().getString(), modName,
                        stack.typeHolder().tags().map(tag -> tag.location().toString()).toList(), tooltip,
                        nexi.client.data.ViewerResources.aliases(stack));
                entries.add(new Entry(stack.copy(), document));
            } catch (Exception exception) {
                Nexi.LOGGER.warn("NEXI could not describe item {}", id, exception);
                nexi.client.ViewerDiagnostics.failure("item " + id, exception);
            }
        }
        if (nexi.client.library.LibraryConfig.INDEX_FLUIDS.get()) {
            var hidden = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID,
                    net.minecraft.resources.Identifier.parse("c:hidden_from_recipe_viewers"));
            Set<net.minecraft.world.level.material.Fluid> fluids = new HashSet<>();
            for (var fluid : BuiltInRegistries.FLUID) {
                if (fluid == net.minecraft.world.level.material.Fluids.EMPTY) continue;
                if (fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing) fluid = flowing.getSource();
                if (!fluids.add(fluid) || fluid.builtInRegistryHolder().is(hidden)) continue;
                try {
                    var value = nexi.client.ingredient.Ingredients.fluid(new net.neoforged.neoforge.fluids.FluidStack(fluid, 1000));
                    entries.add(new Entry(ItemStack.EMPTY, nexi.client.ingredient.Ingredients.describe(value), value));
                } catch (RuntimeException exception) {
                    Nexi.LOGGER.warn("NEXI could not index fluid {}", BuiltInRegistries.FLUID.getKey(fluid), exception);
                }
            }
        }
        Set<nexi.core.ingredient.IngredientValue> custom = new HashSet<>();
        for (var value : nexi.client.integration.NexiPlugins.ingredientIndex()) {
            if (custom.add(value) && nexi.client.ingredient.Ingredients.available(value)) {
                try { entries.add(new Entry(ItemStack.EMPTY, nexi.client.ingredient.Ingredients.describe(value), value)); }
                catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not describe ingredient {}", value.type(), exception); }
            }
        }
        nexi.client.integration.NexiPlugins.editIngredients(entries);
        entries.removeIf(entry -> nexi.client.library.SavedHidden.hidden(entry.value()));
        cachedFluids = nexi.client.library.LibraryConfig.INDEX_FLUIDS.get();
        cachedUnits = nexi.client.library.LibraryConfig.FLUID_UNITS.get();
        cachedLevel = client.level;
        cachedRevision = revision;
        cachedSource = source;
        cached = List.copyOf(entries);
        return cached;
    }

    private static void addCandidate(Set<ItemStack> candidates, Set<Item> representedItems, ItemStack stack) {
        if (!stack.isEmpty()) {
            candidates.add(stack.copyWithCount(1));
            representedItems.add(stack.getItem());
        }
    }

    /** Current native-slot document, including exact name/components through vanilla tooltip hooks. */
    public static SearchDocument describe(Minecraft client, ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String modName = ModList.get().getModContainerById(id.getNamespace())
                .map(container -> container.getModInfo().getDisplayName()).orElse(id.getNamespace());
        List<String> tooltip;
        try {
            tooltip = stack.getTooltipLines(Item.TooltipContext.of(client.level, client.player), client.player, TooltipFlag.NORMAL)
                    .stream().skip(1).map(line -> line.getString()).toList();
        } catch (RuntimeException exception) {
            // Highlighting runs each frame. Keep usable names/tags without flooding logs for a broken tooltip.
            tooltip = List.of();
        }
        return new SearchDocument(id.toString(), stack.getHoverName().getString(), modName,
                stack.typeHolder().tags().map(tag -> tag.location().toString()).toList(), tooltip,
                nexi.client.data.ViewerResources.aliases(stack));
    }

    /** The stack belongs to this client snapshot; consumers must not mutate it. */
    public record Entry(ItemStack stack, SearchDocument document,
            nexi.core.ingredient.@org.jspecify.annotations.Nullable IngredientValue ingredient,
            nexi.client.library.SavedItems.@org.jspecify.annotations.Nullable Display saved) {
        public Entry(ItemStack stack, SearchDocument document) { this(stack, document, null); }
        public Entry(ItemStack stack, SearchDocument document, nexi.core.ingredient.@org.jspecify.annotations.Nullable IngredientValue ingredient) { this(stack, document, ingredient, null); }
        public static Entry saved(nexi.client.library.SavedItems.Display saved) {
            return new Entry(saved.stack(), nexi.client.ingredient.Ingredients.describe(saved.value()), saved.ingredient(), saved);
        }
        public nexi.core.ingredient.IngredientValue value() {
            return this.ingredient != null ? this.ingredient : nexi.client.ingredient.Ingredients.item(this.stack);
        }
        public void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y) {
            if (this.ingredient == null) nexi.client.ingredient.SafeItems.draw(graphics, this.stack, x, y, false);
            else nexi.client.ingredient.Ingredients.render(graphics, this.ingredient, x, y, 16, 16, 0);
        }
        public void tooltip(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y) {
            if (this.ingredient == null) graphics.setTooltipForNextFrame(Minecraft.getInstance().font,
                    nexi.client.ingredient.Ingredients.appendMod(net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(), this.stack), this.stack),
                    this.stack.getTooltipImage(), this.stack, x, y, this.stack.get(net.minecraft.core.component.DataComponents.TOOLTIP_STYLE));
            else graphics.setTooltipForNextFrame(Minecraft.getInstance().font,
                    nexi.client.ingredient.Ingredients.tooltip(this.ingredient), java.util.Optional.empty(), x, y);
        }
    }
}

package nexi.client.recipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MaterialPlan;
import nexi.core.recipe.MaterialPlan.Choice;
import nexi.core.recipe.MaterialPlan.Formula;
import nexi.core.recipe.MaterialPlan.Part;
import nexi.core.recipe.MaterialPlan.Reason;
import nexi.core.recipe.StockPreference;
import nexi.core.recipe.InventoryMaterialPlan;
import nexi.core.recipe.RecipeEffects;
import nexi.core.recipe.VariantChoice;
import nexi.core.library.RecipeDefaults;
import nexi.client.library.SavedRecipeDefaults;
import org.jspecify.annotations.Nullable;

/** Client snapshot adapter. Native recipe predicates and assembly validate every deterministic route. */
final class RecipeTreeModel {
    private record Route(RecipeView view, ItemStack output) {}
    private record IngredientKey(ItemResource output, String recipe, int slot) {}
    record RouteOption(String id, RecipeView.Kind kind, ItemStack output, boolean selected) {}
    record InputOption(int slot, ItemResource selected, List<ItemResource> alternatives) {}

    private final String rootId;
    private final ItemResource root;
    private final Map<ItemResource, List<Route>> routes = new LinkedHashMap<>();
    private final Map<ItemResource, String> selected = new HashMap<>();
    private final Set<ItemResource> raw = new HashSet<>();
    private final Map<IngredientKey, ItemResource> ingredients = new HashMap<>();
    private final Map<ItemResource, Choice<ItemResource>> resolved = new HashMap<>();
    private final Map<ItemResource, MaterialPlan.Plan<ItemResource>> costPreviews = new HashMap<>();
    private List<Supply<ItemResource>> stock = List.of();
    private List<Supply<ItemResource>> progressStock = List.of();
    private @Nullable RecipeView stockRecipe;
    private java.lang.ref.WeakReference<Object> stockScreen = new java.lang.ref.WeakReference<>(null);
    private long nextStockCheck;
    private boolean stockKnown;
    private int revision = -1;
    private int defaultsRevision = -1;
    private long target;
    private MaterialPlan.Plan<ItemResource> plan;
    private InventoryMaterialPlan.Result<ItemResource> progress;

    RecipeTreeModel(RecipeView view, ItemStack output, RecipeCatalog.Snapshot catalog, boolean useDefaultRoot) {
        this.rootId = view.id();
        this.root = ItemResource.of(output);
        if (!useDefaultRoot) this.selected.put(this.root, view.id());
        this.target = Math.max(1, output.getCount());
        this.refresh(catalog);
    }

    void refresh(RecipeCatalog.Snapshot catalog) {
        this.routes.clear();
        RecipeView rootView = null;
        for (var view : catalog.recipes()) {
            if (!view.supportsTree()) continue;
            Set<ItemResource> seen = new HashSet<>();
            for (var output : view.result().stacks()) {
                ItemResource resource = ItemResource.of(output);
                if (!seen.add(resource)) continue;
                this.routes.computeIfAbsent(resource, ignored -> new ArrayList<>()).add(new Route(view, output.copy()));
                if (view.id().equals(this.rootId) && resource.equals(this.root)) rootView = view;
            }
        }
        var rootChoices = this.routes.getOrDefault(this.root, List.of());
        int selectedRoot = this.selectedIndex(this.root, rootChoices);
        this.stockRecipe = selectedRoot < 0 ? rootView : rootChoices.get(selectedRoot).view();
        this.readStock(false);
        this.stock = StockPreference.mostFirst(this.progressStock);
        this.revision = RecipeCatalog.revision();
        this.recalculate();
    }

    int revision() { return this.revision; }
    boolean defaultsChanged() { return this.defaultsRevision != SavedRecipeDefaults.revision(); }
    long target() { return this.target; }
    MaterialPlan.Plan<ItemResource> plan() { return this.plan; }
    boolean stockKnown() { return this.stockKnown; }

    InventoryMaterialPlan.Result<ItemResource> progress() {
        long now = System.nanoTime();
        Object screen = Minecraft.getInstance().gui.screen();
        if (now >= this.nextStockCheck || this.stockScreen.get() != screen) {
            var previous = this.progressStock;
            boolean known = this.stockKnown;
            this.readStock(true);
            if (!previous.equals(this.progressStock) || known != this.stockKnown) {
                this.progress = InventoryMaterialPlan.calculate(this.plan, this.progressStock);
            }
        }
        return this.progress;
    }

    private void readStock(boolean resolvedRoot) {
        this.stockScreen = new java.lang.ref.WeakReference<>(Minecraft.getInstance().gui.screen());
        this.nextStockCheck = System.nanoTime() + 250_000_000L;
        try {
            RecipeView view = this.stockRecipe;
            if (resolvedRoot && this.plan != null && !this.plan.nodes().isEmpty()) {
                var formula = this.plan.nodes().getFirst().choice().formula();
                if (formula.isPresent()) view = RecipeCatalog.bookmark(formula.get().id(), this.root.toStack());
            }
            this.stockKnown = view != null && Minecraft.getInstance().player != null;
            this.progressStock = this.stockKnown ? List.copyOf(RecipeAvailability.stock(view)) : List.of();
        } catch (RuntimeException exception) {
            // An unavailable optional host must show unknown availability, never a false ready state.
            this.stockKnown = false;
            this.progressStock = List.of();
        }
    }

    void target(long amount) {
        this.target = Math.clamp(amount, 1L, 1_000_000L);
        this.recalculate();
    }

    void cycle(ItemResource resource) {
        var choices = this.routes.getOrDefault(resource, List.of());
        if (choices.isEmpty()) return;
        int index = this.selectedIndex(resource, choices);
        this.raw.remove(resource);
        this.selected.put(resource, choices.get((index + 1) % choices.size()).view().id());
        this.recalculate();
    }

    void toggleRaw(ItemResource resource) {
        if (!this.raw.add(resource)) this.raw.remove(resource);
        this.recalculate();
    }

    int choices(ItemResource resource) { return this.routes.getOrDefault(resource, List.of()).size(); }

    List<RouteOption> recipeOptions(ItemResource resource) {
        var choices = this.routes.getOrDefault(resource, List.of());
        int selected = this.selectedIndex(resource, choices);
        var result = new ArrayList<RouteOption>();
        for (int index = 0; index < choices.size(); index++) {
            var route = choices.get(index);
            result.add(new RouteOption(route.view().id(), route.view().kind(), route.output(), index == selected && !this.raw.contains(resource)));
        }
        return List.copyOf(result);
    }

    @Nullable RecipeView recipe(ItemResource resource) {
        var choice = this.resolved.get(resource);
        if (choice != null && choice.formula().isPresent()) return RecipeCatalog.bookmark(choice.formula().get().id(), resource.toStack());
        var choices = this.routes.getOrDefault(resource, List.of());
        int index = this.selectedIndex(resource, choices);
        return this.raw.contains(resource) || index < 0 ? null : choices.get(index).view();
    }

    MaterialPlan.Plan<ItemResource> costs(ItemResource resource) {
        return this.costPreviews.computeIfAbsent(resource, root -> {
            var choice = this.resolved.get(root);
            long amount = choice == null ? 1 : choice.formula().map(Formula::count).orElse(1L);
            return MaterialPlan.calculate(root, amount, item -> this.resolved.getOrDefault(item, Choice.blocked(Reason.UNSUPPORTED)));
        });
    }

    void select(ItemResource resource, @Nullable String recipe) {
        if (recipe == null) this.raw.add(resource);
        else {
            if (this.routes.getOrDefault(resource, List.of()).stream().noneMatch(route -> route.view().id().equals(recipe))) return;
            this.raw.remove(resource);
            this.selected.put(resource, recipe);
        }
        this.recalculate();
    }

    List<InputOption> inputOptions(ItemResource resource) {
        var view = this.recipe(resource);
        var holder = view == null ? null : RecipeCatalog.transferRecipe(view.id());
        if (holder == null || holder.value().placementInfo().isImpossibleToPlace()) return List.of();
        var placement = holder.value().placementInfo();
        var result = new ArrayList<InputOption>();
        for (int slot = 0; slot < placement.slotsToIngredientIndex().size(); slot++) {
            int index = placement.slotsToIngredientIndex().getInt(slot);
            if (index < 0) continue;
            var ingredient = placement.ingredients().get(index);
            var options = this.candidates(ingredient);
            var chosen = this.ingredients.get(new IngredientKey(resource, view.id(), slot));
            if (chosen == null && !options.isEmpty()) chosen = options.getFirst();
            if (chosen != null) result.add(new InputOption(slot, chosen, options));
        }
        return List.copyOf(result);
    }

    void selectIngredient(ItemResource resource, int slot, ItemResource variant) {
        var view = this.recipe(resource);
        if (view == null) return;
        this.ingredients.put(new IngredientKey(resource, view.id(), slot), variant);
        this.recalculate();
    }

    private List<ItemResource> candidates(net.minecraft.world.item.crafting.Ingredient ingredient) {
        var candidates = new java.util.LinkedHashSet<ItemResource>();
        this.stock.stream().map(supply -> supply.resource()).filter(resource -> ingredient.test(resource.toStack())).forEach(candidates::add);
        ingredient.display().resolveForStacks(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(Minecraft.getInstance().level))
                .stream().filter(ingredient::test).map(ItemResource::of).forEach(candidates::add);
        return List.copyOf(candidates);
    }

    void toggleDefault(ItemResource resource, boolean clear) {
        if (clear) {
            SavedRecipeDefaults.clear(resource.toStack());
        } else {
            var choices = this.routes.getOrDefault(resource, List.of());
            int index = this.selectedIndex(resource, choices);
            if (index < 0) return;
            var route = choices.get(index);
            if (RecipeCatalog.transferRecipe(route.view().id()) == null) return;
            SavedRecipeDefaults.toggle(resource.toStack(), route.view().id());
        }
        this.recalculate();
    }

    private int selectedIndex(ItemResource resource, List<Route> choices) {
        return RecipeDefaults.routeIndex(choices.stream().map(route -> route.view().id()).toList(),
                this.selected.get(resource), SavedRecipeDefaults.recipe(resource.toStack()));
    }

    private void recalculate() {
        this.defaultsRevision = SavedRecipeDefaults.revision();
        this.resolved.clear();
        this.costPreviews.clear();
        this.plan = MaterialPlan.calculate(this.root, this.target, resource -> this.resolved.computeIfAbsent(resource, this::resolve));
        this.nextStockCheck = 0;
        this.progress = InventoryMaterialPlan.calculate(this.plan, this.progressStock);
    }

    private Choice<ItemResource> resolve(ItemResource resource) {
        if (this.raw.contains(resource)) return Choice.raw();
        var choices = this.routes.getOrDefault(resource, List.of());
        if (choices.isEmpty()) {
            return resource.equals(this.root) || this.selected.containsKey(resource)
                    || SavedRecipeDefaults.recipe(resource.toStack()) != null ? Choice.blocked(Reason.UNSUPPORTED) : Choice.raw();
        }
        int selected = this.selectedIndex(resource, choices);
        if (selected < 0) return Choice.blocked(Reason.UNSUPPORTED);
        var route = choices.get(selected);
        if (route.view().processing() instanceof nexi.core.recipe.ProcessingFacts.NativePlan) {
            return GeneratedPlanning.resolve(route.view(), route.output());
        }
        var holder = RecipeCatalog.transferRecipe(route.view().id());
        if (holder == null) return Choice.blocked(Reason.UNSUPPORTED);
        Recipe<?> recipe = holder.value();
        if (recipe.getClass() != ShapedRecipe.class && recipe.getClass() != ShapelessRecipe.class
                && recipe.getClass() != SmeltingRecipe.class && recipe.getClass() != BlastingRecipe.class
                && recipe.getClass() != SmokingRecipe.class && recipe.getClass() != StonecutterRecipe.class
                && recipe.getClass() != CampfireCookingRecipe.class && recipe.getClass() != SmithingTransformRecipe.class
                && recipe.getClass() != SmithingTrimRecipe.class) {
            return Choice.blocked(Reason.UNSUPPORTED);
        }
        var placement = recipe.placementInfo();
        if (placement.isImpossibleToPlace()) return Choice.blocked(Reason.UNSUPPORTED);
        var alternatives = new ArrayList<List<ItemStack>>();
        for (int slot = 0; slot < placement.slotsToIngredientIndex().size(); slot++) {
            int index = placement.slotsToIngredientIndex().getInt(slot);
            if (index < 0) {
                alternatives.add(List.of(ItemStack.EMPTY));
                continue;
            }
            var ingredient = placement.ingredients().get(index);
            var chosen = this.ingredients.get(new IngredientKey(resource, route.view().id(), slot));
            var candidates = chosen == null ? this.candidates(ingredient) : List.of(chosen);
            var stacks = candidates.stream().map(ItemResource::toStack).filter(ingredient::test).map(input -> input.copyWithCount(1)).toList();
            if (stacks.isEmpty()) return Choice.blocked(Reason.UNSUPPORTED);
            alternatives.add(stacks);
        }
        if (recipe instanceof CraftingRecipe) {
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            while (alternatives.size() < width * height) alternatives.add(List.of(ItemStack.EMPTY));
        }
        var chosen = VariantChoice.choose(alternatives, inputs -> ItemStack.matches(this.nativeOutput(recipe, inputs), route.output()), 512);
        if (chosen.isEmpty()) return Choice.blocked(Reason.UNSUPPORTED);
        var inputs = chosen.get();
        ItemStack output;
        List<ItemStack> remainders = List.of();
        CraftingInput craftingInput = null;
        if (recipe instanceof CraftingRecipe crafting) {
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            if (inputs.size() != width * height) return Choice.blocked(Reason.UNSUPPORTED);
            var input = CraftingInput.of(width, height, inputs);
            craftingInput = input;
            if (!crafting.matches(input, Minecraft.getInstance().level)) return Choice.blocked(Reason.UNSUPPORTED);
            output = crafting.assemble(input);
            remainders = crafting.getRemainingItems(input);
            var repeated = crafting.getRemainingItems(input);
            if (remainders.size() != inputs.size() || repeated.size() != inputs.size()) return Choice.blocked(Reason.UNSUPPORTED);
            for (int slot = 0; slot < remainders.size(); slot++) {
                if (!ItemStack.matches(remainders.get(slot), repeated.get(slot))) return Choice.blocked(Reason.UNSUPPORTED);
            }
        } else if (recipe instanceof SingleItemRecipe single && inputs.size() == 1) {
            var input = new SingleRecipeInput(inputs.getFirst());
            if (!single.matches(input, Minecraft.getInstance().level)) return Choice.blocked(Reason.UNSUPPORTED);
            output = single.assemble(input);
        } else if (recipe instanceof SmithingRecipe smithing && inputs.size() == 3) {
            var input = new SmithingRecipeInput(inputs.get(0), inputs.get(1), inputs.get(2));
            if (!smithing.matches(input, Minecraft.getInstance().level)) return Choice.blocked(Reason.UNSUPPORTED);
            output = smithing.assemble(input);
        } else {
            return Choice.blocked(Reason.UNSUPPORTED);
        }
        if (!ItemStack.matches(output, route.output()) || !ItemResource.of(output).equals(resource)) {
            return Choice.blocked(Reason.UNSUPPORTED);
        }
        var parts = inputs.stream().filter(input -> !input.isEmpty()).map(input -> new Part<>(ItemResource.of(input), 1)).toList();
        var returned = new ArrayList<Part<ItemResource>>();
        var catalysts = new ArrayList<Part<ItemResource>>();
        var tools = new ArrayList<RecipeEffects.Tool<ItemResource>>();
        for (int slot = 0; slot < remainders.size(); slot++) {
            ItemStack remainder = remainders.get(slot);
            if (remainder.isEmpty()) continue;
            ItemStack input = inputs.get(slot);
            if (ItemStack.isSameItemSameComponents(input, remainder) && remainder.getCount() == 1) {
                catalysts.add(new Part<>(ItemResource.of(input), 1));
            } else {
                var tool = craftingInput == null ? null : NativeToolCost.inspect((CraftingRecipe) recipe, craftingInput, slot, output, remainder);
                if (tool != null) { tools.add(tool); continue; }
                // Native static recipes supply exact returned stacks. Do not extrapolate damage or
                // chance from an item's display: a replacement tool need not wear linearly next time.
                returned.add(new Part<>(ItemResource.of(remainder), remainder.getCount()));
            }
        }
        return Choice.recipe(new Formula<>(route.view().id(), resource, output.getCount(), parts,
                route.view().costEffects() == null
                        ? new RecipeEffects<>(returned, catalysts, tools, Map.of(), nexi.core.recipe.CostFraction.ONE)
                        : route.view().costEffects()));
    }

    private ItemStack nativeOutput(Recipe<?> recipe, List<ItemStack> inputs) {
        if (recipe instanceof CraftingRecipe crafting) {
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            if (inputs.size() != width * height) return ItemStack.EMPTY;
            var input = CraftingInput.of(width, height, inputs);
            return crafting.matches(input, Minecraft.getInstance().level) ? crafting.assemble(input) : ItemStack.EMPTY;
        }
        if (recipe instanceof SingleItemRecipe single && inputs.size() == 1) {
            var input = new SingleRecipeInput(inputs.getFirst());
            return single.matches(input, Minecraft.getInstance().level) ? single.assemble(input) : ItemStack.EMPTY;
        }
        if (recipe instanceof SmithingRecipe smithing && inputs.size() == 3) {
            var input = new SmithingRecipeInput(inputs.get(0), inputs.get(1), inputs.get(2));
            return smithing.matches(input, Minecraft.getInstance().level) ? smithing.assemble(input) : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }
}

package nexi.client.recipe;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import nexi.core.recipe.RecipeGrid;
import org.jspecify.annotations.Nullable;

/** Resolved display data belongs to one client recipe snapshot, never to persistent save data. */
public record RecipeView(String id, Kind kind, List<Ingredient> inputs, Ingredient fuel, Ingredient result,
        Ingredient station, RecipeGrid grid, int duration, float experience, Predicate<ItemStack> inputMatch,
        nexi.core.recipe.@Nullable RecipeEffects<net.neoforged.neoforge.transfer.item.ItemResource> costEffects,
        nexi.core.recipe.ProcessingFacts.@Nullable Info processing, nexi.api.client.RecipeWidgets.@Nullable Layout widgets) {
    public RecipeView(String id, Kind kind, List<Ingredient> inputs, Ingredient fuel, Ingredient result,
            Ingredient station, RecipeGrid grid, int duration, float experience, Predicate<ItemStack> inputMatch,
            nexi.core.recipe.@Nullable RecipeEffects<net.neoforged.neoforge.transfer.item.ItemResource> costEffects,
            nexi.core.recipe.ProcessingFacts.@Nullable Info processing) {
        this(id, kind, inputs, fuel, result, station, grid, duration, experience, inputMatch, costEffects, processing, null);
    }

    public RecipeView withWidgets(nexi.api.client.RecipeWidgets.Layout widgets) {
        return new RecipeView(this.id, this.kind, this.inputs, this.fuel, this.result, this.station, this.grid,
                this.duration, this.experience, this.inputMatch, this.costEffects, this.processing, widgets);
    }
    public RecipeView(String id, Kind kind, List<Ingredient> inputs, Ingredient fuel, Ingredient result,
            Ingredient station, RecipeGrid grid, int duration, float experience, Predicate<ItemStack> inputMatch) {
        this(id, kind, inputs, fuel, result, station, grid, duration, experience, inputMatch, null, null);
    }
    public RecipeView(String id, Kind kind, List<Ingredient> inputs, Ingredient fuel, Ingredient result,
            Ingredient station, RecipeGrid grid, int duration, float experience, Predicate<ItemStack> inputMatch,
            nexi.core.recipe.@Nullable RecipeEffects<net.neoforged.neoforge.transfer.item.ItemResource> costEffects) {
        this(id, kind, inputs, fuel, result, station, grid, duration, experience, inputMatch, costEffects, null);
    }
    public RecipeView {
        java.util.Objects.requireNonNull(id);
        java.util.Objects.requireNonNull(kind);
        java.util.Objects.requireNonNull(fuel);
        java.util.Objects.requireNonNull(result);
        java.util.Objects.requireNonNull(station);
        java.util.Objects.requireNonNull(grid);
        java.util.Objects.requireNonNull(inputMatch);
        if (id.isBlank()) throw new IllegalArgumentException("Recipe id cannot be blank");
        inputs = List.copyOf(inputs);
        if (inputs.size() != grid.ingredientCount()) throw new IllegalArgumentException("Recipe inputs must match grid dimensions");
        if (grid.columns() > 16 || grid.rows() > 16) throw new IllegalArgumentException("NEXI supports recipe grids up to 16x16");
    }

    public List<Ingredient> outputs() {
        if (this.widgets == null) return List.of(this.result);
        var outputs = new java.util.ArrayList<Ingredient>();
        outputs.add(this.result);
        if (this.widgets != null) for (var widget : this.widgets.widgets()) if (widget.output()) {
            var output = widget.ingredient(System.currentTimeMillis() / 1000);
            if (!outputs.contains(output)) outputs.add(output);
        }
        return List.copyOf(outputs);
    }
    public boolean produces(ItemStack stack) { return this.outputs().stream().anyMatch(output -> output.accepts().test(stack)); }
    public boolean produces(nexi.core.ingredient.IngredientValue value) { return this.outputs().stream().anyMatch(output -> output.matches(value)); }
    public boolean uses(nexi.core.ingredient.IngredientValue value) {
        ItemStack item = nexi.client.ingredient.Ingredients.asItem(value);
        return !item.isEmpty() && this.uses(item) || this.inputs.stream().anyMatch(input -> input.matches(value))
                || this.fuel.matches(value) || this.station.matches(value);
    }
    public nexi.core.ingredient.@Nullable IngredientValue favoriteValue(long cycle) {
        return this.result.empty() && !this.inputs.isEmpty() ? this.inputs.getFirst().valueAt(cycle) : this.result.valueAt(cycle);
    }

    public boolean informational() { return this.processing != null; }
    public boolean supportsTree() { return !this.informational() || this.processing instanceof nexi.core.recipe.ProcessingFacts.NativePlan; }

    public ItemStack favoriteStack(long cycle) {
        return this.result.empty() && !this.inputs.isEmpty() ? this.inputs.getFirst().at(cycle) : this.result.at(cycle);
    }

    public boolean matchesFavorite(ItemStack stack) {
        return this.result.empty() && !this.inputs.isEmpty() ? this.inputs.getFirst().accepts().test(stack) : this.produces(stack);
    }

    public boolean uses(ItemStack stack) {
        // EMI includes recipes performed at a workstation in its Uses list. This is a relationship,
        // not consumable stock: the station never enters ingredient budgets or transfer snapshots.
        return this.inputMatch.test(stack) || this.fuel.accepts().test(stack) || this.station.accepts().test(stack);
    }

    public enum Kind {
        CRAFTING, SMELTING, BLASTING, SMOKING, CAMPFIRE, STONECUTTING, SMITHING, FUEL, COMPOSTING,
        BREWING, ANVIL, GRINDSTONE, WORLD, INFORMATION, TAG, MOB_DROPS;

        public String translationKey() {
            return "recipe.nexi." + this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Returned(ItemStack input, List<ItemStack> stacks) {
        public Returned {
            input = input.copy();
            stacks = stacks.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
        }
    }

    public record Ingredient(List<ItemStack> stacks, Predicate<ItemStack> accepts, @Nullable SlotDisplay display,
            List<Returned> returned, List<nexi.core.ingredient.IngredientValue> values,
            nexi.core.ingredient.IngredientProperties properties) implements nexi.api.client.IngredientView {
        public static final Ingredient EMPTY = new Ingredient(List.of(), stack -> false);

        public Ingredient(List<ItemStack> stacks, Predicate<ItemStack> accepts) {
            this(stacks, accepts, null, List.of(), List.of());
        }
        public Ingredient(List<ItemStack> stacks, Predicate<ItemStack> accepts, @Nullable SlotDisplay display, List<Returned> returned) {
            this(stacks, accepts, display, returned, List.of());
        }
        public Ingredient(List<ItemStack> stacks, Predicate<ItemStack> accepts, @Nullable SlotDisplay display,
                List<Returned> returned, List<nexi.core.ingredient.IngredientValue> values) {
            this(stacks, accepts, display, returned, values, nexi.core.ingredient.IngredientProperties.NORMAL);
        }
        public Ingredient withProperties(nexi.core.ingredient.IngredientProperties properties) {
            return new Ingredient(this.stacks, this.accepts, this.display, this.returned, this.values, properties);
        }
        public static Ingredient typed(List<nexi.core.ingredient.IngredientValue> values) {
            var items = values.stream().flatMap(value -> nexi.client.ingredient.Ingredients.alternatives(value).stream())
                    .map(nexi.client.ingredient.Ingredients::asItem).filter(stack -> !stack.isEmpty()).toList();
            return new Ingredient(items, stack -> !stack.isEmpty() && values.stream().anyMatch(value ->
                    nexi.client.ingredient.Ingredients.matches(value, nexi.client.ingredient.Ingredients.item(stack))), null, List.of(), values);
        }

        public Ingredient {
            java.util.Objects.requireNonNull(accepts);
            stacks = stacks.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
            returned = List.copyOf(returned);
            values = List.copyOf(values);
            java.util.Objects.requireNonNull(properties);
        }

        @Override public boolean empty() { return this.stacks.isEmpty() && this.values.isEmpty(); }
        @Override public List<nexi.core.ingredient.IngredientValue> alternatives() {
            return this.values.isEmpty() ? this.stacks.stream().map(nexi.client.ingredient.Ingredients::item).toList() : this.values;
        }
        @Override public boolean matches(nexi.core.ingredient.IngredientValue candidate) {
            if (!this.values.isEmpty()) return this.values.stream().anyMatch(value -> nexi.client.ingredient.Ingredients.matches(value, candidate));
            ItemStack item = nexi.client.ingredient.Ingredients.asItem(candidate);
            return !item.isEmpty() && this.accepts.test(item);
        }
        public nexi.core.ingredient.@Nullable IngredientValue valueAt(long cycle) {
            if (!this.values.isEmpty()) return this.values.get(Math.floorMod(cycle, this.values.size()));
            ItemStack item = this.at(cycle);
            return item.isEmpty() ? null : nexi.client.ingredient.Ingredients.item(item);
        }

        public ItemStack at(long cycle) {
            return this.stacks.isEmpty() ? ItemStack.EMPTY : this.stacks.get((int) Math.floorMod(cycle, this.stacks.size()));
        }
    }
}

package nexi.api.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import nexi.client.recipe.RecipeView;

/** Registrations commit only if the whole plugin callback succeeds. Public entry points are client-only. */
public final class NexiRegistry {
    private boolean open = true;
    private final List<RecipeView> recipes = new ArrayList<>();
    private final List<Predicate<RecipeView>> recipeFilters = new ArrayList<>();
    private final List<ItemStack> index = new ArrayList<>();
    private final List<Predicate<ItemStack>> indexFilters = new ArrayList<>();
    private final List<Function<ItemStack, List<String>>> aliases = new ArrayList<>();
    private final List<ScreenHooks> screens = new ArrayList<>();
    private final List<RecipeHandler> handlers = new ArrayList<>();
    private final List<RecipeDisplayAdapter> displays = new ArrayList<>();
    private final List<IngredientAdapter> ingredientAdapters = new ArrayList<>();
    public record CategoryAssignment(String category, Predicate<RecipeView> recipes) {}
    public record Comparison(String type, java.util.function.BiPredicate<nexi.core.ingredient.IngredientValue, nexi.core.ingredient.IngredientValue> test) {}
    private final List<RecipeCategory> categories = new ArrayList<>();
    private final List<CategoryAssignment> assignments = new ArrayList<>();
    private final List<java.util.function.UnaryOperator<RecipeView>> decorators = new ArrayList<>();
    private final List<java.util.function.Consumer<NexiRegistry>> deferred = new ArrayList<>();
    private final List<Comparison> comparisons = new ArrayList<>();
    public record IndexInsertion(nexi.core.ingredient.IngredientValue value, nexi.core.ingredient.IngredientValue before) {}
    private final List<IndexInsertion> ingredientIndex = new ArrayList<>();
    private final List<Predicate<nexi.core.ingredient.IngredientValue>> ingredientFilters = new ArrayList<>();
    public void addIndex(nexi.core.ingredient.IngredientValue value, nexi.core.ingredient.IngredientValue before) {
        this.check(); this.ingredientIndex.add(new IndexInsertion(java.util.Objects.requireNonNull(value), before));
    }
    public void removeIngredients(Predicate<nexi.core.ingredient.IngredientValue> filter) { this.check(); this.ingredientFilters.add(java.util.Objects.requireNonNull(filter)); }
    public void category(RecipeCategory category, Predicate<RecipeView> recipes) {
        this.check(); this.categories.add(java.util.Objects.requireNonNull(category));
        this.assignments.add(new CategoryAssignment(category.id(), java.util.Objects.requireNonNull(recipes)));
    }
    public void decorate(java.util.function.UnaryOperator<RecipeView> decorator) { this.check(); this.decorators.add(java.util.Objects.requireNonNull(decorator)); }
    public void deferred(java.util.function.Consumer<NexiRegistry> action) { this.check(); this.deferred.add(java.util.Objects.requireNonNull(action)); }
    public void comparison(String type, java.util.function.BiPredicate<nexi.core.ingredient.IngredientValue, nexi.core.ingredient.IngredientValue> test) {
        this.check(); net.minecraft.resources.Identifier.parse(type); this.comparisons.add(new Comparison(type, java.util.Objects.requireNonNull(test)));
    }

    public void addRecipe(RecipeView recipe) { this.check(); this.recipes.add(java.util.Objects.requireNonNull(recipe)); }
    public void removeRecipes(Predicate<RecipeView> filter) { this.check(); this.recipeFilters.add(java.util.Objects.requireNonNull(filter)); }
    public void addIndex(ItemStack stack) { this.check(); if (!stack.isEmpty()) this.index.add(stack.copyWithCount(1)); }
    public void removeIndex(Predicate<ItemStack> filter) { this.check(); this.indexFilters.add(java.util.Objects.requireNonNull(filter)); }
    public void aliases(Function<ItemStack, List<String>> provider) { this.check(); this.aliases.add(java.util.Objects.requireNonNull(provider)); }
    public void screens(ScreenHooks hooks) { this.check(); this.screens.add(java.util.Objects.requireNonNull(hooks)); }
    public void recipeHandler(RecipeHandler handler) { this.check(); this.handlers.add(java.util.Objects.requireNonNull(handler)); }
    public void displayAdapter(RecipeDisplayAdapter adapter) { this.check(); this.displays.add(java.util.Objects.requireNonNull(adapter)); }
    public void ingredientAdapter(IngredientAdapter adapter) {
        this.check();
        net.minecraft.resources.Identifier.parse(adapter.type());
        this.ingredientAdapters.add(adapter);
    }
    public void information(String id, ItemStack stack, net.minecraft.network.chat.Component text) {
        this.check();
        net.minecraft.resources.Identifier.parse(id);
        if (stack.isEmpty()) throw new IllegalArgumentException("Information pages need a representative stack");
        ItemStack output = stack.copyWithCount(1);
        this.addRecipe(new RecipeView("nexi-generated/plugin-information/" + id, RecipeView.Kind.INFORMATION,
                List.of(), RecipeView.Ingredient.EMPTY,
                new RecipeView.Ingredient(List.of(output), candidate -> ItemStack.isSameItemSameComponents(output, candidate)),
                RecipeView.Ingredient.EMPTY, new nexi.core.recipe.RecipeGrid(1, 1, 0, true), 0, 0, candidate -> false,
                null, new nexi.core.recipe.ProcessingFacts.Notice(text.getString(), false, "NEXI plugin information: " + id)));
    }
    public void commit() {
        this.check();
        int count = this.deferred.size();
        for (int index = 0; index < count; index++) this.deferred.get(index).accept(this);
        if (this.deferred.size() != count) throw new IllegalStateException("Deferred registration cannot enqueue another phase");
        this.open = false;
    }
    public void freeze() { this.open = false; }
    private void check() { if (!this.open) throw new IllegalStateException("NEXI registration phase has ended"); }

    public List<RecipeView> recipes() { return List.copyOf(this.recipes); }
    public List<Predicate<RecipeView>> recipeFilters() { return List.copyOf(this.recipeFilters); }
    public List<ItemStack> index() { return this.index.stream().map(ItemStack::copy).toList(); }
    public List<Predicate<ItemStack>> indexFilters() { return List.copyOf(this.indexFilters); }
    public List<Function<ItemStack, List<String>>> aliases() { return List.copyOf(this.aliases); }
    public List<ScreenHooks> screens() { return List.copyOf(this.screens); }
    public List<RecipeHandler> handlers() { return List.copyOf(this.handlers); }
    public List<RecipeDisplayAdapter> displays() { return List.copyOf(this.displays); }
    public List<IngredientAdapter> ingredientAdapters() { return List.copyOf(this.ingredientAdapters); }
    public List<RecipeCategory> categories() { return List.copyOf(this.categories); }
    public List<CategoryAssignment> assignments() { return List.copyOf(this.assignments); }
    public List<java.util.function.UnaryOperator<RecipeView>> decorators() { return List.copyOf(this.decorators); }
    public List<Comparison> comparisons() { return List.copyOf(this.comparisons); }
    public List<IndexInsertion> ingredientIndex() { return List.copyOf(this.ingredientIndex); }
    public List<Predicate<nexi.core.ingredient.IngredientValue>> ingredientFilters() { return List.copyOf(this.ingredientFilters); }
}

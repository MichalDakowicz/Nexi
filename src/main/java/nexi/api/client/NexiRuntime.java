package nexi.api.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import nexi.client.library.SavedItems;
import nexi.client.library.SavedRecipeDefaults;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.search.SearchController;

/** API version 1. Invoke on the client thread; no method transfers or creates inventory items. */
public final class NexiRuntime {
    public static final int API_VERSION = 1;
    private NexiRuntime() {}
    public static String search() { return SearchController.text(); }
    public static void search(String text) { SearchController.edit(text, false); }
    public static void register(NexiPlugin plugin) { nexi.client.integration.NexiPlugins.add(plugin); }
    public static boolean focusSearch() {
        var screen = Minecraft.getInstance().gui.screen();
        if (screen == null) return false;
        var box = SearchController.box(screen);
        if (box == null) return false;
        screen.setFocused(box);
        box.setFocused(true);
        return true;
    }
    public static boolean tree(ItemStack output, String recipeId) {
        var screen = Minecraft.getInstance().gui.screen();
        return screen != null && RecipeOverlay.showTree(screen, output, recipeId);
    }
    public static boolean lookup(ItemStack stack, boolean uses) {
        var screen = Minecraft.getInstance().gui.screen();
        return screen != null && RecipeOverlay.open(screen, stack, uses);
    }
    public static boolean lookup(nexi.core.ingredient.IngredientValue value, boolean uses) {
        var screen = Minecraft.getInstance().gui.screen();
        return screen != null && RecipeOverlay.open(screen, value, uses);
    }
    public static void favorite(nexi.core.ingredient.IngredientValue value, String recipeId) {
        SavedItems.enterScreen(); SavedItems.addFavorite(value, recipeId);
    }
    public static boolean allRecipes() {
        var screen = Minecraft.getInstance().gui.screen();
        return screen != null && RecipeOverlay.openAll(screen);
    }
    public static boolean recipe(ItemStack stack, String recipeId) {
        var screen = Minecraft.getInstance().gui.screen();
        return screen != null && RecipeOverlay.open(screen, stack, false, recipeId);
    }
    public static void favorite(ItemStack stack, String recipeId) { SavedItems.enterScreen(); SavedItems.addFavorite(stack, recipeId); }
    public static boolean defaultRecipe(ItemStack stack, String recipeId) { return SavedRecipeDefaults.set(stack, recipeId); }
    public static boolean clearDefault(ItemStack stack) { return SavedRecipeDefaults.clear(stack); }
}

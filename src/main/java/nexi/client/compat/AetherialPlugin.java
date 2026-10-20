package nexi.client.compat;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import nexi.api.client.NexiPlugin;
import nexi.api.client.NexiRegistry;
import nexi.api.client.RecipeCategory;
import nexi.api.client.RecipeWidgets;
import nexi.api.client.ScreenHooks;
import nexi.client.ingredient.Ingredients;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.GeneratedRecipeId;
import nexi.core.recipe.ProcessingFacts.Notice;
import nexi.core.recipe.RecipeGrid;
import aetherial.rune.AeRunes;
import aetherial.rune.AeRuneApplication;
import aetherial.extract.Purse;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.registry.AeBlocks;

/** Component-exact rune examples through current native checks. No ritual, currency or menu action is sent. */
final class AetherialPlugin implements NexiPlugin, ScreenHooks {
    @Override public String id() { return "nexi:aetherial"; }
    @Override public void register(NexiRegistry registry) {
        var client = Minecraft.getInstance(); var access = client.level.registryAccess();
        var station = AeBlocks.RUNE_INSCRIBER.get().asItem().getDefaultInstance();
        registry.category(new RecipeCategory("aetherial:rune_application", Component.translatable("block.aetherial.rune_inscriber"),
                Ingredients.item(station), 1500, List.of(Ingredients.item(station))), recipe -> recipe.id().startsWith("nexi-generated/aetherial/rune/"));
        registry.screens(this);
        var targets = BuiltInRegistries.ITEM.stream().map(item -> item.getDefaultInstance()).filter(stack -> !stack.isEmpty()
                && stack.getItem().isEnabled(client.getConnection().enabledFeatures())).toList();
        for (var enchantment : access.lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) {
            if (!AeEnchantmentProfile.isRune(enchantment)) continue;
            int ceiling = Math.clamp(AeCeilings.ceilingFor(access, enchantment), 1, 255);
            for (int level = 1; level <= ceiling; level++) {
                var rune = AeRunes.create(enchantment, level);
                if (enchantment.is(aetherial.enchant.AeEnchantments.PHANTOM_MANTLE)) aetherial.enchant.AePhantomMantle.bind(rune, 0);
                registry.addIndex(rune);
                for (var target : targets) {
                    if (AeRuneApplication.check(access, target, rune, Purse.readOnly(Integer.MAX_VALUE, Integer.MAX_VALUE)) != AeRuneApplication.Verdict.ALLOWED) continue;
                    // apply has no player/level/inventory reference. The free virtual purse and copied
                    // stacks produce an illustrative output with native component grants, not a real craft.
                    var result = AeRuneApplication.apply(access, target.copyWithCount(1), rune.copy(), Purse.free());
                    if (!result.succeeded()) continue;
                    var price = AeRuneApplication.price(rune);
                    var inputs = List.of(exact(target), exact(rune));
                    var output = exact(result.output()); var identity = new com.google.gson.JsonArray();
                    inputs.forEach(input -> input.alternatives().forEach(value -> identity.add(value.write())));
                    String id = GeneratedRecipeId.of("aetherial/rune", identity);
                    String description = "Native Rune Inscriber example. Consumes one prepared rune; " + price.essence()
                            + " essence and " + price.experience() + " experience points. Server ceilings, coexistence, currency and live target components are checked again by Aetherial.";
                    registry.addRecipe(new RecipeView(id, RecipeView.Kind.INFORMATION, inputs, RecipeView.Ingredient.EMPTY, output,
                            exact(station), new RecipeGrid(2, 1, 2, true), 0, 0,
                            stack -> inputs.stream().anyMatch(input -> input.accepts().test(stack)), null, new Notice(description, false, "Aetherial native rune application; client illustration"))
                            .withWidgets(new RecipeWidgets.Layout(146, 54, List.of(
                                    new RecipeWidgets.Slot(new Bounds(0, 0, 18, 18), inputs.get(0), false, 0),
                                    new RecipeWidgets.Slot(new Bounds(26, 0, 18, 18), inputs.get(1), false, 1),
                                    new RecipeWidgets.Text(new Bounds(52, 4, 30, 12), Component.literal("→"), 0xFFFFFFFF),
                                    new RecipeWidgets.Slot(new Bounds(92, 0, 18, 18), output, true, -1),
                                    new RecipeWidgets.Text(new Bounds(0, 24, 146, 30), Component.literal(price.essence() + " essence / " + price.experience() + " XP points"), 0xFFDDCCFF)))));
                }
            }
        }
    }
    private static RecipeView.Ingredient exact(ItemStack stack) {
        return new RecipeView.Ingredient(List.of(stack), candidate -> ItemStack.isSameItemSameComponents(stack, candidate));
    }
    @Override public boolean supports(Screen screen) { return screen instanceof AbstractContainerScreen<?> && screen.getClass().getName().startsWith("aetherial.client.screen."); }
    @Override public List<Bounds> exclusions(Screen screen) {
        var container = (AbstractContainerScreen<?>) screen;
        return List.of(new Bounds(container.getLeftPos(), container.getTopPos(), container.getImageWidth(), container.getImageHeight()));
    }
}

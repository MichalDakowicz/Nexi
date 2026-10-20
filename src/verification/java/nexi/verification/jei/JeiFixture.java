package nexi.verification.jei;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

/** A stable non-vanilla JEI recipe proves the live bridge imports actual runtime layouts. */
@JeiPlugin
public final class JeiFixture implements IModPlugin {
    public record Example(Identifier id) {}
    private static final IRecipeType<Example> TYPE = IRecipeType.create("nexi_verification", "bridge", Example.class);
    @Override public Identifier getPluginUid() { return Identifier.parse("nexi_verification:fixture"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new IRecipeCategory<Example>() {
            @Override public IRecipeType<Example> getRecipeType() { return TYPE; }
            @Override public Component getTitle() { return Component.literal("NEXI bridge verification"); }
            @Override public int getWidth() { return 100; }
            @Override public int getHeight() { return 24; }
            @Override public IDrawable getIcon() { return null; }
            @Override public Identifier getIdentifier(Example recipe) { return recipe.id(); }
            @Override public void setRecipe(IRecipeLayoutBuilder builder, Example recipe, IFocusGroup focuses) {
                builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStack(Items.STONE.getDefaultInstance());
                builder.addSlot(RecipeIngredientRole.OUTPUT, 70, 1).addItemStack(Items.DIAMOND.getDefaultInstance());
            }
        });
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, List.of(new Example(Identifier.parse("nexi_verification:bridge/stable"))));
    }
}

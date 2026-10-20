package nexi.client.compat;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nexi.Nexi;
import nexi.api.client.*;
import nexi.client.ingredient.Ingredients;
import nexi.client.library.LibraryConfig;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.ingredient.IngredientValue;
import nexi.core.recipe.CostFraction;
import nexi.core.recipe.GeneratedRecipeId;
import nexi.core.recipe.RecipeGrid;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;

/** JEI owns binary discovery and server transfer protocols. This bridge consumes its public live API only. */
@JeiPlugin
public final class JeiBridge implements IModPlugin, NexiPlugin, RecipeHandler {
    private static IJeiRuntime runtime;
    private final Map<String, Entry<?>> entries = new HashMap<>();
    private record Entry<R>(IRecipeCategory<R> category, R recipe, IRecipeLayoutDrawable<R> layout) {}
    @Override public Identifier getPluginUid() { return Nexi.id("jei_runtime_bridge"); }
    @Override public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; RecipeCatalog.invalidate(); }
    @Override public void onRuntimeUnavailable() { runtime = null; RecipeCatalog.invalidate(); }
    @Override public String id() { return "nexi:jei_bridge"; }
    @Override public int order() { return 10000; }
    @Override public void invalidate() { this.entries.clear(); }
    @Override public void register(NexiRegistry registry) {
        this.entries.clear();
        if (!LibraryConfig.JEI_BRIDGE.get() || runtime == null) return;
        for (var type : runtime.getIngredientManager().getRegisteredIngredientTypes()) {
            try { registerType(registry, type); }
            catch (RuntimeException | LinkageError exception) { Nexi.LOGGER.warn("NEXI skipped JEI ingredient type {}", type.getUid(), exception); }
        }
        var categories = runtime.getRecipeManager().createRecipeCategoryLookup().get().toList();
        for (var category : categories) {
            if (category.getRecipeType().getUid().getNamespace().equals("minecraft")) continue;
            try { registerCategory(registry, category); }
            catch (RuntimeException | LinkageError exception) { Nexi.LOGGER.warn("NEXI skipped JEI category {}", category.getRecipeType().getUid(), exception); }
        }
        registry.recipeHandler(this);
    }
    private static String typeId(IIngredientType<?> type) {
        return GeneratedRecipeId.of("jei-type", new com.google.gson.JsonPrimitive(type.getUid())).replace("nexi-generated/", "nexi:");
    }
    private static <T> IngredientValue custom(IIngredientType<T> type, T ingredient) {
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var raw = runtime.getIngredientManager().getIngredientCodec(type).encodeStart(ops, ingredient).getOrThrow();
        return new IngredientValue(typeId(type), raw, CostFraction.ONE);
    }
    private static IngredientValue value(ITypedIngredient<?> typed) {
        var item = typed.getItemStack();
        if (item.isPresent() && !item.get().isEmpty()) return Ingredients.item(item.get());
        var fluid = typed.getIngredient(NeoForgeTypes.FLUID_STACK);
        if (fluid.isPresent() && !fluid.get().isEmpty()) return Ingredients.fluid(fluid.get());
        return customTyped(typed);
    }
    private static <T> IngredientValue customTyped(ITypedIngredient<T> typed) { return custom(typed.getType(), typed.getIngredient()); }
    private static <T> void registerType(NexiRegistry registry, IIngredientType<T> type) {
        // Native types already have quantity-aware renderers and registry serialization in NEXI.
        if (type == mezz.jei.api.constants.VanillaTypes.ITEM_STACK || type == NeoForgeTypes.FLUID_STACK) return;
        var manager = runtime.getIngredientManager();
        var codec = manager.getIngredientCodec(type); var helper = manager.getIngredientHelper(type); var renderer = manager.getIngredientRenderer(type);
        List<IngredientValue> index = new ArrayList<>();
        for (var ingredient : manager.getAllIngredients(type)) {
            try { index.add(custom(type, ingredient)); }
            catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI skipped unencodable JEI ingredient {}", type.getUid()); }
        }
        registry.ingredientAdapter(new IngredientAdapter() {
            @Override public String type() { return typeId(type); }
            private T decode(IngredientValue value) {
                return codec.parse(Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE), value.data()).getOrThrow();
            }
            @Override public Component name(IngredientValue value) { return Component.literal(helper.getDisplayName(decode(value))); }
            @Override public List<Component> tooltip(IngredientValue value) { return renderer.getTooltip(decode(value), net.minecraft.world.item.TooltipFlag.NORMAL); }
            @Override public List<IngredientValue> index() { return List.copyOf(index); }
            @Override public boolean available(IngredientValue value) { return helper.isValidIngredient(decode(value)); }
            @Override public boolean matches(IngredientValue expected, IngredientValue candidate) {
                return helper.getUid(decode(expected), mezz.jei.api.ingredients.subtypes.UidContext.Ingredient)
                        .equals(helper.getUid(decode(candidate), mezz.jei.api.ingredients.subtypes.UidContext.Ingredient));
            }
            @Override public void render(GuiGraphicsExtractor graphics, IngredientValue value, int x, int y, int width, int height) {
                graphics.pose().pushMatrix();
                try {
                    graphics.pose().translate(x, y); graphics.pose().scale(width / (float) Math.max(1, renderer.getWidth()), height / (float) Math.max(1, renderer.getHeight()));
                    renderer.render(graphics, decode(value));
                } finally { graphics.pose().popMatrix(); }
            }
        });
    }
    private <R> void registerCategory(NexiRegistry registry, IRecipeCategory<R> category) {
        String categoryId = "nexi:jei/" + category.getRecipeType().getUid().toString().replace(':', '/');
        var stations = runtime.getRecipeManager().createCraftingStationLookup(category.getRecipeType()).get().map(JeiBridge::value).toList();
        var icon = stations.isEmpty() ? Ingredients.item(Items.KNOWLEDGE_BOOK.getDefaultInstance()) : stations.getFirst();
        registry.category(new RecipeCategory(categoryId, category.getTitle(), icon, 20000, stations), recipe -> recipe.id().startsWith("nexi-generated/jei/" + category.getRecipeType().getUid() + "/"));
        for (var recipe : runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().toList()) {
            try {
                var nativeId = category.getIdentifier(recipe);
                // Reject anonymous recipes. Index positions/toString are not stable enough for saved pins.
                if (nativeId == null) continue;
                var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElse(null);
                if (layout == null) continue;
                layout.setPosition(0, 0);
                var area = layout.getRect(); int width = area.getWidth(), height = area.getHeight();
                if (width < 1 || width > 512 || height < 1 || height > 768) continue;
                var inputs = new ArrayList<RecipeView.Ingredient>(); var outputs = new ArrayList<RecipeView.Ingredient>();
                var widgets = new ArrayList<RecipeWidgets.Widget>();
                widgets.add(new RecipeWidgets.Draw(new Bounds(0, 0, width, height), (graphics, x, y, cycle) -> {
                    layout.setPosition(x, y); layout.drawRecipe(graphics, Integer.MIN_VALUE, Integer.MIN_VALUE);
                }));
                for (var slot : layout.getRecipeSlotsView().getSlotViews()) {
                    var values = slot.getAllIngredients().map(JeiBridge::value).toList();
                    if (values.isEmpty()) continue;
                    var ingredient = RecipeView.Ingredient.typed(values);
                    boolean output = slot.getRole() == RecipeIngredientRole.OUTPUT;
                    boolean input = slot.getRole() == RecipeIngredientRole.INPUT;
                    int inputIndex = input ? inputs.size() : -1;
                    if (input) inputs.add(ingredient); if (output) outputs.add(ingredient);
                    if (slot instanceof IRecipeSlotDrawable drawable) {
                        var rect = drawable.getAreaIncludingBackground();
                        var bounds = new Bounds(Math.max(0, rect.getX()), Math.max(0, rect.getY()), rect.getWidth(), rect.getHeight());
                        if (bounds.x() + bounds.width() > width || bounds.y() + bounds.height() > height) continue;
                        widgets.add(new RecipeWidgets.Widget() {
                            @Override public Bounds bounds() { return bounds; }
                            @Override public RecipeView.Ingredient ingredient(long cycle) { return ingredient; }
                            @Override public boolean output() { return output; }
                            @Override public int input() { return inputIndex; }
                        });
                    }
                }
                if (outputs.isEmpty() || inputs.size() > 256) continue;
                String id = "nexi-generated/jei/" + category.getRecipeType().getUid() + "/" + nativeId;
                var station = RecipeView.Ingredient.typed(stations);
                var view = new RecipeView(id, RecipeView.Kind.INFORMATION, inputs, RecipeView.Ingredient.EMPTY, outputs.getFirst(), station,
                        new RecipeGrid(Math.min(16, Math.max(1, inputs.size())), Math.max(1, (inputs.size() + 15) / 16), inputs.size(), false),
                        0, 0, stack -> inputs.stream().anyMatch(input -> input.accepts().test(stack)))
                        .withWidgets(new RecipeWidgets.Layout(width, height, widgets));
                registry.addRecipe(view); this.entries.put(id, new Entry<>(category, recipe, layout));
            } catch (RuntimeException | LinkageError exception) { Nexi.LOGGER.warn("NEXI skipped JEI recipe in {}", category.getRecipeType().getUid(), exception); }
        }
    }
    @Override public Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets) {
        var entry = this.entries.get(recipe.id());
        if (entry == null || runtime == null) return null;
        if (recipe.outputs().stream().anyMatch(output -> output.alternatives().size() != 1)) {
            return new Transfer(false, Component.translatable("screen.nexi.jei_dynamic_transfer"), () -> {});
        }
        if (!(screen instanceof AbstractContainerScreen<?> container) || Minecraft.getInstance().player == null
                || container.getMenu() != Minecraft.getInstance().player.containerMenu || !container.getMenu().getCarried().isEmpty()) {
            return new Transfer(false, Component.translatable("transfer.nexi.stale_menu"), () -> {});
        }
        int revision = RecipeCatalog.revision();
        return transfer(entry, container, requestedSets, runtime, () -> this.entries.get(recipe.id()) == entry
                && LibraryConfig.JEI_BRIDGE.get() && RecipeCatalog.revision() == revision);
    }
    private static <R> Transfer transfer(Entry<R> entry, AbstractContainerScreen<?> screen, int sets,
            IJeiRuntime expectedRuntime, java.util.function.BooleanSupplier registered) {
        var player = Minecraft.getInstance().player; var menu = screen.getMenu();
        int stateId = menu.getStateId();
        var handler = expectedRuntime.getRecipeTransferManager().getRecipeTransferHandler(menu, entry.category()).orElse(null);
        if (handler == null) return new Transfer(false, Component.translatable("transfer.nexi.unsupported_menu"), () -> {});
        var error = handler.transferRecipe(menu, entry.recipe(), entry.layout().getRecipeSlotsView(), player, sets > 1, false);
        boolean ready = error == null || error.getType().allowsTransfer;
        return new Transfer(ready, Component.translatable(ready ? "transfer.nexi.fill_button_help" : "screen.nexi.jei_transfer_error"), () -> {
            // A preview can outlive reload/runtime replacement while its original menu remains open.
            // An old handler/layout must not act on the newly registered catalog or a newer menu state.
            java.util.function.BooleanSupplier valid = () -> runtime == expectedRuntime && registered.getAsBoolean()
                    && Minecraft.getInstance().player == player && Minecraft.getInstance().gui.screen() == screen
                    && player.containerMenu == menu && menu.getStateId() == stateId && menu.getCarried().isEmpty();
            if (!valid.getAsBoolean()) return;
            var check = handler.transferRecipe(menu, entry.recipe(), entry.layout().getRecipeSlotsView(), player, sets > 1, false);
            if (valid.getAsBoolean() && (check == null || check.getType().allowsTransfer)) {
                handler.transferRecipe(menu, entry.recipe(), entry.layout().getRecipeSlotsView(), player, sets > 1, true);
            }
        });
    }
}

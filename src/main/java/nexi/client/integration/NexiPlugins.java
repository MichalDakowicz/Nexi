package nexi.client.integration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import nexi.Nexi;
import nexi.api.client.NexiPlugin;
import nexi.api.client.NexiRegistry;
import nexi.api.client.ScreenHooks;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;

/** Plugin state belongs to one reload revision. Individual callbacks fail closed, without repeated log spam. */
public final class NexiPlugins {
    private static final List<NexiPlugin> plugins = new ArrayList<>();
    private record Plugin(String id, int order, NexiPlugin instance) {}
    private static List<Plugin> active = List.of();
    private static final Set<Object> failed = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static List<NexiRegistry> registrations = List.of();
    private static boolean discovered;
    private static int revision = -1;
    private NexiPlugins() {}

    public static void add(NexiPlugin plugin) {
        if (discovered) throw new IllegalStateException("Register built-in plugins before first catalog access");
        plugins.add(java.util.Objects.requireNonNull(plugin));
    }

    public static void invalidate() {
        for (var plugin : active) {
            try { plugin.instance().invalidate(); }
            catch (RuntimeException | LinkageError exception) { Nexi.LOGGER.warn("NEXI plugin invalidation failed: {}", plugin.id(), exception); }
        }
        registrations = List.of(); failed.clear(); revision = -1;
    }

    private static List<NexiRegistry> current() {
        if (Minecraft.getInstance().level == null) return List.of();
        if (!discovered) {
            discovered = true;
            var services = ServiceLoader.load(NexiPlugin.class, NexiPlugin.class.getClassLoader()).iterator();
            for (int attempts = 0; attempts < 1024; attempts++) {
                try { if (!services.hasNext()) break; plugins.add(services.next()); }
                catch (java.util.ServiceConfigurationError error) { Nexi.LOGGER.error("NEXI plugin discovery failed", error); }
            }
            var described = new ArrayList<Plugin>();
            for (NexiPlugin plugin : plugins) {
                try {
                    String id = net.minecraft.resources.Identifier.parse(plugin.id()).toString();
                    described.add(new Plugin(id, plugin.order(), plugin));
                } catch (RuntimeException | LinkageError exception) {
                    Nexi.LOGGER.error("NEXI plugin metadata failed: {}", plugin.getClass().getName(), exception);
                }
            }
            described.sort(Comparator.comparingInt(Plugin::order).thenComparing(Plugin::id)
                    .thenComparing(plugin -> plugin.instance().getClass().getName()));
            Set<String> ids = new HashSet<>();
            described.removeIf(plugin -> {
                try {
                    if (!ids.add(plugin.id())) throw new IllegalArgumentException("Duplicate plugin id " + plugin.id());
                    plugin.instance().initialize();
                    return false;
                } catch (RuntimeException | LinkageError exception) {
                    Nexi.LOGGER.error("NEXI plugin initialization failed: {}", plugin.id(), exception);
                    return true;
                }
            });
            active = List.copyOf(described);
        }
        if (revision == RecipeCatalog.revision()) return registrations;
        // Set the revision before callbacks so a plugin consulting runtime hooks cannot recurse indefinitely.
        revision = RecipeCatalog.revision();
        registrations = List.of();
        registrations = nexi.core.integration.PluginRegistrations.build(active, NexiRegistry::new,
                (plugin, registry) -> { plugin.instance().register(registry); registry.commit(); }, NexiRegistry::freeze,
                (plugin, exception) -> {
                    Nexi.LOGGER.error("NEXI plugin {} failed", plugin.id(), exception);
                    nexi.client.ViewerDiagnostics.failure("plugin " + plugin.id(), exception);
                });
        return registrations;
    }

    private static <T> T call(Object key, java.util.function.Supplier<T> callback, T fallback) {
        if (failed.contains(key)) return fallback;
        try { T value = callback.get(); return value == null ? fallback : value; }
        catch (RuntimeException | LinkageError exception) {
            failed.add(key);
            nexi.client.ViewerDiagnostics.failure("integration " + key.getClass().getSimpleName(), exception);
            Nexi.LOGGER.error("NEXI integration callback disabled until reload: {}", key.getClass().getName(), exception);
            return fallback;
        }
    }

    public static List<ScreenHooks> screens(Screen screen) {
        return current().stream().flatMap(registry -> registry.screens().stream())
                .filter(hooks -> call(hooks, () -> hooks.supports(screen), false)).toList();
    }

    public static List<Bounds> exclusions(Screen screen) {
        return screens(screen).stream().flatMap(hooks -> call(hooks, () -> hooks.exclusions(screen), List.<Bounds>of()).stream())
                .filter(java.util.Objects::nonNull).toList();
    }

    public static ItemStack hovered(Screen screen, double x, double y) {
        for (ScreenHooks hooks : screens(screen)) {
            ItemStack stack = call(hooks, () -> hooks.hovered(screen, x, y), ItemStack.EMPTY);
            if (!stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }
    public static nexi.core.ingredient.IngredientValue hoveredIngredient(Screen screen, double x, double y) {
        for (var hooks : screens(screen)) {
            var value = call(hooks, () -> hooks.hoveredIngredient(screen, x, y), null);
            if (value != null && nexi.client.ingredient.Ingredients.available(value)) return value;
        }
        return null;
    }

    public static boolean textFocused(Screen screen) {
        return screens(screen).stream().anyMatch(hooks -> call(hooks, () -> hooks.textFocused(screen), true));
    }

    public static List<ScreenHooks.ItemTarget> targets(Screen screen, ItemStack stack) {
        return screens(screen).stream().flatMap(hooks -> call(hooks,
                () -> hooks.itemTargets(screen, stack.copyWithCount(1)).stream().filter(java.util.Objects::nonNull)
                        .filter(target -> target.accepts().test(stack.copyWithCount(1))).toList(),
                List.<ScreenHooks.ItemTarget>of()).stream()).toList();
    }

    public static boolean drop(Screen screen, ItemStack stack, double x, double y) {
        for (var target : targets(screen, stack)) {
            if (target.bounds().contains(x, y)) return call(target, () -> {
                target.accept().accept(stack.copyWithCount(1));
                return true;
            }, false);
        }
        return false;
    }

    public static List<ScreenHooks.IngredientTarget> targets(Screen screen, nexi.core.ingredient.IngredientValue value) {
        var result = new ArrayList<ScreenHooks.IngredientTarget>();
        for (var hooks : screens(screen)) result.addAll(call(hooks,
                () -> hooks.ingredientTargets(screen, value).stream().filter(java.util.Objects::nonNull)
                        .filter(target -> target.accepts().test(value)).toList(), List.<ScreenHooks.IngredientTarget>of()));
        var item = nexi.client.ingredient.Ingredients.asItem(value);
        if (!item.isEmpty()) for (var target : targets(screen, item)) result.add(new ScreenHooks.IngredientTarget(
                target.bounds(), ignored -> true, ignored -> target.accept().accept(item.copyWithCount(1))));
        return List.copyOf(result);
    }

    public static boolean drop(Screen screen, nexi.core.ingredient.IngredientValue value, double x, double y) {
        for (var target : targets(screen, value)) if (target.bounds().contains(x, y)) return call(target, () -> {
            target.accept().accept(value);
            return true;
        }, false);
        return false;
    }

    public static List<String> aliases(ItemStack stack) {
        return current().stream().flatMap(registry -> registry.aliases().stream())
                .flatMap(provider -> call(provider, () -> provider.apply(stack.copy()), List.<String>of()).stream())
                .filter(java.util.Objects::nonNull).toList();
    }

    public static void index(List<ItemStack> entries) {
        for (var registry : current()) {
            for (ItemStack stack : registry.index()) if (entries.stream().noneMatch(item -> ItemStack.isSameItemSameComponents(item, stack))) entries.add(stack);
            for (var filter : registry.indexFilters()) entries.removeIf(stack -> call(filter, () -> filter.test(stack.copy()), false));
        }
    }

    public static void recipes(List<RecipeView> entries) {
        for (var registry : current()) {
            entries.addAll(registry.recipes());
            for (var filter : registry.recipeFilters()) entries.removeIf(recipe -> call(filter, () -> filter.test(recipe), false));
        }
        for (var registry : current()) for (var decorator : registry.decorators()) {
            for (int index = 0; index < entries.size(); index++) {
                var original = entries.get(index);
                var decorated = call(decorator, () -> decorator.apply(original), original);
                // A decorator may adjust presentation, never silently change stable recipe identity.
                if (decorated.id().equals(original.id())) entries.set(index, decorated);
            }
        }
        for (int index = 0; index < entries.size(); index++) {
            var recipe = entries.get(index); var category = category(categoryId(recipe));
            if (category == null || category.workstations().isEmpty()) continue;
            var stations = new ArrayList<>(recipe.station().alternatives()); stations.addAll(category.workstations());
            entries.set(index, new RecipeView(recipe.id(), recipe.kind(), recipe.inputs(), recipe.fuel(), recipe.result(),
                    RecipeView.Ingredient.typed(stations.stream().distinct().toList()), recipe.grid(), recipe.duration(), recipe.experience(),
                    recipe.inputMatch(), recipe.costEffects(), recipe.processing(), recipe.widgets()));
        }
    }

    public static String categoryId(RecipeView recipe) {
        for (var registry : current()) for (var assignment : registry.assignments()) {
            if (call(assignment, () -> assignment.recipes().test(recipe), false)) return assignment.category();
        }
        return "nexi:" + recipe.kind().name().toLowerCase(java.util.Locale.ROOT);
    }
    public static nexi.api.client.RecipeCategory category(String id) {
        for (var registry : current()) for (var category : registry.categories()) if (category.id().equals(id)) return category;
        return null;
    }
    public static net.minecraft.network.chat.Component categoryTitle(String id) {
        var category = category(id);
        return category == null ? net.minecraft.network.chat.Component.translatable("recipe.nexi." + id.substring(id.indexOf(':') + 1)) : category.title();
    }
    public static Boolean compare(nexi.core.ingredient.IngredientValue expected, nexi.core.ingredient.IngredientValue candidate) {
        for (var registry : current()) for (var comparison : registry.comparisons()) if (comparison.type().equals(expected.type())) {
            return call(comparison, () -> comparison.test().test(expected, candidate), false);
        }
        return null;
    }

    public static boolean visible(RecipeView recipe) {
        for (var registry : current()) for (var filter : registry.recipeFilters()) {
            if (call(filter, () -> filter.test(recipe), false)) return false;
        }
        return true;
    }

    public static List<String> diagnostics() {
        current();
        var result = new ArrayList<String>();
        for (var plugin : active) result.add(plugin.id() + " (order " + plugin.order() + ")");
        result.add("Registrations: " + registrations.size() + "; disabled callbacks: " + failed.size());
        return List.copyOf(result);
    }

    public static nexi.api.client.IngredientAdapter ingredientAdapter(String type) {
        for (var registry : current()) for (var adapter : registry.ingredientAdapters()) {
            if (type.equals(call(adapter, adapter::type, ""))) return adapter;
        }
        return null;
    }

    public static List<nexi.core.ingredient.IngredientValue> ingredientIndex() {
        return current().stream().flatMap(registry -> registry.ingredientAdapters().stream())
                .flatMap(adapter -> call(adapter, () -> List.copyOf(adapter.index()),
                        List.<nexi.core.ingredient.IngredientValue>of()).stream()).toList();
    }
    public static void editIngredients(List<nexi.client.catalog.ItemCatalog.Entry> entries) {
        for (var registry : current()) {
            for (var insertion : registry.ingredientIndex()) {
                var value = insertion.value();
                if (!nexi.client.ingredient.Ingredients.available(value) || entries.stream().anyMatch(entry -> entry.value().sameIdentity(value))) continue;
                int index = entries.size();
                for (int at = 0; insertion.before() != null && at < entries.size(); at++) if (entries.get(at).value().sameIdentity(insertion.before())) { index = at; break; }
                try { entries.add(index, new nexi.client.catalog.ItemCatalog.Entry(ItemStack.EMPTY, nexi.client.ingredient.Ingredients.describe(value), value)); }
                catch (RuntimeException | LinkageError exception) { nexi.client.ViewerDiagnostics.failure("plugin index insertion", exception); }
            }
            for (var filter : registry.ingredientFilters()) entries.removeIf(entry -> call(filter, () -> filter.test(entry.value()), false));
        }
    }

    public static nexi.api.client.RecipeHandler.Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets) {
        for (var registry : current()) for (var handler : registry.handlers()) {
            var result = call(handler, () -> handler.transfer(screen, recipe, cycle, requestedSets), null);
            if (result != null) return result;
        }
        return null;
    }

    public static List<nexi.core.recipe.IngredientAllocation.Supply<net.neoforged.neoforge.transfer.item.ItemResource>> stock(
            Screen screen, RecipeView recipe) {
        for (var registry : current()) for (var handler : registry.handlers()) {
            var result = call(handler, () -> handler.stock(screen, recipe), null);
            if (result != null) return result;
        }
        return null;
    }

    public static List<RecipeView> display(String id, net.minecraft.world.item.crafting.display.RecipeDisplay display,
            net.minecraft.util.context.ContextMap context, net.minecraft.world.item.crafting.Recipe<?> original) {
        for (var registry : current()) for (var adapter : registry.displays()) {
            var views = call(adapter, () -> List.copyOf(adapter.adapt(id, display, context, original)), List.<RecipeView>of());
            if (!views.isEmpty()) return views;
        }
        return List.of();
    }
}

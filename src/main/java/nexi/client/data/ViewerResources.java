package nexi.client.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import nexi.Nexi;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeView;
import nexi.core.data.ViewerData;

/** Versioned pack data; older EMI resource formats are deliberately not implied by the path. */
public final class ViewerResources {
    private static ViewerData data = new ViewerData();
    private static List<String> problems = List.of();
    private ViewerResources() {}

    public static void register(IEventBus bus) {
        bus.addListener((AddClientReloadListenersEvent event) -> event.addListener(Nexi.id("viewer_data"),
                (ResourceManagerReloadListener) ViewerResources::reload));
    }

    private static void reload(ResourceManager manager) {
        ViewerData next = new ViewerData();
        List<String> errors = new ArrayList<>();
        manager.listResourceStacks("nexi", path -> path.getPath().endsWith(".json")).entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey()).forEach(entry -> {
                    for (var resource : entry.getValue()) {
                        String location = entry.getKey() + " (" + resource.sourcePackId() + ")";
                        try (var reader = resource.openAsReader()) {
                            next.merge(JsonParser.parseReader(reader).getAsJsonObject(),
                                    problem -> errors.add(location + ": " + problem));
                        } catch (Exception exception) { errors.add(location + ": " + exception.getMessage()); }
                    }
                });
        data = next;
        problems = List.copyOf(errors);
        errors.forEach(problem -> Nexi.LOGGER.warn("NEXI resource: {}", problem));
        RecipeCatalog.invalidate();
    }

    public static List<String> problems() { return problems; }

    public static List<String> aliases(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        var aliases = new ArrayList<>(data.aliases(id).stream()
                .map(key -> Component.translatable(key).getString()).toList());
        aliases.addAll(nexi.client.integration.NexiPlugins.aliases(stack));
        return List.copyOf(aliases);
    }

    public static ItemStack decode(JsonElement value) {
        var client = Minecraft.getInstance();
        if (client.level == null) throw new IllegalStateException("No client registry snapshot");
        if (value.isJsonPrimitive()) {
            Identifier id = Identifier.parse(value.getAsString());
            if (!BuiltInRegistries.ITEM.containsKey(id)) throw new IllegalArgumentException("Unknown item " + id);
            return BuiltInRegistries.ITEM.getValue(id).getDefaultInstance();
        }
        return ItemStack.CODEC.parse(client.level.registryAccess().createSerializationContext(JsonOps.INSTANCE), value).getOrThrow();
    }

    public static void editIndex(List<ItemStack> stacks) {
        for (var edit : data.indexEdits()) {
            try {
                ItemStack match = decode(edit.stack());
                if (edit.remove()) {
                    stacks.removeIf(stack -> edit.stack().isJsonPrimitive() ? stack.is(match.getItem())
                            : ItemStack.isSameItemSameComponents(stack, match));
                } else if (!match.isEmpty() && stacks.stream().noneMatch(value -> ItemStack.isSameItemSameComponents(value, match))) {
                    stacks.add(match.copyWithCount(1));
                }
            } catch (RuntimeException exception) { failed(edit.remove() ? "index_remove" : "index_add", edit.stack(), exception); }
        }
        List<String> order = data.order();
        stacks.sort(Comparator.comparingInt(stack -> {
            int index = order.indexOf(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            return index < 0 ? Integer.MAX_VALUE : index;
        }));
    }

    public static List<RecipeView> recipes(List<RecipeView> recipes) {
        return recipes.stream().filter(recipe -> {
            var category = data.category(nexi.client.integration.NexiPlugins.categoryId(recipe));
            if (category == null) category = data.category(recipe.kind().name().toLowerCase(Locale.ROOT));
            if (category != null && !category.visible()) return false;
            if (data.hiddenRecipe(recipe.id())) return false;
            int slash = recipe.id().lastIndexOf('/');
            return slash < 0 || !data.hiddenRecipe(recipe.id().substring(0, slash));
        }).sorted(Comparator.comparingInt((RecipeView recipe) -> categoryOrder(nexi.client.integration.NexiPlugins.categoryId(recipe)))
                .thenComparingInt(recipe -> data.recipeOrder(recipe.id()))
                .thenComparing(RecipeView::id)).toList();
    }

    public static int categoryOrder(RecipeView.Kind kind) {
        var settings = data.category(kind.name().toLowerCase(Locale.ROOT));
        return settings == null ? kind.ordinal() * 100 : settings.order();
    }
    public static int categoryOrder(String id) {
        var settings = data.category(id);
        if (settings != null) return settings.order();
        var plugin = nexi.client.integration.NexiPlugins.category(id);
        if (plugin != null) return plugin.order();
        try { return categoryOrder(RecipeView.Kind.valueOf(id.substring(id.indexOf(':') + 1).toUpperCase(Locale.ROOT))); }
        catch (IllegalArgumentException exception) { return Integer.MAX_VALUE; }
    }

    public static String defaultRecipe(ItemStack output) {
        return data.defaultRecipe(BuiltInRegistries.ITEM.getKey(output.getItem()).toString());
    }

    public static List<ViewerData.Information> information() { return data.information(); }
    public static boolean tagExcluded(String id) { return data.tagExcluded(id); }
    public static String tagName(String id) {
        return tagName(id, false);
    }
    public static String tagName(String id, boolean fluid) {
        String key = "tag." + (fluid ? "fluid." : "item.") + id.replace(':', '.').replace('/', '.');
        return net.minecraft.locale.Language.getInstance().has(key) ? Component.translatable(key).getString() : "#" + id;
    }
    public static ItemStack tagIcon(String id) {
        var icon = data.tagIcon(id);
        if (icon == null) return ItemStack.EMPTY;
        try { return decode(icon); }
        catch (RuntimeException exception) { return ItemStack.EMPTY; }
    }

    private static void failed(String field, JsonElement value, RuntimeException exception) {
        Nexi.LOGGER.warn("NEXI resource {} could not resolve {}: {}", field, value, exception.getMessage());
    }
}

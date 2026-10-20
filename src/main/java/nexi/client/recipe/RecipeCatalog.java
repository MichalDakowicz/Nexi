package nexi.client.recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.*;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;
import nexi.core.recipe.RecipeGrid;
import nexi.core.recipe.ComponentRequirements;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import org.jspecify.annotations.Nullable;

/** Native server recipe sync is authoritative; recipe-book displays are an explicitly limited fallback. */
public final class RecipeCatalog {
    private static RecipeMap source = RecipeMap.create(List.of());
    private static Set<RecipeType<?>> types = Set.of();
    private static int revision;
    private static final Map<String, Optional<RecipeView>> bookmarks = new HashMap<>();
    private static @Nullable ClientLevel bookmarkLevel;
    private static @Nullable ClientLevel snapshotLevel;
    private static @Nullable Snapshot snapshot;
    private static @Nullable ClientLevel lifecycleLevel;
    private static boolean building;

    private RecipeCatalog() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
            var level = Minecraft.getInstance().level;
            if (lifecycleLevel != level) {
                lifecycleLevel = level;
                RecipeOverlay.clearWorld();
                invalidate();
            }
        });
        NeoForge.EVENT_BUS.addListener(RecipeCatalog::received);
        NeoForge.EVENT_BUS.addListener(RecipeCatalog::logout);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent.ClientPacketReceived event) -> invalidate());
        NeoForge.EVENT_BUS.addListener((DataMapsUpdatedEvent event) -> {
            if (event.getCause() == DataMapsUpdatedEvent.UpdateCause.CLIENT_SYNC) invalidate();
        });
    }

    public static void invalidate() {
        nexi.client.ViewerDiagnostics.clear();
        clearBookmarks();
        snapshot = null;
        snapshotLevel = null;
        nexi.client.catalog.ItemCatalog.invalidate();
        nexi.client.library.SavedItems.invalidate();
        nexi.client.library.SavedRecipeDefaults.invalidate();
        nexi.client.integration.NexiPlugins.invalidate();
        nexi.client.ingredient.Ingredients.invalidate();
        nexi.client.ingredient.SafeItems.clear();
        nexi.client.search.SearchController.invalidate();
        revision++;
    }

    private static void received(RecipesReceivedEvent event) {
        source = event.getRecipeMap();
        types = event.getRecipeTypes();
        invalidate();
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        RecipeOverlay.clearWorld();
        source = RecipeMap.create(List.of());
        types = Set.of();
        lifecycleLevel = null;
        invalidate();
    }

    private static void clearBookmarks() {
        bookmarks.clear();
        bookmarkLevel = null;
    }

    public static int revision() {
        return revision;
    }

    static @Nullable RecipeHolder<?> nativeRecipe(String id) {
        try { return source.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))); }
        catch (IllegalArgumentException exception) { return null; }
    }

    public static @Nullable RecipeHolder<?> transferRecipe(String displayId) {
        int separator = displayId.lastIndexOf('/');
        if (separator < 1 || displayId.startsWith("book/") || displayId.startsWith("nexi-generated/")) {
            return null;
        }
        try {
            return source.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(displayId.substring(0, separator))));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public static @Nullable RecipeView bookmark(String id, ItemStack output) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.getConnection() == null) {
            return null;
        }
        if (bookmarkLevel != client.level) {
            clearBookmarks();
            bookmarkLevel = client.level;
        }
        // Cache exact stable-id matches within the shared snapshot. Never rerun display/plugin callbacks
        // on each sidebar frame merely to draw a saved recipe icon.
        Optional<RecipeView> resolved = bookmarks.get(id);
        if (resolved == null) {
            // A generated preview can trigger a pending index-source rebuild and invalidate these maps.
            // computeIfAbsent would throw ConcurrentModificationException if that happens inside its callback.
            resolved = resolveBookmark(id);
            bookmarks.put(id, resolved);
            bookmarkLevel = client.level;
        }
        RecipeView recipe = resolved.orElse(null);
        return recipe != null && recipe.matchesFavorite(output) ? recipe : null;
    }

    public static @Nullable RecipeView bookmark(String id, nexi.core.ingredient.IngredientValue output) {
        RecipeView recipe = build().recipe(id);
        if (recipe == null) return null;
        var representative = recipe.favoriteValue(0);
        return recipe.produces(output) || representative != null && nexi.client.ingredient.Ingredients.matches(representative, output) ? recipe : null;
    }

    private static Optional<RecipeView> resolveBookmark(String id) {
        // The shared snapshot already owns plugin adapters, filtering and stable generated identities.
        // Resolving native ids separately would let hidden pages reappear in saved previews and would
        // prevent non-native plugin recipes from restoring their exact context after restart.
        return id.startsWith("book/") ? Optional.empty() : Optional.ofNullable(build().recipe(id));
    }

    public static Snapshot build() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.getConnection() == null) {
            return new Snapshot(List.of(), false);
        }
        if (snapshot != null && snapshotLevel == client.level) return snapshot;
        if (building) throw new IllegalStateException("Cannot recursively build the NEXI recipe catalog during registration");
        building = true;
        try { return nexi.client.ViewerDiagnostics.task("recipe index", () -> rebuild(client)); }
        finally { building = false; }
    }

    private static Snapshot rebuild(Minecraft client) {
        var context = SlotDisplayContext.fromLevel(client.level);
        var flags = client.getConnection().enabledFeatures();
        List<RecipeView> views = new ArrayList<>();
        for (var holder : source.values().stream().sorted(Comparator.comparing(h -> h.id().identifier().toString())).toList()) {
            try {
                List<RecipeDisplay> displays = holder.value().display();
                for (int index = 0; index < displays.size(); index++) {
                    RecipeDisplay display = displays.get(index);
                    if (display.isEnabled(flags)) {
                        add(views, holder.id().identifier() + "/" + index, display, context, holder.value());
                    }
                }
            } catch (Exception exception) {
                Nexi.LOGGER.warn("NEXI could not display recipe {}", holder.id().identifier(), exception);
                nexi.client.ViewerDiagnostics.failure("recipe " + holder.id().identifier(), exception);
            }
        }
        // A remote server without NEXI may still sync some types for another mod. Keep those authoritative,
        // and supplement only unsynchronized types from the unlocked book instead of duplicating both sets.
        for (var collection : client.player.getRecipeBook().getCollections()) {
            for (var entry : collection.getRecipes()) {
                try {
                    RecipeType<?> type = typeOf(entry.display(), context);
                    if (type != null && !types.contains(type) && entry.display().isEnabled(flags)) {
                        add(views, "book/" + entry.id().index(), entry.display(), context, null);
                    }
                } catch (Exception exception) {
                    Nexi.LOGGER.warn("NEXI could not display recipe-book entry {}", entry.id(), exception);
                }
            }
        }
        views.addAll(ProcessingRecipes.build());
        views.addAll(nexi.client.ViewerDiagnostics.task("generated pages", () -> GeneratedRecipes.build(source)));
        nexi.client.integration.NexiPlugins.recipes(views);
        boolean complete = types.containsAll(List.of(RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING,
                RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING, RecipeType.STONECUTTING, RecipeType.SMITHING));
        snapshotLevel = client.level;
        snapshot = new Snapshot(nexi.client.data.ViewerResources.recipes(views), complete);
        return snapshot;
    }

    private static void add(List<RecipeView> views, String id, RecipeDisplay display,
            net.minecraft.util.context.ContextMap context, @Nullable Recipe<?> original) {
        List<SlotDisplay> inputs;
        Kind kind;
        RecipeGrid grid;
        SlotDisplay fuel = SlotDisplay.Empty.INSTANCE;
        int duration = 0;
        float experience = 0;
        switch (display) {
            case ShapedCraftingRecipeDisplay shaped -> {
                if (shaped.width() > 16 || shaped.height() > 16) {
                    Nexi.LOGGER.warn("NEXI crafting display {} exceeds the supported 16x16 grid", id);
                    return;
                }
                inputs = shaped.ingredients();
                kind = Kind.CRAFTING;
                grid = new RecipeGrid(shaped.width(), shaped.height(), inputs.size(), true);
            }
            case ShapelessCraftingRecipeDisplay shapeless -> {
                if (shapeless.ingredients().size() > 256) {
                    Nexi.LOGGER.warn("NEXI crafting display {} exceeds the supported 256 ingredients", id);
                    return;
                }
                inputs = shapeless.ingredients();
                kind = Kind.CRAFTING;
                int columns = Math.min(16, Math.max(3, (int) Math.ceil(Math.sqrt(inputs.size()))));
                grid = new RecipeGrid(columns, Math.max(3, (inputs.size() + columns - 1) / columns), inputs.size(), false);
            }
            case FurnaceRecipeDisplay furnace -> {
                inputs = List.of(furnace.ingredient());
                RecipeType<?> type = original == null ? typeOf(display, context) : original.getType();
                kind = type == RecipeType.BLASTING ? Kind.BLASTING : type == RecipeType.SMOKING ? Kind.SMOKING
                        : type == RecipeType.CAMPFIRE_COOKING ? Kind.CAMPFIRE : Kind.SMELTING;
                grid = new RecipeGrid(1, 1, 1, true);
                // Vanilla shares this display with campfires and reports AnyFuel there too, although a
                // campfire consumes no fuel per cooked item. Do not index that as a use for coal or sticks.
                fuel = kind == Kind.CAMPFIRE ? SlotDisplay.Empty.INSTANCE : furnace.fuel();
                duration = furnace.duration();
                experience = furnace.experience();
            }
            case StonecutterRecipeDisplay stonecutter -> {
                inputs = List.of(stonecutter.input());
                kind = Kind.STONECUTTING;
                grid = new RecipeGrid(1, 1, 1, true);
            }
            case SmithingRecipeDisplay smithing -> {
                inputs = List.of(smithing.template(), smithing.base(), smithing.addition());
                kind = Kind.SMITHING;
                grid = new RecipeGrid(3, 1, 3, true);
            }
            default -> {
                views.addAll(nexi.client.integration.NexiPlugins.display(id, display, context, original));
                return;
            }
        }
        Ingredient result = resolve(display.result(), context);
        if (!result.stacks().isEmpty()) {
            List<Ingredient> resolved = inputs.stream().map(input -> resolve(input, context)).toList();
            var nativeInputs = original == null ? List.<net.minecraft.world.item.crafting.Ingredient>of()
                    : original.placementInfo().ingredients();
            // Native Ingredient.test preserves NeoForge custom ingredient predicates. Display examples
            // alone cannot express every component-sensitive or modded input rule.
            Predicate<ItemStack> inputMatch = nativeInputs.isEmpty()
                    ? stack -> resolved.stream().anyMatch(input -> input.accepts().test(stack))
                    : stack -> nativeInputs.stream().anyMatch(input -> input.test(stack));
            views.add(new RecipeView(id, kind, resolved, resolve(fuel, context), result,
                    resolve(display.craftingStation(), context), grid, duration, experience, inputMatch));
        }
    }

    private static RecipeType<?> typeOf(RecipeDisplay display, net.minecraft.util.context.ContextMap context) {
        return switch (display) {
            case ShapedCraftingRecipeDisplay ignored -> RecipeType.CRAFTING;
            case ShapelessCraftingRecipeDisplay ignored -> RecipeType.CRAFTING;
            case StonecutterRecipeDisplay ignored -> RecipeType.STONECUTTING;
            case SmithingRecipeDisplay ignored -> RecipeType.SMITHING;
            case FurnaceRecipeDisplay furnace -> {
                ItemStack station = furnace.craftingStation().resolveForFirstStack(context);
                yield station.is(Items.BLAST_FURNACE) ? RecipeType.BLASTING : station.is(Items.SMOKER) ? RecipeType.SMOKING
                        : station.is(Items.CAMPFIRE) || station.is(Items.SOUL_CAMPFIRE) ? RecipeType.CAMPFIRE_COOKING : RecipeType.SMELTING;
            }
            default -> null;
        };
    }

    private static Ingredient resolve(SlotDisplay display, net.minecraft.util.context.ContextMap context) {
        // Vanilla's default stack factory discards WithRemainder. Resolve through its paired factory
        // contract so different alternatives keep their own returned containers instead of a flat union.
        var options = display.resolve(context, IngredientContents.INSTANCE).filter(option -> !option.stack().isEmpty()).toList();
        List<ItemStack> stacks = options.stream().map(DisplayOption::stack).toList();
        var returned = options.stream().filter(option -> !option.returned().isEmpty())
                .map(option -> new RecipeView.Returned(option.stack(), option.returned())).toList();
        List<nexi.core.ingredient.IngredientValue> explicit = List.of();
        if (display instanceof SlotDisplay.TagSlotDisplay tag) explicit = List.of(nexi.client.ingredient.Ingredients.tag(false, tag.tag().location().toString(), nexi.core.recipe.CostFraction.ONE));
        else if (display instanceof SlotDisplay.Composite composite && composite.contents().stream().anyMatch(child -> child instanceof SlotDisplay.TagSlotDisplay)) {
            var values = new ArrayList<nexi.core.ingredient.IngredientValue>();
            for (var child : composite.contents()) {
                if (child instanceof SlotDisplay.TagSlotDisplay tag) values.add(nexi.client.ingredient.Ingredients.tag(false, tag.tag().location().toString(), nexi.core.recipe.CostFraction.ONE));
                else child.resolveForStacks(context).stream().filter(stack -> !stack.isEmpty()).map(nexi.client.ingredient.Ingredients::item).forEach(values::add);
            }
            if (!values.isEmpty()) explicit = List.of(nexi.client.ingredient.Ingredients.list(values));
        }
        return new Ingredient(stacks, candidate -> !candidate.isEmpty() && accepts(display, stacks, candidate), display, returned, explicit);
    }

    private record DisplayOption(ItemStack stack, List<ItemStack> returned) {}

    private enum IngredientContents implements DisplayContentsFactory.ForStacks<DisplayOption>,
            DisplayContentsFactory.ForRemainders<DisplayOption> {
        INSTANCE;

        @Override public DisplayOption forStack(ItemStack stack) { return new DisplayOption(stack, List.of()); }

        @Override public DisplayOption addRemainder(DisplayOption input, List<DisplayOption> returned) {
            return new DisplayOption(input.stack(), returned.stream().map(DisplayOption::stack).toList());
        }
    }

    private static boolean accepts(SlotDisplay display, List<ItemStack> resolved, ItemStack candidate) {
        // Explicit output patches retain potion/book/rune identity, while accepting extra names, damage
        // or enchantments on an otherwise plain crafted tool. Count is never part of recipe lookup identity.
        return switch (display) {
            case SlotDisplay.Empty ignored -> false;
            case SlotDisplay.ItemSlotDisplay item -> candidate.is(item.item());
            case SlotDisplay.ItemStackSlotDisplay item -> candidate.is(item.stack().item())
                    && ComponentRequirements.matches(item.stack().components().entrySet(), candidate::get);
            case SlotDisplay.TagSlotDisplay tag -> candidate.typeHolder().is(tag.tag());
            case SlotDisplay.WithRemainder remainder -> accepts(remainder.input(), resolved, candidate);
            case SlotDisplay.Composite composite -> composite.contents().stream()
                    .anyMatch(child -> accepts(child, resolved, candidate));
            case SlotDisplay.OnlyWithComponent filtered -> candidate.has(filtered.component())
                    && accepts(filtered.source(), resolved, candidate);
            case SlotDisplay.WithAnyPotion potions -> accepts(potions.display(), resolved, candidate);
            case SlotDisplay.DyedSlotDemo dyed -> candidate.has(net.minecraft.core.component.DataComponents.DYED_COLOR)
                    && accepts(dyed.target(), resolved, candidate);
            case SlotDisplay.SmithingTrimDemoSlotDisplay trim -> candidate.has(net.minecraft.core.component.DataComponents.TRIM)
                    && candidate.get(net.minecraft.core.component.DataComponents.TRIM).pattern().equals(trim.pattern())
                    && accepts(trim.base(), resolved, candidate)
                    && trim.material().resolveForStacks(SlotDisplayContext.fromLevel(Minecraft.getInstance().level)).stream()
                            .anyMatch(material -> java.util.Objects.equals(material.get(net.minecraft.core.component.DataComponents.PROVIDES_TRIM_MATERIAL),
                                    candidate.get(net.minecraft.core.component.DataComponents.TRIM).material()));
            case SlotDisplay.AnyFuel ignored -> resolved.stream().anyMatch(stack -> stack.is(candidate.getItem()));
            default -> resolved.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, candidate));
        };
    }

    public static final class Snapshot {
        private final List<RecipeView> recipes;
        private final boolean complete;
        private final nexi.core.recipe.RecipeIndex<net.minecraft.world.item.Item, RecipeView> outputs;
        private final nexi.core.recipe.RecipeIndex<net.minecraft.world.item.Item, RecipeView> inputs;
        private final Map<Kind, List<RecipeView>> categories;
        private final Map<String, List<RecipeView>> namedCategories;
        private final Map<String, RecipeView> byId;
        private final nexi.core.recipe.RecipeIndex<String, RecipeView> typedOutputs;
        private final nexi.core.recipe.RecipeIndex<String, RecipeView> typedInputs;
        private final Set<String> failedMatches = new java.util.HashSet<>();

        public Snapshot(List<RecipeView> recipes, boolean complete) {
            var unique = new java.util.LinkedHashMap<String, RecipeView>();
            for (var recipe : recipes) {
                try {
                    // Touch third-party output generators/tag codecs before index construction so one
                    // malformed recipe cannot prevent every other page from being published.
                    typedKeys(recipe.outputs());
                    var inputValues = new ArrayList<>(recipe.inputs()); inputValues.add(recipe.station()); inputValues.add(recipe.fuel());
                    typedKeys(inputValues);
                    RecipeRenderer.width(recipe); RecipeRenderer.height(recipe);
                    if (unique.putIfAbsent(recipe.id(), recipe) != null) Nexi.LOGGER.warn("NEXI ignored duplicate recipe display id {}", recipe.id());
                } catch (RuntimeException | LinkageError exception) {
                    Nexi.LOGGER.warn("NEXI omitted malformed recipe {}", recipe.id(), exception);
                    nexi.client.ViewerDiagnostics.failure("recipe " + recipe.id(), exception);
                }
            }
            this.recipes = List.copyOf(unique.values());
            this.byId = Map.copyOf(unique);
            this.complete = complete;
            this.typedOutputs = new nexi.core.recipe.RecipeIndex<>(this.recipes, recipe -> typedKeys(recipe.outputs()), Snapshot::generatedWidgets);
            this.typedInputs = new nexi.core.recipe.RecipeIndex<>(this.recipes, recipe -> {
                var values = new ArrayList<>(recipe.inputs()); values.add(recipe.station()); values.add(recipe.fuel());
                return typedKeys(values);
            }, Snapshot::generatedWidgets);
            this.outputs = new nexi.core.recipe.RecipeIndex<>(this.recipes,
                    recipe -> keys(recipe.outputs()), recipe -> {
                        var display = recipe.result().display();
                        return generatedWidgets(recipe) || display instanceof SlotDisplay.DyedSlotDemo || display instanceof SlotDisplay.SmithingTrimDemoSlotDisplay
                                || display == null && !recipe.id().startsWith("nexi-generated/");
                    });
            this.inputs = new nexi.core.recipe.RecipeIndex<>(this.recipes, recipe -> {
                var ingredients = new ArrayList<>(recipe.inputs());
                ingredients.add(recipe.fuel());
                ingredients.add(recipe.station());
                var result = new ArrayList<>(keys(ingredients));
                var holder = transferRecipe(recipe.id());
                if (holder != null) {
                    try {
                        // A display can deliberately omit component-less examples while its native
                        // ingredient still accepts that item type. Index authoritative holder sets too;
                        // otherwise candidate pruning would silently change the existing Uses predicate.
                        for (var ingredient : holder.value().placementInfo().ingredients()) {
                            if (!ingredient.isCustom()) ingredient.getValues().stream().forEach(item -> result.add(item.value()));
                        }
                    } catch (RuntimeException exception) {
                        // The fallback predicate below retains unknown custom/failed native coverage.
                    }
                }
                return result.stream().distinct().toList();
            }, recipe -> {
                var holder = transferRecipe(recipe.id());
                if (holder == null) return !recipe.id().startsWith("nexi-generated/");
                try { return holder.value().placementInfo().ingredients().stream().anyMatch(ingredient -> ingredient.isCustom()); }
                catch (RuntimeException exception) { return true; }
            });
            this.categories = this.recipes.stream().collect(java.util.stream.Collectors.groupingBy(RecipeView::kind,
                    () -> new java.util.EnumMap<>(Kind.class), java.util.stream.Collectors.toUnmodifiableList()));
            this.namedCategories = this.recipes.stream().collect(java.util.stream.Collectors.groupingBy(nexi.client.integration.NexiPlugins::categoryId,
                    java.util.LinkedHashMap::new, java.util.stream.Collectors.toUnmodifiableList()));
        }
        private static boolean generatedWidgets(RecipeView recipe) { return recipe.widgets() != null && recipe.widgets().widgets().stream()
                .anyMatch(widget -> widget instanceof nexi.api.client.RecipeWidgets.GeneratedSlot); }

        private static List<net.minecraft.world.item.Item> keys(List<Ingredient> ingredients) {
            return ingredients.stream().flatMap(ingredient -> ingredient.stacks().stream())
                    .map(ItemStack::getItem).distinct().toList();
        }

        private static String typedKey(nexi.core.ingredient.IngredientValue value) {
            // Custom comparisons may ignore fields; prune only by declared type for those adapters.
            if (value.type().equals(nexi.core.ingredient.IngredientValue.ITEM)
                    || value.type().equals(nexi.core.ingredient.IngredientValue.FLUID)) {
                var data = value.data();
                return value.type() + "/" + (data.isJsonObject() && data.getAsJsonObject().has("id")
                        ? data.getAsJsonObject().get("id").getAsString() : "");
            }
            return value.type();
        }

        private static List<String> typedKeys(List<Ingredient> ingredients) {
            return ingredients.stream().flatMap(ingredient -> ingredient.values().stream())
                    .flatMap(value -> nexi.client.ingredient.Ingredients.alternatives(value).stream())
                    .map(Snapshot::typedKey).distinct().toList();
        }

        public List<RecipeView> recipes() { return this.recipes; }
        public boolean complete() { return this.complete; }
        public List<RecipeView> category(Kind kind) { return this.categories.getOrDefault(kind, List.of()); }
        public List<RecipeView> category(String id) { return this.namedCategories.getOrDefault(id, List.of()); }
        public @Nullable RecipeView recipe(String id) { return this.byId.get(id); }

        public List<RecipeView> find(ItemStack stack, boolean uses) {
            return (uses ? this.inputs : this.outputs).find(stack.getItem(),
                    recipe -> {
                        if (this.failedMatches.contains(recipe.id())) return false;
                        try { return uses ? recipe.uses(stack) : recipe.produces(stack); }
                        catch (RuntimeException exception) {
                            this.failedMatches.add(recipe.id());
                            Nexi.LOGGER.warn("NEXI disabled failed recipe lookup until reload: {}", recipe.id(), exception);
                            return false;
                        }
                    });
        }
        public List<RecipeView> find(nexi.core.ingredient.IngredientValue value, boolean uses) {
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (var alternative : nexi.client.ingredient.Ingredients.alternatives(value)) {
                ItemStack item = nexi.client.ingredient.Ingredients.asItem(alternative);
                if (!item.isEmpty()) this.find(item, uses).forEach(recipe -> ids.add(recipe.id()));
                (uses ? this.typedInputs : this.typedOutputs).find(typedKey(alternative), recipe -> {
                    if (this.failedMatches.contains(recipe.id())) return false;
                    try { return uses ? recipe.uses(alternative) : recipe.produces(alternative); }
                    catch (RuntimeException | LinkageError exception) {
                        this.failedMatches.add(recipe.id());
                        Nexi.LOGGER.warn("NEXI disabled failed typed recipe lookup until reload: {}", recipe.id(), exception);
                        return false;
                    }
                }).forEach(recipe -> ids.add(recipe.id()));
            }
            return this.recipes.stream().filter(recipe -> ids.contains(recipe.id())).toList();
        }
    }
}

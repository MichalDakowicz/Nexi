package nexi.client.recipe;

import com.google.gson.JsonArray;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.*;
import nexi.Nexi;
import nexi.client.catalog.ItemCatalog;
import nexi.client.data.ViewerResources;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;
import nexi.core.recipe.GeneratedRecipeId;
import nexi.core.recipe.ProcessingFacts.Notice;
import nexi.core.recipe.RecipeGrid;

/** Native brewing and sample-only crafting pages. No local recipe JSON is substituted for server recipes. */
final class GeneratedRecipes {
    private GeneratedRecipes() {}

    static List<RecipeView> build(RecipeMap source) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.getConnection() == null) return List.of();
        List<RecipeView> views = new ArrayList<>();
        List<ItemStack> variants = new ArrayList<>(ItemCatalog.build(client).stream().map(ItemCatalog.Entry::stack).filter(stack -> !stack.isEmpty()).toList());
        // Hiding an index dye must not remove a native firework recipe family from lookup.
        BuiltInRegistries.ITEM.forEach(item -> {
            try {
                var stack = item.getDefaultInstance();
                if (stack.has(DataComponents.DYE) && variants.stream().noneMatch(existing -> ItemStack.isSameItemSameComponents(existing, stack))) variants.add(stack);
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not inspect dye default {}", BuiltInRegistries.ITEM.getKey(item), exception); }
        });
        // Synced map contents only exist for maps this client knows. Keep those component-bearing examples
        // without manufacturing server map ids or a saved map in the current level.
        client.player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.has(DataComponents.MAP_ID))
                .forEach(stack -> variants.add(stack.copyWithCount(1)));
        var pattern = client.level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN).listElements().findFirst();
        if (pattern.isPresent()) for (var banner : BuiltInRegistries.ITEM.stream().filter(item -> item instanceof net.minecraft.world.item.BannerItem).limit(2).toList()) {
            ItemStack stack = banner.getDefaultInstance();
            stack.set(DataComponents.BANNER_PATTERNS, new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder()
                    .add(pattern.get(), net.minecraft.world.item.DyeColor.RED).build());
            variants.add(stack);
        }
        family("brewing", () -> brewing(views, variants));
        family("information", () -> information(views));
        family("tags", () -> tags(views));
        family("workstations", () -> views.addAll(WorkstationExamples.build()));
        family("world", () -> views.addAll(WorldRecipes.build()));
        family("typed world", () -> views.addAll(TypedWorldRecipes.build(variants)));
        family("mob drops", () -> views.addAll(MobDropRecipes.build(source)));
        var ordered = source.values().stream().sorted(java.util.Comparator
                .comparingInt((RecipeHolder<?> holder) -> holder.value() instanceof FireworkStarRecipe ? 0
                        : holder.value() instanceof FireworkStarFadeRecipe ? 2 : holder.value() instanceof FireworkRocketRecipe ? 3 : 1)
                .thenComparing(holder -> holder.id().identifier().toString())).toList();
        for (var holder : ordered) {
            if (holder.value() instanceof SmithingRecipe smithing) {
                try { smithing(views, holder.id().identifier().toString(), smithing, variants); }
                catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not illustrate smithing {}", holder.id(), exception); }
                continue;
            }
            if (!(holder.value() instanceof CraftingRecipe crafting)) continue;
            try {
                int start = views.size();
                special(views, holder.id().identifier().toString(), crafting, variants);
                for (int index = start; index < views.size(); index++) for (ItemStack stack : views.get(index).result().stacks()) {
                    if (stack.has(DataComponents.FIREWORK_EXPLOSION)
                            && variants.stream().noneMatch(existing -> ItemStack.isSameItemSameComponents(existing, stack))) variants.add(stack);
                }
            }
            catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not generate crafting examples {}", holder.id(), exception); }
        }
        return views.stream().collect(java.util.stream.Collectors.toMap(RecipeView::id, view -> view,
                (first, second) -> first, java.util.LinkedHashMap::new)).values().stream().toList();
    }
    private static void family(String name, Runnable action) {
        try { action.run(); }
        catch (RuntimeException | LinkageError exception) {
            Nexi.LOGGER.warn("NEXI generated family failed: {}", name, exception);
            nexi.client.ViewerDiagnostics.failure("generated " + name, exception);
        }
    }

    private static void smithing(List<RecipeView> views, String id, SmithingRecipe recipe, List<ItemStack> variants) {
        var client = Minecraft.getInstance();
        var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(client.level);
        var templates = recipe.templateIngredient().map(input -> input.display().resolveForStacks(context)).orElse(List.of(ItemStack.EMPTY));
        var additions = recipe.additionIngredient().map(input -> input.display().resolveForStacks(context)).orElse(List.of(ItemStack.EMPTY));
        var bases = net.minecraft.world.item.ItemStackLinkedSet.createTypeAndComponentsSet();
        bases.addAll(recipe.baseIngredient().display().resolveForStacks(context));
        variants.stream().filter(stack -> recipe.baseIngredient().test(stack)).forEach(bases::add);
        for (var base : List.copyOf(bases)) {
            var named = base.copyWithCount(1);
            named.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("NEXI smithing component example"));
            if (named.isDamageableItem()) named.setDamageValue(Math.min(7, Math.max(0, named.getMaxDamage() - 1)));
            bases.add(named);
        }
        for (var template : templates) for (var base : bases) for (var addition : additions) {
            var input = new SmithingRecipeInput(template.copyWithCount(1), base.copyWithCount(1), addition.copyWithCount(1));
            if (!recipe.matches(input, client.level)) continue;
            ItemStack result = recipe.assemble(input);
            if (result.isEmpty()) continue;
            var inputs = List.of(exact(template), exact(base), exact(addition));
            views.add(new RecipeView(identity("smithing", List.of(template, base, addition), id), Kind.SMITHING, inputs,
                    Ingredient.EMPTY, exact(result), exact(Items.SMITHING_TABLE.getDefaultInstance()), new RecipeGrid(3, 1, 3, true),
                    0, 0, stack -> inputs.stream().anyMatch(ingredient -> ingredient.accepts().test(stack)), null,
                    new Notice("Native smithing assembly example. Inherited names, damage, enchantments and existing trim remain unless the native recipe replaces them. Reapplying an identical trim produces no result.", false,
                            "Native synced server smithing recipe: " + id)));
        }
    }

    private static void brewing(List<RecipeView> views, List<ItemStack> variants) {
        var client = Minecraft.getInstance();
        var brewing = client.level.potionBrewing();
        var candidates = ItemStackLinkedSet.createTypeAndComponentsSet();
        variants.forEach(stack -> candidates.add(stack.copyWithCount(1)));
        client.level.registryAccess().lookupOrThrow(Registries.POTION).listElements().forEach(potion -> {
            for (var item : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
                candidates.add(PotionContents.createItemStack(item, potion));
            }
        });
        // Registry defaults remain candidates even when the user intentionally indexes creative variants only.
        BuiltInRegistries.ITEM.forEach(item -> {
            try { candidates.add(item.getDefaultInstance()); }
            catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not read brewing default {}", BuiltInRegistries.ITEM.getKey(item), exception); }
        });
        List<ItemStack> inputs = new ArrayList<>();
        List<ItemStack> reagents = new ArrayList<>();
        for (ItemStack candidate : candidates) {
            try {
                if (candidate.isEmpty() || !candidate.getItem().isEnabled(client.getConnection().enabledFeatures())) continue;
                if (brewing.isInput(candidate)) inputs.add(candidate);
                if (brewing.isIngredient(candidate)) reagents.add(candidate);
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not inspect brewing candidate {}", candidate, exception); }
        }
        for (ItemStack input : inputs) for (ItemStack reagent : reagents) {
            try {
                if (!brewing.hasMix(input.copy(), reagent.copy())) continue;
                ItemStack output = brewing.mix(reagent.copy(), input.copy());
                if (output.isEmpty() || ItemStack.isSameItemSameComponents(input, output)) continue;
                boolean standardBatch = output.getCount() == 1;
                var ingredients = List.of(exact(input.copyWithCount(standardBatch ? 3 : 1)), exact(reagent));
                views.add(new RecipeView(identity("brewing", List.of(input, reagent), ""), Kind.BREWING, ingredients,
                        Ingredient.EMPTY, exact(output.copyWithCount(standardBatch ? 3 : output.getCount())), exact(Items.BREWING_STAND.getDefaultInstance()),
                        new RecipeGrid(2, 1, 2, true), 400, 0,
                        stack -> ingredients.stream().anyMatch(ingredient -> ingredient.accepts().test(stack)), null,
                        standardBatch ? new nexi.core.recipe.ProcessingFacts.NativePlan("screen.nexi.brewing_facts", true,
                                "Native 26.2 brewing registry; custom rules limited to indexed/default variants.",
                                nexi.core.recipe.ProcessingFacts.Process.BREWING, "")
                                : new Notice("screen.nexi.brewing_facts", true, "Custom brewing output count; material batching is not inferred.")));
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not display brewing pair {} + {}", input, reagent, exception); }
        }
    }

    private static void information(List<RecipeView> views) {
        for (var entry : ViewerResources.information()) {
            try {
                ItemStack output = ViewerResources.decode(entry.stack());
                if (output.isEmpty()) continue;
                views.add(new RecipeView("nexi-generated/information/" + entry.id(), Kind.INFORMATION, List.of(), Ingredient.EMPTY,
                        exact(output), Ingredient.EMPTY, new RecipeGrid(1, 1, 0, true), 0, 0, stack -> false,
                        null, new Notice(entry.text(), entry.translated(), "NEXI resource-pack information")));
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI information {} could not resolve", entry.id(), exception); }
        }
    }

    private static void tags(List<RecipeView> views) {
        BuiltInRegistries.ITEM.getTags().forEach(tag -> {
            if (ViewerResources.tagExcluded(tag.key().location().toString())) return;
            List<ItemStack> stacks = new ArrayList<>();
            tag.stream().forEach(holder -> {
                try {
                    ItemStack stack = holder.value().getDefaultInstance();
                    if (!stack.isEmpty()) stacks.add(stack);
                } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not read tag member {}", holder, exception); }
            });
            if (stacks.isEmpty()) return;
            var ingredient = new Ingredient(stacks, stack -> stack.typeHolder().is(tag.key()),
                    new net.minecraft.world.item.crafting.display.SlotDisplay.TagSlotDisplay(tag.key()), List.of());
            views.add(new RecipeView("nexi-generated/tag/" + tag.key().location(), Kind.TAG, List.of(ingredient), Ingredient.EMPTY,
                    ingredient, Ingredient.EMPTY, new RecipeGrid(1, 1, 1, true), 0, 0, ingredient.accepts(), null,
                    new Notice(ViewerResources.tagName(tag.key().location().toString()) + "\n#" + tag.key().location()
                            + " · " + stacks.size() + " items", false, "Native synced item tag")));
            tagMembers(views, false, tag.key().location().toString(), stacks.stream().map(nexi.client.ingredient.Ingredients::item).toList());
        });
        BuiltInRegistries.FLUID.getTags().forEach(tag -> {
            if (ViewerResources.tagExcluded(tag.key().location().toString())) return;
            var values = tag.stream().filter(holder -> holder.value() != net.minecraft.world.level.material.Fluids.EMPTY)
                    .map(holder -> nexi.client.ingredient.Ingredients.fluid(new net.neoforged.neoforge.fluids.FluidStack(holder, 1000))).distinct().toList();
            if (!values.isEmpty()) tagMembers(views, true, tag.key().location().toString(), values);
        });
    }

    private static void tagMembers(List<RecipeView> views, boolean fluid, String id, List<nexi.core.ingredient.IngredientValue> values) {
        int pageSize = 36;
        for (int start = 0; start < values.size(); start += pageSize) {
            var members = values.subList(start, Math.min(values.size(), start + pageSize));
            var tag = Ingredient.typed(List.of(nexi.client.ingredient.Ingredients.tag(fluid, id, nexi.core.recipe.CostFraction.ONE)));
            List<nexi.api.client.RecipeWidgets.Widget> widgets = new ArrayList<>();
            widgets.add(new nexi.api.client.RecipeWidgets.Slot(new nexi.core.grid.SidebarLayout.Bounds(0, 0, 18, 18), tag, true, -1));
            widgets.add(new nexi.api.client.RecipeWidgets.Text(new nexi.core.grid.SidebarLayout.Bounds(22, 0, 122, 18),
                    net.minecraft.network.chat.Component.literal(ViewerResources.tagName(id) + " · " + (start / pageSize + 1)), 0xFFFFFFFF));
            for (int member = 0; member < members.size(); member++) widgets.add(new nexi.api.client.RecipeWidgets.Slot(
                    new nexi.core.grid.SidebarLayout.Bounds(member % 8 * 18, 22 + member / 8 * 18, 18, 18),
                    Ingredient.typed(List.of(members.get(member))), true, -1));
            var recipe = new RecipeView("nexi-generated/tag-members/" + (fluid ? "fluid/" : "item/") + id + "/" + start / pageSize,
                    Kind.TAG, List.of(tag), Ingredient.EMPTY, tag, Ingredient.EMPTY, new RecipeGrid(1, 1, 1, true), 0, 0,
                    tag.accepts(), null, new Notice("#" + id + " · " + values.size() + " members", false, "Native synced " + (fluid ? "fluid" : "item") + " tag"));
            views.add(recipe.withWidgets(new nexi.api.client.RecipeWidgets.Layout(144, 22 + (members.size() + 7) / 8 * 18, widgets)));
        }
    }

    private static void special(List<RecipeView> views, String id, CraftingRecipe recipe, List<ItemStack> variants) {
        if (recipe instanceof DyeRecipe || recipe instanceof TransmuteRecipe) {
            var displays = recipe.display();
            var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
            for (var display : displays) if (display instanceof net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay shapeless) {
                var slots = shapeless.ingredients();
                if (slots.size() < 2 || slots.size() > 9) continue;
                List<ItemStack> targets = slots.getFirst().resolveForStacks(context);
                List<ItemStack> materials = slots.get(1).resolveForStacks(context);
                var targetItems = targets.stream().map(ItemStack::getItem).collect(java.util.stream.Collectors.toSet());
                var candidates = new ArrayList<>(targets);
                variants.stream().filter(stack -> targetItems.contains(stack.getItem())).forEach(candidates::add);
                for (var target : candidates) for (var material : materials) {
                    var inputs = new ArrayList<ItemStack>(); inputs.add(target);
                    for (int count = 1; count < slots.size(); count++) inputs.add(material);
                    sample(views, id, recipe, inputs);
                    if (recipe instanceof DyeRecipe && !target.has(DataComponents.DYED_COLOR)) {
                        var recolored = target.copy();
                        recolored.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0x3366CC));
                        inputs.set(0, recolored); sample(views, id, recipe, inputs);
                    }
                }
            }
        } else if (recipe instanceof ImbueRecipe) {
            var context = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
            for (var display : recipe.display()) if (display instanceof net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay shaped) {
                if (shaped.ingredients().size() != 9) continue;
                for (var potion : shaped.ingredients().get(4).resolveForStacks(context)) {
                    var cells = new ArrayList<ItemStack>();
                    for (int slot = 0; slot < 9; slot++) cells.add(slot == 4 ? potion : shaped.ingredients().get(slot).resolveForFirstStack(context));
                    sample(views, id, recipe, cells);
                }
            }
        } else if (recipe instanceof MapExtendingRecipe) {
            for (var map : variants) if (map.has(DataComponents.MAP_ID)) {
                var cells = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, Items.PAPER.getDefaultInstance()));
                cells.set(4, map); sample(views, id, recipe, cells);
            }
            // Server exploration/scale/map-state checks cannot be inferred from an arbitrary index item.
            // The schematic stays useful before acquiring a real map, without inventing its output data.
            add(views, "map-expansion-instructions", Kind.WORLD,
                    List.of(Items.FILLED_MAP.getDefaultInstance(), new ItemStack(Items.PAPER, 8)), ItemStack.EMPTY,
                    Items.CRAFTING_TABLE.getDefaultInstance(),
                    "Surround a known non-exploration filled map with eight paper. Maximum scale is four. The native result schedules scaling when taken; no map id is fabricated here.",
                    false, "Native server recipe: " + id, id);
        } else if (recipe instanceof RepairItemRecipe) {
            for (var item : BuiltInRegistries.ITEM) {
                ItemStack stack = item.getDefaultInstance();
                if (!stack.isDamageableItem() || !stack.isCombineRepairable()) continue;
                stack.setDamageValue(Math.max(1, stack.getMaxDamage() * 3 / 4));
                sample(views, id, recipe, List.of(stack, stack.copy()));
            }
        } else if (recipe instanceof ShieldDecorationRecipe) {
            for (var stack : variants) if (stack.getItem() instanceof net.minecraft.world.item.BannerItem) {
                sample(views, id, recipe, List.of(Items.SHIELD.getDefaultInstance(), stack));
            }
        } else if (recipe instanceof BannerDuplicateRecipe) {
            for (var stack : variants) if (stack.getItem() instanceof net.minecraft.world.item.BannerItem
                    && stack.has(DataComponents.BANNER_PATTERNS)
                    && !stack.get(DataComponents.BANNER_PATTERNS).layers().isEmpty()) {
                sample(views, id, recipe, List.of(stack, stack.getItem().getDefaultInstance()));
            }
        } else if (recipe instanceof BookCloningRecipe) {
            ItemStack book = Items.WRITTEN_BOOK.getDefaultInstance();
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY);
            sample(views, id, recipe, List.of(book, Items.WRITABLE_BOOK.getDefaultInstance()));
        } else if (recipe instanceof FireworkStarRecipe) {
            for (var dye : variants.stream().filter(stack -> stack.has(DataComponents.DYE)).toList()) {
                for (var shape : List.of(ItemStack.EMPTY, Items.FIRE_CHARGE.getDefaultInstance(), Items.FEATHER.getDefaultInstance(),
                        Items.GOLD_NUGGET.getDefaultInstance(), Items.CREEPER_HEAD.getDefaultInstance())) {
                    for (int effects = 0; effects < 4; effects++) {
                        var inputs = new ArrayList<ItemStack>(List.of(Items.GUNPOWDER.getDefaultInstance(), dye));
                        if (!shape.isEmpty()) inputs.add(shape);
                        if ((effects & 1) != 0) inputs.add(Items.DIAMOND.getDefaultInstance());
                        if ((effects & 2) != 0) inputs.add(Items.GLOWSTONE_DUST.getDefaultInstance());
                        sample(views, id, recipe, inputs);
                    }
                }
            }
        } else if (recipe instanceof FireworkStarFadeRecipe) {
            for (var stack : variants) if (stack.has(DataComponents.FIREWORK_EXPLOSION)) {
                for (var dye : variants) if (dye.has(DataComponents.DYE)) {
                    sample(views, id, recipe, List.of(stack, dye));
                    break;
                }
            }
        } else if (recipe instanceof FireworkRocketRecipe) {
            var stars = new java.util.LinkedHashMap<String, ItemStack>();
            for (var variant : variants) if (variant.has(DataComponents.FIREWORK_EXPLOSION)) {
                var explosion = variant.get(DataComponents.FIREWORK_EXPLOSION);
                String key = explosion.shape() + "/" + explosion.hasTrail() + "/" + explosion.hasTwinkle() + "/" + !explosion.fadeColors().isEmpty();
                stars.putIfAbsent(key, variant);
            }
            for (int fuel = 1; fuel <= 3; fuel++) {
                List<ItemStack> input = new ArrayList<>();
                input.add(Items.PAPER.getDefaultInstance());
                for (int count = 0; count < fuel; count++) input.add(Items.GUNPOWDER.getDefaultInstance());
                sample(views, id, recipe, input);
                for (var star : stars.values()) {
                    var withStar = new ArrayList<>(input);
                    withStar.add(star);
                    sample(views, id, recipe, withStar);
                }
            }
        }
    }

    private static void sample(List<RecipeView> views, String recipeId, CraftingRecipe recipe, List<ItemStack> inputs) {
        var client = Minecraft.getInstance();
        var cells = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        for (int index = 0; index < inputs.size(); index++) cells.set(index, inputs.get(index).copyWithCount(1));
        CraftingInput input = CraftingInput.of(3, 3, cells);
        if (!recipe.matches(input, client.level)) return;
        ItemStack output = recipe.assemble(input);
        if (output.isEmpty()) return;
        var remainders = recipe.getRemainingItems(input);
        List<Ingredient> ingredients = new ArrayList<>();
        for (int index = 0; index < input.size(); index++) {
            ItemStack stack = input.getItem(index);
            if (stack.isEmpty()) { ingredients.add(Ingredient.EMPTY); continue; }
            ItemStack returned = remainders.get(index);
            ingredients.add(new Ingredient(List.of(stack), exact(stack).accepts(), null, returned.isEmpty() ? List.of()
                    : List.of(new RecipeView.Returned(stack, List.of(returned)))));
        }
        String generated = identity("crafting", inputs, recipeId);
        boolean firework = recipe instanceof FireworkStarRecipe || recipe instanceof FireworkStarFadeRecipe || recipe instanceof FireworkRocketRecipe;
        Ingredient result = firework ? new Ingredient(List.of(output), candidate -> nexi.core.recipe.VariantQuery.matches(
                output, candidate, candidate.getItem().getDefaultInstance(), (left, right) -> left.is(right.getItem()),
                ItemStack::isSameItemSameComponents)) : exact(output);
        views.add(new RecipeView(generated, Kind.CRAFTING, ingredients, Ingredient.EMPTY, result,
                exact(Items.CRAFTING_TABLE.getDefaultInstance()), new RecipeGrid(input.width(), input.height(), input.size(), false),
                0, 0, stack -> ingredients.stream().anyMatch(ingredient -> ingredient.accepts().test(stack)), null,
                firework ? new nexi.core.recipe.ProcessingFacts.NativePlan("screen.nexi.special_example", true,
                        "Native server recipe: " + recipeId, nexi.core.recipe.ProcessingFacts.Process.FIREWORK_CRAFTING, recipeId)
                        : new Notice("screen.nexi.special_example", true, "Native server recipe: " + recipeId)));
    }

    static void add(List<RecipeView> views, String family, Kind kind, List<ItemStack> inputs, ItemStack output,
            ItemStack station, String description, boolean translated, String source) {
        add(views, family, kind, inputs, output, station, description, translated, source, "");
    }

    private static void add(List<RecipeView> views, String family, Kind kind, List<ItemStack> inputs, ItemStack output,
            ItemStack station, String description, boolean translated, String source, String nativeId) {
        if (output.isEmpty() && kind != Kind.WORLD) return;
        var flags = Minecraft.getInstance().getConnection().enabledFeatures();
        if (!output.isEmpty() && !output.getItem().isEnabled(flags)
                || inputs.stream().anyMatch(stack -> !stack.isEmpty() && !stack.getItem().isEnabled(flags))) return;
        var ingredients = inputs.stream().map(GeneratedRecipes::exact).toList();
        // Namespaced recipe ids belong in the hashed identity. A colon in the family path rejected the
        // map-expansion schematic; keeping the old empty identity preserves other existing bookmarks.
        views.add(new RecipeView(identity(family, inputs, nativeId), kind, ingredients, Ingredient.EMPTY,
                output.isEmpty() ? Ingredient.EMPTY : exact(output),
                station.isEmpty() ? Ingredient.EMPTY : exact(station), new RecipeGrid(Math.max(1, inputs.size()), 1, inputs.size(), true),
                0, 0, stack -> ingredients.stream().anyMatch(ingredient -> ingredient.accepts().test(stack)), null,
                new Notice(description, translated, source)));
    }

    private static String identity(String family, List<ItemStack> inputs, String nativeId) {
        var ops = Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        JsonArray identity = new JsonArray();
        identity.add(nativeId);
        inputs.forEach(stack -> identity.add(stack.isEmpty() ? com.google.gson.JsonNull.INSTANCE : ItemStack.CODEC.encodeStart(ops, stack).getOrThrow()));
        return GeneratedRecipeId.of(family, identity);
    }

    static Ingredient exact(ItemStack stack) {
        if (stack.isEmpty()) return Ingredient.EMPTY;
        return new Ingredient(List.of(stack), candidate -> ItemStack.isSameItemSameComponents(stack, candidate));
    }
}

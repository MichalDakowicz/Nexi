package nexi.client.recipe;

import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import nexi.api.client.RecipeWidgets;
import nexi.client.ingredient.Ingredients;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.ingredient.IngredientProperties;
import nexi.core.recipe.CostFraction;
import nexi.core.recipe.GeneratedRecipeId;
import nexi.core.recipe.ProcessingFacts.Notice;
import nexi.core.recipe.RecipeGrid;

/** Native 26.2 environmental examples. Display facts never simulate a world or mutate server state. */
final class TypedWorldRecipes {
    private static final String SOURCE = "26.2 native vanilla illustration; server rules, loot tables, block states and mod hooks remain authoritative.";
    private TypedWorldRecipes() {}
    static List<RecipeView> build(List<ItemStack> variants) {
        List<RecipeView> views = new ArrayList<>();
        var water = fluid(false, 1000, 1);
        var lava = fluid(true, 1000, 1);
        var waterCatalyst = water.withProperties(IngredientProperties.CATALYST);
        var flowingLava = lava.withProperties(IngredientProperties.CATALYST);
        add(views, "water-source", List.of(waterCatalyst, waterCatalyst), water, Items.AIR.getDefaultInstance(),
                "Two adjacent source blocks can create a water source above solid support or same-fluid source. Requires waterSourceConversion and permits native source-creation hooks.", List.of());
        add(views, "cobblestone", List.of(flowingLava, waterCatalyst), item(Items.COBBLESTONE.getDefaultInstance()), ItemStack.EMPTY,
                "Water meets flowing lava. The lava flow becomes cobblestone; source blocks feed the reusable generator.", List.of());
        add(views, "stone", List.of(flowingLava, waterCatalyst), item(Items.STONE.getDefaultInstance()), ItemStack.EMPTY,
                "Lava flows down into water and forms stone. Keep the source blocks for a reusable generator.", List.of());
        add(views, "obsidian", List.of(lava, waterCatalyst), item(Items.OBSIDIAN.getDefaultInstance()), ItemStack.EMPTY,
                "Water touches a lava source. One lava source is consumed; water remains.", List.of());
        add(views, "basalt", List.of(flowingLava, catalyst(Items.SOUL_SOIL.getDefaultInstance()), catalyst(Items.BLUE_ICE.getDefaultInstance())),
                item(Items.BASALT.getDefaultInstance()), ItemStack.EMPTY,
                "Lava above soul soil with blue ice beside it forms basalt. Feed the flowing lava from a retained source.", List.of());
        add(views, "fill-water-bucket", List.of(item(Items.BUCKET.getDefaultInstance()), water), item(Items.WATER_BUCKET.getDefaultInstance()), ItemStack.EMPTY,
                "Collect a water source in a bucket. Source conversion may replenish it; ultra-warm dimensions evaporate placed water.", List.of());
        add(views, "fill-lava-bucket", List.of(item(Items.BUCKET.getDefaultInstance()), lava), item(Items.LAVA_BUCKET.getDefaultInstance()), ItemStack.EMPTY,
                "Collect one lava source in a bucket.", List.of());
        add(views, "bottle-water", List.of(item(Items.GLASS_BOTTLE.getDefaultInstance()), waterCatalyst),
                item(PotionContents.createItemStack(Items.POTION, Potions.WATER)), ItemStack.EMPTY,
                "Fill a glass bottle at water; the world water block is not consumed.", List.of());
        add(views, "cauldron-bottle", List.of(item(Items.GLASS_BOTTLE.getDefaultInstance()), fluid(false, 1000, 3)),
                item(PotionContents.createItemStack(Items.POTION, Potions.WATER)), Items.CAULDRON.getDefaultInstance(),
                "A water cauldron loses one of three levels. Each level is exactly one third of a bucket.", List.of());
        var candidates = net.minecraft.world.item.ItemStackLinkedSet.createTypeAndComponentsSet();
        variants.stream().filter(stack -> !stack.isEmpty()).forEach(candidates::add);
        BuiltInRegistries.ITEM.forEach(nativeItem -> {
            var stack = nativeItem.getDefaultInstance();
            if (stack.is(ItemTags.CAULDRON_CAN_REMOVE_DYE)) {
                stack.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366CC)); candidates.add(stack);
            } else if (Block.byItem(nativeItem) instanceof ShulkerBoxBlock box && box.getColor() != null) candidates.add(stack);
        });
        for (var stack : candidates) {
            try {
                ItemStack clean = ItemStack.EMPTY;
                if (stack.is(ItemTags.CAULDRON_CAN_REMOVE_DYE) && stack.has(DataComponents.DYED_COLOR)) {
                    clean = stack.copyWithCount(1); clean.remove(DataComponents.DYED_COLOR);
                } else if (Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock box && box.getColor() != null) {
                    clean = stack.transmuteCopy(Items.SHULKER_BOX, 1);
                } else if (stack.getItem() instanceof net.minecraft.world.item.BannerItem) {
                    var patterns = stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
                    if (!patterns.layers().isEmpty()) { clean = stack.copyWithCount(1); clean.set(DataComponents.BANNER_PATTERNS, patterns.removeLast()); }
                }
                if (!clean.isEmpty()) add(views, "cauldron-wash", List.of(item(stack), fluid(false, 1000, 3)), item(clean), Items.CAULDRON.getDefaultInstance(),
                        "Wash dye, one banner pattern layer or shulker color. Other components are preserved. Consumes one water-cauldron level: exactly 1000/3 mB.", List.of());
            } catch (RuntimeException exception) { nexi.Nexi.LOGGER.warn("NEXI washing example failed for {}", stack, exception); }
        }
        for (var block : BuiltInRegistries.BLOCK) {
            if (block.defaultBlockState().is(BlockTags.CONVERTABLE_TO_MUD) && block.asItem() != Items.AIR) {
                var bottle = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                var input = item(bottle).withProperties(new IngredientProperties(CostFraction.ONE, false, 0,
                        List.of(Ingredients.item(Items.GLASS_BOTTLE.getDefaultInstance()))));
                add(views, "mud", List.of(item(block.asItem().getDefaultInstance()), input), item(Items.MUD.getDefaultInstance()), ItemStack.EMPTY,
                        "Use a water bottle on a non-bottom face of a block in #minecraft:convertable_to_mud. Returns the empty bottle.", List.of());
            }
            if (block instanceof TallFlowerBlock && block.asItem() != Items.AIR) add(views, "tall-flower", List.of(
                    item(Items.BONE_MEAL.getDefaultInstance()), catalyst(block.asItem().getDefaultInstance())), item(block.asItem().getDefaultInstance()),
                    ItemStack.EMPTY, "Bone meal on a tall flower drops one additional flower. The planted flower remains; pitcher plants use a different growth mechanic.", List.of());
        }
        var shears = Items.SHEARS.getDefaultInstance();
        var worn = shears.copy(); worn.setDamageValue(1);
        var tool = item(shears).withProperties(new IngredientProperties(CostFraction.ONE, true, 1, List.of(Ingredients.item(worn))));
        add(views, "pumpkin-carve", List.of(item(Items.PUMPKIN.getDefaultInstance()), tool), item(Items.CARVED_PUMPKIN.getDefaultInstance()),
                ItemStack.EMPTY, "Carve a placed pumpkin with shears. Shears take one damage. Vanilla carve/pumpkin loot drops four seeds; server loot tables may change that secondary output.",
                List.of(item(new ItemStack(Items.PUMPKIN_SEEDS, 4))));
        var hoe = Items.IRON_HOE.getDefaultInstance(); var usedHoe = hoe.copy(); usedHoe.setDamageValue(1);
        add(views, "rooted-dirt-till", List.of(item(Items.ROOTED_DIRT.getDefaultInstance()), item(hoe).withProperties(
                        new IngredientProperties(CostFraction.ONE, true, 1, List.of(Ingredients.item(usedHoe))))),
                item(Items.DIRT.getDefaultInstance()), ItemStack.EMPTY,
                "Till rooted dirt into dirt and drop hanging roots. Hoe takes one damage. Native tool-modification hooks can change or cancel this placed-block interaction.",
                List.of(item(Items.HANGING_ROOTS.getDefaultInstance())));
        return List.copyOf(views);
    }
    private static Ingredient fluid(boolean lava, long numerator, long denominator) {
        return Ingredient.typed(List.of(Ingredients.fluid(new FluidStack(lava ? Fluids.LAVA : Fluids.WATER, 1))
                .withAmount(CostFraction.of(numerator, denominator))));
    }
    private static Ingredient item(ItemStack stack) { return GeneratedRecipes.exact(stack); }
    private static Ingredient catalyst(ItemStack stack) { return item(stack).withProperties(IngredientProperties.CATALYST); }
    private static void add(List<RecipeView> views, String family, List<Ingredient> inputs, Ingredient output,
            ItemStack station, String description, List<Ingredient> secondary) {
        JsonArray identity = new JsonArray();
        inputs.forEach(input -> input.alternatives().forEach(value -> identity.add(value.write())));
        output.alternatives().forEach(value -> identity.add(value.write()));
        String id = GeneratedRecipeId.of("world/" + family, identity);
        var recipe = new RecipeView(id, RecipeView.Kind.WORLD, inputs, Ingredient.EMPTY, output,
                station.isEmpty() ? Ingredient.EMPTY : item(station), new RecipeGrid(inputs.size(), 1, inputs.size(), true),
                0, 0, stack -> inputs.stream().anyMatch(input -> input.accepts().test(stack)), null,
                family.equals("bottle-water") ? new nexi.core.recipe.ProcessingFacts.NativePlan(description, false, SOURCE,
                        nexi.core.recipe.ProcessingFacts.Process.WATER_FILLING, "") : new Notice(description, false, SOURCE));
        List<RecipeWidgets.Widget> widgets = new ArrayList<>();
        for (int index = 0; index < inputs.size(); index++) {
            var input = inputs.get(index);
            if (!input.values().isEmpty()) widgets.add(new RecipeWidgets.Tank(new Bounds(index * 20, 0, 18, 36), input, CostFraction.of(1000, 1), false, index));
            else widgets.add(new RecipeWidgets.Slot(new Bounds(index * 20, 9, 18, 18), input, false, index));
        }
        int outputX = inputs.size() * 20 + 28;
        widgets.add(new RecipeWidgets.Draw(new Bounds(outputX - 26, 9, 24, 17), (graphics, x, y, cycle) -> EmiGui.widget(graphics, x, y, 44, 0, 24, 17)));
        widgets.add(new RecipeWidgets.Slot(new Bounds(outputX, 9, 18, 18), output, true, -1));
        for (int index = 0; index < secondary.size(); index++) widgets.add(new RecipeWidgets.Slot(new Bounds(outputX + 20 * (index + 1), 9, 18, 18), secondary.get(index), true, -1));
        views.add(recipe.withWidgets(new RecipeWidgets.Layout(outputX + 20 * (secondary.size() + 1), 36, widgets)));
    }
}

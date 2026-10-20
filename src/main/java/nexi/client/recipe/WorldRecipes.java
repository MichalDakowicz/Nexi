package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.DataMapHooks;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import nexi.Nexi;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;

/** Environmental instructions are illustrations, not recipes that consume catalyst icons in a crafting grid. */
final class WorldRecipes {
    private static final String SOURCE = "26.2 block/data-map illustration; dimension, block states and mod hooks can change interactions.";
    private WorldRecipes() {}

    static List<RecipeView> build() {
        List<RecipeView> views = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            try {
                var stripped = block.builtInRegistryHolder().getData(NeoForgeDataMaps.STRIPPABLES);
                if (stripped != null) tool(views, "world/stripping", block, stripped.strippedBlock(), Items.IRON_AXE.getDefaultInstance(),
                        "Use an axe to strip this block. Shared block-state properties are preserved; tool takes one damage.");
                Block previous = DataMapHooks.getPreviousOxidizedStage(block);
                if (previous != null) tool(views, "world/scraping", block, previous, Items.IRON_AXE.getDefaultInstance(),
                        "Use an axe to remove one oxidation stage. Tool takes one damage.");
                Block unwaxed = DataMapHooks.getBlockUnwaxed(block);
                if (unwaxed != null) tool(views, "world/unwaxing", block, unwaxed, Items.IRON_AXE.getDefaultInstance(),
                        "Use an axe to remove wax. Tool takes one damage.");
                Block waxed = DataMapHooks.getBlockWaxed(block);
                if (waxed != null) add(views, "world/waxing", List.of(block.asItem().getDefaultInstance(), Items.HONEYCOMB.getDefaultInstance()),
                        waxed.asItem().getDefaultInstance(), ItemStack.EMPTY, "Use one honeycomb to wax this block; its block-state properties are preserved.");
                Identifier id = BuiltInRegistries.BLOCK.getKey(block);
                if (id.getNamespace().equals("minecraft") && id.getPath().endsWith("_concrete_powder")) {
                    Identifier outputId = Identifier.fromNamespaceAndPath("minecraft", id.getPath().replace("_powder", ""));
                    if (BuiltInRegistries.BLOCK.containsKey(outputId)) add(views, "world/concrete", List.of(block.asItem().getDefaultInstance()),
                            BuiltInRegistries.BLOCK.getValue(outputId).asItem().getDefaultInstance(), Items.WATER_BUCKET.getDefaultInstance(),
                            "Place concrete powder in contact with water. Water is a reusable environmental catalyst; bucket icon represents water.");
                }
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI world illustration failed for {}", BuiltInRegistries.BLOCK.getKey(block), exception); }
        }
        for (String input : List.of("grass_block", "dirt", "dirt_path")) blockTool(views, "world/tilling", input, "farmland", Items.IRON_HOE.getDefaultInstance(),
                "Till a non-bottom face with air above. Hoe takes one damage; farmland has no collectible item output.", "dirt");
        blockTool(views, "world/coarse_tilling", "coarse_dirt", "dirt", Items.IRON_HOE.getDefaultInstance(), "Till coarse dirt into dirt. Hoe takes one damage.", "dirt");
        for (String input : List.of("grass_block", "dirt", "podzol", "coarse_dirt", "mycelium", "rooted_dirt")) {
            blockTool(views, "world/path", input, "dirt_path", Items.IRON_SHOVEL.getDefaultInstance(),
                    "Use a shovel on a non-bottom face with air above. Shovel takes one damage; path has no collectible item output.", "dirt");
        }
        return views;
    }

    private static void blockTool(List<RecipeView> views, String family, String input, String output, ItemStack tool,
            String description, String displayOutput) {
        // Farmland/path are placed states without items. Label the schematic explicitly instead of
        // inventing a registry item that the player could obtain from this interaction.
        Block from = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(input));
        ItemStack result = output.equals("farmland") || output.equals("dirt_path") ? ItemStack.EMPTY
                : BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(displayOutput)).getDefaultInstance();
        if (add(views, family, List.of(from.asItem().getDefaultInstance(), tool), result, ItemStack.EMPTY,
                description + " Placed result: minecraft:" + output + ".")) returnedTool(views, tool);
    }

    private static void tool(List<RecipeView> views, String family, Block input, Block output, ItemStack tool, String description) {
        if (input.asItem() == Items.AIR || output.asItem() == Items.AIR) return;
        if (add(views, family, List.of(input.asItem().getDefaultInstance(), tool), output.asItem().getDefaultInstance(),
                ItemStack.EMPTY, description)) returnedTool(views, tool);
    }

    private static void returnedTool(List<RecipeView> views, ItemStack tool) {
        if (views.isEmpty()) return;
        RecipeView view = views.removeLast();
        ItemStack returned = tool.copy();
        returned.setDamageValue(1);
        List<Ingredient> inputs = new ArrayList<>(view.inputs());
        inputs.set(inputs.size() - 1, new Ingredient(List.of(tool), GeneratedRecipes.exact(tool).accepts(), null,
                List.of(new RecipeView.Returned(tool, List.of(returned)))));
        views.add(new RecipeView(view.id(), view.kind(), inputs, view.fuel(), view.result(), view.station(), view.grid(),
                view.duration(), view.experience(), view.inputMatch(), view.costEffects(), view.processing()));
    }

    private static boolean add(List<RecipeView> views, String family, List<ItemStack> inputs, ItemStack output, ItemStack station,
            String description) {
        if (inputs.stream().anyMatch(ItemStack::isEmpty)) return false;
        int before = views.size();
        GeneratedRecipes.add(views, family, Kind.WORLD, inputs, output, station, description, false, SOURCE);
        return views.size() > before;
    }
}

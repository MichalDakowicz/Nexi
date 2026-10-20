package nexi.client.recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.ComposterBlock;
import net.neoforged.neoforge.common.Tags;
import nexi.Nexi;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;
import nexi.core.recipe.ProcessingFacts;
import nexi.core.recipe.ProcessingFacts.Compost;
import nexi.core.recipe.ProcessingFacts.Fuel;
import nexi.core.recipe.ProcessingFacts.Key;
import nexi.core.recipe.ProcessingFacts.Station;
import nexi.core.recipe.RecipeGrid;

/** Native default-stack facts. These pages cannot execute transfers or masquerade as crafting formulas. */
final class ProcessingRecipes {
    private ProcessingRecipes() {}

    static List<RecipeView> build() {
        List<RecipeView> views = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM.stream()
                .sorted(Comparator.comparing(value -> BuiltInRegistries.ITEM.getKey(value).toString())).toList()) {
            for (Station station : Station.values()) {
                resolve(new Key("fuel", station.path(), BuiltInRegistries.ITEM.getKey(item).toString())).ifPresent(views::add);
            }
            resolve(new Key("composting", "", BuiltInRegistries.ITEM.getKey(item).toString())).ifPresent(views::add);
        }
        return List.copyOf(views);
    }

    static Optional<RecipeView> resolve(Key key) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.getConnection() == null) return Optional.empty();
        Identifier itemId = Identifier.parse(key.item());
        if (!BuiltInRegistries.ITEM.containsKey(itemId)) return Optional.empty();
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        try {
            ItemStack stack = item.getDefaultInstance().copyWithCount(1);
            if (stack.isEmpty() || !item.requiredFeatures().isSubsetOf(client.getConnection().enabledFeatures())
                    || stack.typeHolder().is(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS)
                    || item instanceof BlockItem block && block.getBlock().defaultBlockState().is(Tags.Blocks.HIDDEN_FROM_RECIPE_VIEWERS)) {
                return Optional.empty();
            }
            if (key.family().equals("fuel")) {
                Station station = java.util.Arrays.stream(Station.values()).filter(s -> s.path().equals(key.station())).findFirst().orElseThrow();
                var type = recipeType(station);
                var facts = Fuel.fromNative(station, stack.getBurnTime(type, client.level.fuelValues()));
                if (facts.isEmpty()) return Optional.empty();
                var remainder = stack.getCraftingRemainder();
                List<RecipeView.Returned> returned = remainder == null ? List.of()
                        : List.of(new RecipeView.Returned(stack, List.of(remainder.create())));
                var input = new Ingredient(List.of(stack), candidate -> {
                    if (!candidate.is(item)) return false;
                    try {
                        return client.level != null && Fuel.fromNative(station,
                                candidate.getBurnTime(type, client.level.fuelValues())).equals(facts)
                                && java.util.Objects.equals(candidate.getCraftingRemainder(), remainder);
                    } catch (RuntimeException exception) {
                        // Component-sensitive hooks can fail on variants absent from our default-stack
                        // examples. Ignore only that match; lookup must remain usable for other items.
                        return false;
                    }
                }, null, returned);
                return Optional.of(new RecipeView(key.id(), Kind.FUEL, List.of(input), Ingredient.EMPTY,
                        Ingredient.EMPTY, ingredient(stationItem(station).getDefaultInstance()),
                        new RecipeGrid(1, 1, 1, true), 0, 0, input.accepts(), null, facts.get()));
            }
            float chance = ComposterBlock.getValue(stack);
            if (!Float.isFinite(chance) || chance <= 0 || chance > 1) return Optional.empty();
            var input = ingredient(stack);
            return Optional.of(new RecipeView(key.id(), Kind.COMPOSTING, List.of(input), Ingredient.EMPTY,
                    ingredient(Items.BONE_MEAL.getDefaultInstance()), ingredient(Items.COMPOSTER.getDefaultInstance()),
                    new RecipeGrid(1, 1, 1, true), 0, 0, input.accepts(), null, new Compost(chance)));
        } catch (RuntimeException exception) {
            // A bad mod fuel/remainder callback must not prevent other native facts from being browsed.
            Nexi.LOGGER.warn("NEXI could not display processing facts {}", key.id(), exception);
            return Optional.empty();
        }
    }

    static Item stationItem(Station station) {
        return switch (station) {
            case FURNACE -> Items.FURNACE;
            case BLAST_FURNACE -> Items.BLAST_FURNACE;
            case SMOKER -> Items.SMOKER;
        };
    }

    private static RecipeType<?> recipeType(Station station) {
        return switch (station) {
            case FURNACE -> RecipeType.SMELTING;
            case BLAST_FURNACE -> RecipeType.BLASTING;
            case SMOKER -> RecipeType.SMOKING;
        };
    }

    private static Ingredient ingredient(ItemStack stack) {
        return new Ingredient(List.of(stack), candidate -> candidate.is(stack.getItem()));
    }
}

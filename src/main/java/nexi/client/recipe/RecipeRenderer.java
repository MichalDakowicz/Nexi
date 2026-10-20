package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;
import nexi.core.grid.SidebarLayout.Bounds;
import org.jspecify.annotations.Nullable;

/** Shared EMI recipe widgets keep bookmarked previews identical to the recipe page. */
final class RecipeRenderer {
    private RecipeRenderer() {}

    private static int informationLines(RecipeView recipe) {
        var screen = Minecraft.getInstance().gui.screen();
        int available = Math.min(nexi.client.library.LibraryConfig.RECIPE_HEIGHT.get() - 85,
                screen == null ? 171 : Math.max(38, screen.height - 157));
        return Math.min(Math.max(0, (available - 26) / 10),
                Math.min(8, Minecraft.getInstance().font.split(ProcessingTooltips.label(recipe.processing()), 140).size()));
    }

    private static int craftingCell(RecipeView recipe) {
        var screen = Minecraft.getInstance().gui.screen();
        int availableWidth = screen == null ? 512 : Math.max(118, screen.width - 96);
        int availableHeight = screen == null ? 240 : Math.max(38, screen.height - 157);
        availableHeight = Math.min(availableHeight, nexi.client.library.LibraryConfig.RECIPE_HEIGHT.get() - 85);
        return Math.max(1, Math.min(18, Math.min((availableWidth - 64) / Math.max(3, recipe.grid().columns()),
                availableHeight / Math.max(3, recipe.grid().rows()))));
    }

    private static int gridWidth(RecipeView recipe) { return Math.max(3, recipe.grid().columns()) * craftingCell(recipe); }
    private static int gridHeight(RecipeView recipe) { return Math.max(3, recipe.grid().rows()) * craftingCell(recipe); }

    static int width(RecipeView recipe) {
        if (recipe.widgets() != null) return Math.max(1, (int) Math.ceil(recipe.widgets().width() * customScale(recipe)));
        return switch (recipe.kind()) {
            case CRAFTING -> gridWidth(recipe) + 64;
            case STONECUTTING -> 76;
            case SMITHING -> 112;
            case FUEL -> 144;
            case COMPOSTING -> 108;
            case INFORMATION, TAG -> 144;
            case BREWING, ANVIL, GRINDSTONE, WORLD -> Math.max(100, Math.min(5, recipe.inputs().size()) * 18 + 46);
            default -> 82;
        };
    }

    static int height(RecipeView recipe) {
        if (recipe.widgets() != null) return Math.max(1, (int) Math.ceil(recipe.widgets().height() * customScale(recipe)));
        return switch (recipe.kind()) {
            case CRAFTING -> Math.max(26, gridHeight(recipe));
            case STONECUTTING, SMITHING, FUEL, COMPOSTING -> 18;
            case INFORMATION, TAG -> 26 + informationLines(recipe) * 10;
            case BREWING, ANVIL, GRINDSTONE, WORLD -> Math.max(1, (recipe.inputs().size() + 4) / 5) * 18;
            default -> 38;
        };
    }

    static List<Tile> tiles(RecipeView recipe, int x, int y) {
        List<Tile> tiles = new ArrayList<>();
        if (recipe.widgets() != null) {
            long cycle = System.currentTimeMillis() / 1000;
            for (var widget : recipe.widgets().widgets()) {
                try {
                    var ingredient = widget.ingredient(cycle);
                    if (ingredient.empty()) continue;
                    var bounds = widgetBounds(recipe, widget.bounds(), x, y);
                    boolean drawnSlot = widget instanceof nexi.api.client.RecipeWidgets.Slot || widget instanceof nexi.api.client.RecipeWidgets.GeneratedSlot;
                    tiles.add(new Tile(bounds,
                            ingredient, drawnSlot, drawnSlot, widget.output() ? recipe.id() : null, widget.input(), recipe.processing()));
                } catch (RuntimeException | LinkageError exception) { widgetFailure(recipe, exception); }
            }
            return List.copyOf(tiles);
        }
        switch (recipe.kind()) {
            case FUEL -> {
                // A on an occupied ingredient must keep the user's item-only favorite behavior, even
                // though fuel pages have no output. A on the flame/text/padding pins the whole page.
                tiles.add(new Tile(new Bounds(x + 18, y, 18, 18), recipe.inputs().getFirst(), true, true,
                        null, 0, recipe.processing()));
                tiles.add(new Tile(new Bounds(x + 126, y, 18, 18), recipe.station(), false, true));
            }
            case COMPOSTING -> {
                tiles.add(new Tile(new Bounds(x, y, 18, 18), recipe.inputs().getFirst(), true, true,
                        null, 0, recipe.processing()));
                tiles.add(new Tile(new Bounds(x + 90, y, 18, 18), recipe.result(), true, true,
                        recipe.id(), -1, recipe.processing()));
            }
            case CRAFTING -> {
                int columns = Math.max(3, recipe.grid().columns());
                int count = columns * Math.max(3, recipe.grid().rows());
                int cellSize = craftingCell(recipe);
                Ingredient[] cells = new Ingredient[count];
                int[] inputIndexes = new int[count];
                java.util.Arrays.fill(cells, Ingredient.EMPTY);
                java.util.Arrays.fill(inputIndexes, -1);
                for (int input = 0; input < recipe.inputs().size(); input++) {
                    var cell = recipe.grid().cell(input);
                    cells[cell.y() / 18 * columns + cell.x() / 18] = recipe.inputs().get(input);
                    inputIndexes[cell.y() / 18 * columns + cell.x() / 18] = input;
                }
                for (int cell = 0; cell < count; cell++) {
                    tiles.add(new Tile(new Bounds(x + cell % columns * cellSize, y + cell / columns * cellSize, cellSize, cellSize), cells[cell], true, true,
                            null, inputIndexes[cell]));
                }
                tiles.add(new Tile(new Bounds(x + gridWidth(recipe) + 38, y + (height(recipe) - 26) / 2,
                        26, 26), recipe.result(), true, true, recipe.id()));
            }
            case INFORMATION, TAG -> tiles.add(new Tile(new Bounds(x, y, 18, 18), recipe.result(), true, true,
                    recipe.id(), -1, recipe.processing()));
            case BREWING, ANVIL, GRINDSTONE, WORLD -> {
                int columns = Math.min(5, Math.max(1, recipe.inputs().size()));
                for (int input = 0; input < recipe.inputs().size(); input++) {
                    tiles.add(new Tile(new Bounds(x + input % columns * 18, y + input / columns * 18, 18, 18),
                            recipe.inputs().get(input), true, true, null, input, recipe.processing()));
                }
                tiles.add(new Tile(new Bounds(x + width(recipe) - 18, y, 18, 18), recipe.result(), true, true,
                        recipe.id(), -1, recipe.processing()));
            }
            case STONECUTTING -> {
                tiles.add(new Tile(new Bounds(x, y, 18, 18), recipe.inputs().getFirst(), true, true, null, 0));
                tiles.add(new Tile(new Bounds(x + 58, y, 18, 18), recipe.result(), true, true, recipe.id()));
            }
            case SMITHING -> {
                for (int input = 0; input < 3; input++) {
                    tiles.add(new Tile(new Bounds(x + input * 18, y, 18, 18), recipe.inputs().get(input), true, true, null, input));
                }
                tiles.add(new Tile(new Bounds(x + 94, y, 18, 18), recipe.result(), true, true, recipe.id()));
            }
            default -> {
                tiles.add(new Tile(new Bounds(x, y + 4, 18, 18), recipe.inputs().getFirst(), true, true, null, 0));
                tiles.add(new Tile(new Bounds(x + 56, y, 26, 26), recipe.result(), true, true, recipe.id()));
                if (!recipe.fuel().stacks().isEmpty()) {
                    // Fuel remains clickable over the flame without adding a visual slot to EMI's layout.
                    tiles.add(new Tile(new Bounds(x + 1, y + 24, 14, 14), recipe.fuel(), false, false,
                            null, recipe.inputs().size()));
                }
            }
        }
        return tiles;
    }

    static void decorations(GuiGraphicsExtractor graphics, RecipeView recipe, int x, int y) {
        if (recipe.widgets() != null) {
            for (var widget : recipe.widgets().widgets()) {
                graphics.pose().pushMatrix();
                try {
                    graphics.pose().translate(x, y); graphics.pose().scale(customScale(recipe), customScale(recipe));
                    widget.render(graphics, widget.bounds().x(), widget.bounds().y(), System.currentTimeMillis() / 1000);
                }
                catch (RuntimeException | LinkageError exception) { widgetFailure(recipe, exception); }
                finally { graphics.pose().popMatrix(); }
            }
            return;
        }
        switch (recipe.kind()) {
            case FUEL -> {
                var fuel = (nexi.core.recipe.ProcessingFacts.Fuel) recipe.processing();
                EmiGui.widget(graphics, x + 1, y + 1, 68, 0, 14, 14);
                long duration = fuel.burnTicks() * 50L;
                int flame = 14 - (int) (Math.floorMod(System.currentTimeMillis(), duration) * 14 / duration);
                EmiGui.widget(graphics, x + 1, y + 15 - flame, 68, 28 - flame, 14, flame);
                var font = Minecraft.getInstance().font;
                graphics.text(font, font.plainSubstrByWidth(ProcessingTooltips.label(fuel).getString(), 84),
                        x + 38, y + 5, 0xFFFFFFFF);
            }
            case COMPOSTING -> {
                EmiGui.widget(graphics, x + 46, y + 1, 44, 0, 24, 17);
                graphics.centeredText(Minecraft.getInstance().font, ProcessingTooltips.label(recipe.processing()),
                        x + 32, y + 5, 0xFFFFFFFF);
                graphics.text(Minecraft.getInstance().font, "×7", x + 73, y + 5, 0xFFFFFFFF);
            }
            case CRAFTING -> {
                EmiGui.widget(graphics, x + gridWidth(recipe) + 6, y + (height(recipe) - 17) / 2, 44, 0, 24, 17);
                if (!recipe.grid().shaped()) {
                    EmiGui.widget(graphics, x + gridWidth(recipe) + 43, y, 95, 0, 16, 13);
                }
            }
            case INFORMATION, TAG -> {
                var font = Minecraft.getInstance().font;
                var lines = font.split(ProcessingTooltips.label(recipe.processing()), 140);
                for (int line = 0; line < informationLines(recipe); line++) {
                    graphics.text(font, lines.get(line), x, y + 24 + line * 10, 0xFFFFFFFF);
                }
            }
            case BREWING, ANVIL, GRINDSTONE, WORLD -> EmiGui.widget(graphics, x + width(recipe) - 44, y + 1, 44, 0, 24, 17);
            case STONECUTTING -> EmiGui.widget(graphics, x + 26, y + 1, 44, 0, 24, 17);
            case SMITHING -> EmiGui.widget(graphics, x + 62, y + 1, 44, 0, 24, 17);
            default -> {
                EmiGui.widget(graphics, x + 24, y + 5, 44, 0, 24, 17);
                long duration = Math.max(1L, recipe.duration() * 50L);
                int progress = (int) (Math.floorMod(System.currentTimeMillis(), duration) * 24 / duration);
                EmiGui.widget(graphics, x + 24, y + 5, 44, 17, progress, 17);
                EmiGui.widget(graphics, x + 1, y + 24, 68, 0, 14, 14);
                if (recipe.kind() == Kind.CAMPFIRE) {
                    EmiGui.widget(graphics, x + 1, y + 24, 68, 14, 14, 14);
                } else {
                    int flame = 14 - (int) (System.currentTimeMillis() % 4000 * 14 / 4000);
                    EmiGui.widget(graphics, x + 1, y + 38 - flame, 68, 28 - flame, 14, flame);
                    graphics.text(Minecraft.getInstance().font, Component.translatable("screen.nexi.experience",
                            String.format(Locale.ROOT, "%.2f", recipe.experience())), x + 26, y + 28, 0xFFFFFFFF);
                }
            }
        }
    }

    static void tile(GuiGraphicsExtractor graphics, Tile tile, long cycle, int mouseX, int mouseY) {
        Bounds bounds = tile.bounds();
        if (tile.background()) {
            int nativeSize = bounds.width() == 26 ? 26 : 18;
            graphics.pose().pushMatrix();
            graphics.pose().translate(bounds.x(), bounds.y());
            graphics.pose().scale(bounds.width() / (float) nativeSize, bounds.height() / (float) nativeSize);
            EmiGui.widget(graphics, 0, 0, nativeSize == 26 ? 18 : 0, 0, nativeSize, nativeSize);
            graphics.pose().popMatrix();
        }
        if (tile.stackVisible()) {
            ItemStack stack = tile.ingredient().at(cycle);
            int itemX = bounds.x() + (bounds.width() - 16) / 2;
            int itemY = bounds.y() + (bounds.height() - 16) / 2;
            if (!tile.ingredient().values().isEmpty()) {
                var value = tile.ingredient().valueAt(cycle);
                if (value != null) nexi.client.ingredient.Ingredients.render(graphics, value, bounds.x() + 1, bounds.y() + 1,
                        Math.max(1, bounds.width() - 2), Math.max(1, bounds.height() - 2), cycle);
            } else if (!stack.isEmpty()) {
                if (bounds.width() < 18) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(bounds.x() + 0.5f, bounds.y() + 0.5f);
                    float scale = Math.max(1, bounds.width() - 1) / 16f;
                    graphics.pose().scale(scale, scale);
                    nexi.client.ingredient.SafeItems.draw(graphics, stack, 0, 0, true);
                    graphics.pose().popMatrix();
                } else {
                    nexi.client.ingredient.SafeItems.draw(graphics, stack, itemX, itemY, true);
                }
            }
            if (bounds.contains(mouseX, mouseY)) {
                graphics.fill(bounds.x() + 1, bounds.y() + 1, bounds.x() + bounds.width() - 1,
                        bounds.y() + bounds.height() - 1, 0x60FFFFFF);
            }
        }
    }

    static void preview(GuiGraphicsExtractor graphics, RecipeView recipe, int x, int y) {
        preview(graphics, recipe, x, y, ItemStack.EMPTY);
    }

    static void preview(GuiGraphicsExtractor graphics, RecipeView recipe, int x, int y, ItemStack output) {
        // EMI's preview uses the recipe-background patch, four pixels of inset and two below the frame.
        EmiGui.patch(graphics, new Bounds(x, y, width(recipe) + 8, height(recipe) + 8), 27, 0, 4, 1);
        decorations(graphics, recipe, x + 4, y + 4);
        long cycle = System.currentTimeMillis() / 1000;
        for (Tile tile : tiles(recipe, x + 4, y + 4)) {
            if (tile.recipe() != null && !output.isEmpty() && tile.ingredient().accepts().test(output)) tile = new Tile(tile.bounds(),
                    new Ingredient(List.of(output), candidate -> ItemStack.isSameItemSameComponents(output, candidate)),
                    tile.background(), tile.stackVisible(), tile.recipe(), tile.input());
            tile(graphics, tile, cycle, Integer.MIN_VALUE, Integer.MIN_VALUE);
        }
        // This component is drawn only for a hovered recipe pin. Keep its shortage tint above the
        // retained item models, while ordinary lookup pages still require hovering their + button.
        graphics.nextStratum();
        missing(graphics, recipe, x + 4, y + 4);
    }

    static void missing(GuiGraphicsExtractor graphics, RecipeView recipe, int x, int y) {
        if (recipe.informational()) return;
        var missing = RecipeAvailability.missing(recipe);
        for (Tile tile : tiles(recipe, x, y)) {
            if (tile.input() >= 0 && missing.contains(tile.input())) {
                Bounds bounds = tile.bounds();
                graphics.fill(bounds.x() + 1, bounds.y() + 1, bounds.x() + bounds.width() - 1,
                        bounds.y() + bounds.height() - 1, 0x80FF2222);
            }
        }
    }

    private static int failureRevision = -1;
    static float customScale(RecipeView recipe) {
        if (recipe.widgets() == null) return 1;
        var screen = Minecraft.getInstance().gui.screen();
        int width = screen == null ? 512 : Math.max(32, screen.width - 80);
        int height = Math.max(18, nexi.client.library.LibraryConfig.RECIPE_HEIGHT.get() - 85);
        if (screen != null) height = Math.min(height, Math.max(18, screen.height - 157));
        return Math.min(1f, Math.min(width / (float) recipe.widgets().width(), height / (float) recipe.widgets().height()));
    }
    static Bounds widgetBounds(RecipeView recipe, Bounds local, int x, int y) {
        float scale = customScale(recipe);
        return new Bounds(x + Math.round(local.x() * scale), y + Math.round(local.y() * scale),
                Math.max(1, Math.round(local.width() * scale)), Math.max(1, Math.round(local.height() * scale)));
    }
    private static final java.util.Set<String> failedWidgets = new java.util.HashSet<>();
    private static void widgetFailure(RecipeView recipe, Throwable exception) {
        if (failureRevision != RecipeCatalog.revision()) { failedWidgets.clear(); failureRevision = RecipeCatalog.revision(); }
        if (failedWidgets.add(recipe.id())) nexi.Nexi.LOGGER.warn("NEXI custom recipe widget failed: {}", recipe.id(), exception);
    }

    record Tile(Bounds bounds, Ingredient ingredient, boolean background, boolean stackVisible, @Nullable String recipe, int input,
            nexi.core.recipe.ProcessingFacts.@Nullable Info processing) {
        Tile(Bounds bounds, Ingredient ingredient, boolean background, boolean stackVisible, @Nullable String recipe, int input) {
            this(bounds, ingredient, background, stackVisible, recipe, input, null);
        }
        Tile(Bounds bounds, Ingredient ingredient, boolean background, boolean stackVisible) {
            this(bounds, ingredient, background, stackVisible, null, -1);
        }

        Tile(Bounds bounds, Ingredient ingredient, boolean background, boolean stackVisible, @Nullable String recipe) {
            this(bounds, ingredient, background, stackVisible, recipe, -1);
        }
    }
}

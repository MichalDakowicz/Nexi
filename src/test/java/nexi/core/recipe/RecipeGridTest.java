package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RecipeGridTest {
    @Test
    void shapedHolesKeepTheirOriginalPositions() {
        var grid = new RecipeGrid(3, 2, 6, true);
        assertEquals(new RecipeGrid.Cell(0, 0), grid.cell(0));
        assertEquals(new RecipeGrid.Cell(18, 0), grid.cell(1));
        assertEquals(new RecipeGrid.Cell(36, 0), grid.cell(2));
        assertEquals(new RecipeGrid.Cell(18, 18), grid.cell(4));
    }

    @Test
    void narrowShapedRecipeCentersWithoutConvertingToShapeless() {
        var grid = new RecipeGrid(1, 2, 2, true);
        assertEquals(new RecipeGrid.Cell(18, 0), grid.cell(0));
        assertEquals(new RecipeGrid.Cell(18, 18), grid.cell(1));
    }

    @Test
    void shapelessRecipeRetainsDuplicateSlotsAndFillsRows() {
        var grid = new RecipeGrid(3, 3, 5, false);
        assertEquals(new RecipeGrid.Cell(0, 0), grid.cell(0));
        assertEquals(new RecipeGrid.Cell(36, 0), grid.cell(2));
        assertEquals(new RecipeGrid.Cell(0, 18), grid.cell(3));
        assertEquals(new RecipeGrid.Cell(18, 18), grid.cell(4));
    }

    @Test
    void twoByTwoRecipeRetainsEmiTopLeftWholeSlotPlacement() {
        var grid = new RecipeGrid(2, 2, 4, true);
        assertEquals(new RecipeGrid.Cell(0, 0), grid.cell(0));
        assertEquals(new RecipeGrid.Cell(18, 18), grid.cell(3));
    }

    @Test
    void invalidDimensionsAndOutOfRangeSlotsFail() {
        assertThrows(IllegalArgumentException.class, () -> new RecipeGrid(0, 3, 1, true));
        assertThrows(IllegalArgumentException.class, () -> new RecipeGrid(3, 3, 10, false));
        assertThrows(IllegalArgumentException.class, () -> new RecipeGrid(3, 3, -1, false));
        var grid = new RecipeGrid(1, 1, 1, true);
        assertThrows(IndexOutOfBoundsException.class, () -> grid.cell(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.cell(1));
    }
}

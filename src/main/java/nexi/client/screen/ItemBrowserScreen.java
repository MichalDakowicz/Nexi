package nexi.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import nexi.client.catalog.ItemCatalog;
import nexi.core.grid.GridPage;
import nexi.client.search.SearchBox;
import nexi.client.search.SearchController;
import nexi.client.recipe.RecipeOverlay;

/** Standalone item catalog; shared recipe navigation handles its item interactions. */
public final class ItemBrowserScreen extends Screen {
    private static final int CELL = 18;
    private static final int GRID_TOP = 58;
    private List<ItemCatalog.Entry> catalog = List.of();
    private List<ItemCatalog.Entry> results = List.of();
    private GridPage grid = new GridPage(1, 1, 0, 0);
    private int left;
    private SearchBox search;
    private Button previous;
    private Button next;

    public ItemBrowserScreen() {
        super(Component.translatable("screen.nexi.browser"));
    }

    @Override
    protected void init() {
        nexi.client.library.SavedItems.enterScreen();
        this.catalog = ItemCatalog.build(this.minecraft);
        int panelWidth = Math.min(540, this.width - 24);
        int columns = Math.max(1, panelWidth / CELL);
        int rows = Math.max(1, (this.height - GRID_TOP - 68) / CELL);
        this.left = (this.width - columns * CELL) / 2;
        this.grid = new GridPage(columns, rows, this.results.size(), this.grid.page());
        this.search = this.addRenderableWidget(new SearchBox(this.left, 28, columns * CELL));
        this.search.onSearchChanged(() -> this.filter(true));
        int controlsY = this.height - 48;
        this.previous = this.addRenderableWidget(Button.builder(Component.literal("<"), button -> this.changePage(-1))
                .bounds(this.left, controlsY, 24, 20).build());
        this.next = this.addRenderableWidget(Button.builder(Component.literal(">"), button -> this.changePage(1))
                .bounds(this.left + columns * CELL - 24, controlsY, 24, 20).build());
        int middleWidth = Math.min(184, Math.max(20, columns * CELL - 56));
        int buttonWidth = (middleWidth - 4) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.nexi.all_recipes"),
                button -> RecipeOverlay.openAll(this))
                .bounds(this.width / 2 - middleWidth / 2, controlsY, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                .bounds(this.width / 2 - middleWidth / 2 + buttonWidth + 4, controlsY, buttonWidth, 20).build());
        this.filter(false);
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.search);
    }

    private void filter(boolean resetPage) {
        this.results = SearchController.filter(this.catalog, ItemCatalog.Entry::document);
        this.grid = new GridPage(this.grid.columns(), this.grid.rows(), this.results.size(),
                resetPage ? 0 : this.grid.page());
        this.updateButtons();
    }

    private void changePage(int delta) {
        this.grid = new GridPage(this.grid.columns(), this.grid.rows(), this.results.size(), this.grid.page() + delta);
        this.updateButtons();
    }

    private void updateButtons() {
        this.previous.active = this.grid.page() > 0;
        this.next.active = this.grid.page() + 1 < this.grid.pageCount();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        List<ItemCatalog.Entry> fresh = ItemCatalog.build(this.minecraft);
        if (fresh != this.catalog) {
            this.catalog = fresh;
            this.filter(false);
        }
        this.search.synchronize();
        graphics.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);
        int right = this.left + this.grid.columns() * CELL;
        graphics.fill(this.left - 2, GRID_TOP - 2, right + 2,
                GRID_TOP + this.grid.rows() * CELL + 2, 0xC0101010);
        for (int index = this.grid.firstIndex(); index < this.grid.endIndex(); index++) {
            int tile = index - this.grid.firstIndex();
            int x = this.left + tile % this.grid.columns() * CELL;
            int y = GRID_TOP + tile / this.grid.columns() * CELL;
            if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL) {
                graphics.fill(x, y, x + CELL, y + CELL, 0x60FFFFFF);
            }
            this.results.get(index).render(graphics, x + 1, y + 1);
        }
        if (this.results.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("screen.nexi.no_results"),
                    this.width / 2, GRID_TOP + 12, 0xFFCCCCCC);
        }
        graphics.centeredText(this.font, Component.translatable("screen.nexi.page",
                this.grid.page() + 1, this.grid.pageCount(), this.results.size()),
                this.width / 2, this.height - 62, 0xFFCCCCCC);
        graphics.centeredText(this.font, Component.translatable("screen.nexi.search_help"),
                this.width / 2, this.height - 18, 0xFFAAAAAA);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (mouseX >= this.left && mouseY >= GRID_TOP) {
            int hovered = this.grid.indexAt((mouseX - this.left) / CELL, (mouseY - GRID_TOP) / CELL);
            if (hovered >= 0) {
                this.results.get(hovered).tooltip(graphics, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX >= this.left && mouseX < this.left + this.grid.columns() * CELL
                && mouseY >= GRID_TOP && mouseY < GRID_TOP + this.grid.rows() * CELL && vertical != 0) {
            this.changePage(vertical > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    public ItemStack hoveredItem(double mouseX, double mouseY) {
        if (mouseX < this.left || mouseY < GRID_TOP) {
            return ItemStack.EMPTY;
        }
        int index = this.grid.indexAt((int) ((mouseX - this.left) / CELL), (int) ((mouseY - GRID_TOP) / CELL));
        return index < 0 ? ItemStack.EMPTY : this.results.get(index).stack();
    }

    public List<ItemCatalog.Entry> catalogSnapshot() {
        return this.catalog;
    }

    public nexi.core.ingredient.@org.jspecify.annotations.Nullable IngredientValue hoveredValue(double mouseX, double mouseY) {
        if (mouseX < this.left || mouseY < GRID_TOP) return null;
        int index = this.grid.indexAt((int) ((mouseX - this.left) / CELL), (int) ((mouseY - GRID_TOP) / CELL));
        return index < 0 ? null : this.results.get(index).value();
    }

    public SearchBox searchBox() { return this.search; }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

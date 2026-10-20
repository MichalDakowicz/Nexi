package nexi.client.library;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LibraryConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<Scope> FAVORITES_SCOPE;
    public static final ModConfigSpec.BooleanValue CRAFT_MOUSE_GESTURES;
    public static final ModConfigSpec.BooleanValue SEARCH_MOD;
    public static final ModConfigSpec.BooleanValue SEARCH_TAGS;
    public static final ModConfigSpec.BooleanValue SEARCH_TOOLTIP;
    public static final ModConfigSpec.BooleanValue SEARCH_SAVED_ITEMS;
    public static final ModConfigSpec.EnumValue<IndexSource> INDEX_SOURCE;
    public static final ModConfigSpec.IntValue RECIPE_WIDTH;
    public static final ModConfigSpec.IntValue RECIPE_HEIGHT;
    public static final ModConfigSpec.EnumValue<nexi.core.ingredient.FluidUnits> FLUID_UNITS;
    public static final ModConfigSpec.BooleanValue INDEX_FLUIDS;
    public static final ModConfigSpec.EnumValue<nexi.core.recipe.CheatAction.Mode> CHEAT_MODE;
    public static final ModConfigSpec.BooleanValue EDIT_MODE;
    public static final ModConfigSpec.BooleanValue OVERLAY_VISIBLE;
    public static final ModConfigSpec.BooleanValue SHOW_MOD_NAMES;
    public static final ModConfigSpec.BooleanValue DEVELOPER;
    public static final ModConfigSpec.BooleanValue TREE_BUTTONS;
    public static final ModConfigSpec.EnumValue<nexi.core.grid.SidebarPlacement.Side> INDEX_SIDE;
    public static final ModConfigSpec.EnumValue<nexi.core.grid.SidebarPlacement.Side> SAVED_SIDE;
    public static final ModConfigSpec.EnumValue<nexi.core.grid.SidebarPlacement.Align> SIDEBAR_HORIZONTAL;
    public static final ModConfigSpec.EnumValue<nexi.core.grid.SidebarPlacement.Align> SIDEBAR_VERTICAL;
    public static final ModConfigSpec.IntValue SIDEBAR_COLUMNS;
    public static final ModConfigSpec.IntValue SIDEBAR_ROWS;
    public static final ModConfigSpec.IntValue SIDEBAR_MARGIN;
    public static final ModConfigSpec.BooleanValue SIDEBAR_HEADER;
    public static final ModConfigSpec.EnumValue<Theme> SIDEBAR_THEME;
    public static final ModConfigSpec.IntValue SCREENSHOT_SCALE;
    public static final ModConfigSpec.BooleanValue JEI_BRIDGE;
    public static final ModConfigSpec.EnumValue<SidebarPage> INDEX_PAGE;
    public static final ModConfigSpec.EnumValue<SidebarPage> SAVED_SUBPANEL;
    public static final ModConfigSpec.EnumValue<BookAction> RECIPE_BOOK_ACTION;
    public static final ModConfigSpec.EnumValue<EffectLayout> EFFECT_LAYOUT;
    public static final ModConfigSpec.BooleanValue GLOBAL_DEFAULTS;
    public static final ModConfigSpec.EnumValue<nexi.core.ingredient.IngredientComparison> ITEM_COMPARISON;
    public static final ModConfigSpec.EnumValue<StationPosition> STATION_POSITION;
    public static final ModConfigSpec.EnumValue<HelpLevel> HELP_LEVEL;

    static {
        var builder = new ModConfigSpec.Builder();
        FAVORITES_SCOPE = builder.comment("SHARED shares favorites and lookup history across this launcher profile.",
                        "WORLD_SERVER keeps independent lists per singleplayer world or multiplayer address.",
                        "Switching scope preserves both lists; changes apply when the next item screen opens.")
                .defineEnum("favoritesScope", Scope.SHARED);
        CRAFT_MOUSE_GESTURES = builder.comment("Alt-click a recipe's + button or saved recipe to craft directly.",
                        "Left: inventory; right: cursor. Shift: up to 64 crafts; Ctrl: one craft.",
                        "Only supported vanilla player/table grids; optional key bindings work independently.")
                .define("craftMouseGestures", true);
        SEARCH_MOD = builder.comment("Include mod names/namespaces in unprefixed search; @ remains explicit.")
                .define("searchModNames", false);
        SEARCH_TAGS = builder.comment("Include tags in unprefixed search; # remains explicit.")
                .define("searchTags", false);
        SEARCH_TOOLTIP = builder.comment("Include tooltip lines in unprefixed search; $ remains explicit.")
                .define("searchTooltips", false);
        SEARCH_SAVED_ITEMS = builder.comment("Apply NEXI search to favorites and lookup-history sidebars as well as the index.",
                        "Disabled by default so existing recipe pins remain reachable while searching the index.")
                .define("searchSavedItems", false);
        INDEX_SOURCE = builder.comment("CREATIVE uses creative variants plus registry fallback; REGISTRY uses default stacks only.",
                        "Changes rebuild the index live; resource-pack edits apply afterwards.")
                .defineEnum("indexSource", IndexSource.CREATIVE);
        RECIPE_WIDTH = builder.comment("Preferred recipe page width in GUI pixels; large grids expand within the viewport.")
                .defineInRange("recipePageWidth", 176, 128, 512);
        RECIPE_HEIGHT = builder.comment("Preferred recipe page height in GUI pixels; constrained by the current viewport.")
                .defineInRange("recipePageHeight", 256, 123, 768);
        FLUID_UNITS = builder.comment("Display units only; native transfer quantities always use millibuckets.")
                .defineEnum("fluidUnits", nexi.core.ingredient.FluidUnits.MILLIBUCKETS);
        INDEX_FLUIDS = builder.comment("Include source fluids in the browser and inventory index.")
                .define("indexFluids", true);
        CHEAT_MODE = builder.comment("Disabled by default. Creation/deletion additionally require native server permission and NEXI server capability.")
                .defineEnum("cheatMode", nexi.core.recipe.CheatAction.Mode.DISABLED);
        EDIT_MODE = builder.comment("Enables Hide shortcut. Shift hides all variants; hidden entries can be recovered in NEXI settings.").define("editMode", false);
        OVERLAY_VISIBLE = builder.comment("Show inventory sidebars. Recipe browsing remains available through configured shortcuts.").define("overlayVisible", true);
        SHOW_MOD_NAMES = builder.comment("Append owning mod name to NEXI ingredient tooltips.").define("displayModNames", true);
        DEVELOPER = builder.comment("Show recipe ids, decorators, defaults and exclusion regions in viewer diagnostics.").define("developerMode", false);
        TREE_BUTTONS = builder.comment("Show recipe-tree shortcut buttons.").define("recipeTreeButtons", true);
        INDEX_SIDE = builder.comment("Index sidebar position; native/menu exclusions always apply.").defineEnum("indexSidebarSide", nexi.core.grid.SidebarPlacement.Side.RIGHT);
        SAVED_SIDE = builder.comment("Saved sidebar position. Choose a different side from the index to avoid overlap.").defineEnum("savedSidebarSide", nexi.core.grid.SidebarPlacement.Side.LEFT);
        SIDEBAR_HORIZONTAL = builder.defineEnum("sidebarHorizontalAlignment", nexi.core.grid.SidebarPlacement.Align.END);
        SIDEBAR_VERTICAL = builder.defineEnum("sidebarVerticalAlignment", nexi.core.grid.SidebarPlacement.Align.START);
        SIDEBAR_COLUMNS = builder.comment("Maximum sidebar columns; shrinks to fit.").defineInRange("sidebarColumns", 12, 1, 32);
        SIDEBAR_ROWS = builder.comment("Maximum sidebar rows; shrinks to fit.").defineInRange("sidebarRows", 64, 1, 64);
        SIDEBAR_MARGIN = builder.defineInRange("sidebarMargin", 2, 0, 64);
        SIDEBAR_HEADER = builder.comment("Show page headers/arrows. Mouse wheel still pages with hidden headers.").define("sidebarHeaders", true);
        SIDEBAR_THEME = builder.defineEnum("sidebarTheme", Theme.TRANSPARENT);
        SCREENSHOT_SCALE = builder.comment("Recipe PNG pixels per GUI pixel. Captures the visible recipe frame with native GPU readback.").defineInRange("recipeScreenshotScale", 2, 1, 4);
        JEI_BRIDGE = builder.comment("Import non-vanilla JEI runtime categories/codec ingredients when JEI 30.25.0.177 is installed.",
                "Opt-in. Static widget layouts supported; interactive JEI widgets stay in JEI. Uses JEI's own transfer handlers.",
                "Apply changes with /nexi reload. This does not load JEI plugins without JEI.").define("jeiRuntimeBridge", false);
        INDEX_PAGE = builder.comment("Independent right/index surface content.").defineEnum("indexSidebarPage", SidebarPage.INDEX);
        SAVED_SUBPANEL = builder.comment("Optional second source below the selected saved page. Independent persistent sources share available cells.")
                .defineEnum("savedSidebarSubpanel", SidebarPage.NONE);
        RECIPE_BOOK_ACTION = builder.comment("Native recipe-book button behavior. Replacements retain the current menu.").defineEnum("recipeBookButtonAction", BookAction.VANILLA);
        EFFECT_LAYOUT = builder.comment("Inventory status-effect placement; visible effect bounds exclude sidebar cells.").defineEnum("inventoryEffectLayout", EffectLayout.VANILLA);
        GLOBAL_DEFAULTS = builder.comment("Opt in to ~/.nexi/client-defaults.json with config/nexi/client-overrides.json taking precedence.",
                "Builtin defaults < global defaults < explicit instance overrides. Native TOML is used when disabled.",
                "Manage export/inheritance in the NEXI overlay; favorite scope still changes on the next item screen.").define("useGlobalDefaults", false);
        ITEM_COMPARISON = builder.comment("Typed viewer ingredient comparison only. Native recipe predicates, saved identity and all transfers remain exact.")
                .defineEnum("itemComparison", nexi.core.ingredient.IngredientComparison.EXACT);
        STATION_POSITION = builder.comment("Recipe workstation strip placement; mouse wheel handles overflow.").defineEnum("recipeWorkstations", StationPosition.BOTTOM);
        HELP_LEVEL = builder.comment("FULL includes gesture help; BASIC keeps short status; NONE hides control help. Ingredient/recipe facts remain available.").defineEnum("hoverHelp", HelpLevel.FULL);
        SPEC = builder.build();
    }

    private LibraryConfig() {}
    public enum Scope { SHARED, WORLD_SERVER }
    public enum IndexSource { CREATIVE, REGISTRY }
    public enum Theme { TRANSPARENT, VANILLA }
    public enum SidebarPage { INDEX, FAVORITES, LOOKUP_HISTORY, CRAFTABLES, CRAFT_HISTORY, NONE }
    public enum BookAction { VANILLA, ALL_RECIPES, TOGGLE_OVERLAY, DISABLED }
    public enum EffectLayout { VANILLA, COMPACT, LEFT, HIDDEN }
    public enum StationPosition { TOP, BOTTOM, HIDDEN }
    public enum HelpLevel { FULL, BASIC, NONE }
    public static int savedSource(SidebarPage page) { return switch (page) {
        case LOOKUP_HISTORY -> 1; case CRAFTABLES -> 2; case CRAFT_HISTORY -> 3; case INDEX -> 4; default -> 0;
    }; }

    public static java.util.Optional<nexi.core.grid.SidebarLayout> sidebar(boolean saved, int width, int height,
            nexi.core.grid.SidebarLayout.Bounds occupied) {
        if (!OVERLAY_VISIBLE.get()) return java.util.Optional.empty();
        return nexi.core.grid.SidebarPlacement.fit(width, height, occupied, (saved ? SAVED_SIDE : INDEX_SIDE).get(),
                SIDEBAR_COLUMNS.get(), SIDEBAR_ROWS.get(), SIDEBAR_MARGIN.get(),
                saved && SAVED_SIDE.get() == nexi.core.grid.SidebarPlacement.Side.LEFT ? nexi.core.grid.SidebarPlacement.Align.START : SIDEBAR_HORIZONTAL.get(),
                SIDEBAR_VERTICAL.get(), SIDEBAR_HEADER.get());
    }
}

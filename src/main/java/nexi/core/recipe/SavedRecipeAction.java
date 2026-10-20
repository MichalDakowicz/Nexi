package nexi.core.recipe;

/** Shared by ordinary sidebar input and recipe-modal input. Ctrl takes precedence over Shift. */
public enum SavedRecipeAction {
    LOOKUP(0), ONE(1), MAXIMUM(64);

    private final int sets;

    SavedRecipeAction(int sets) {
        this.sets = sets;
    }

    public int sets() {
        return this.sets;
    }

    public static SavedRecipeAction of(int button, boolean shift, boolean control, boolean recipeSaved) {
        return button != 0 || !recipeSaved ? LOOKUP : control ? ONE : shift ? MAXIMUM : LOOKUP;
    }
}

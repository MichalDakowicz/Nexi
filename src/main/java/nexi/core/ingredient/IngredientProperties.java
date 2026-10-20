package nexi.core.ingredient;

import java.util.List;
import nexi.core.recipe.CostFraction;

/** Declarative viewer facts; never grant a transfer capability or turn chance into guaranteed stock. */
public record IngredientProperties(CostFraction chance, boolean catalyst, int toolDamage, List<IngredientValue> returned) {
    public static final IngredientProperties NORMAL = new IngredientProperties(CostFraction.ONE, false, 0, List.of());
    public static final IngredientProperties CATALYST = new IngredientProperties(CostFraction.ONE, true, 0, List.of());
    public IngredientProperties {
        if (!chance.probability() || toolDamage < 0) throw new IllegalArgumentException("Invalid ingredient metadata");
        returned = List.copyOf(returned);
    }
}

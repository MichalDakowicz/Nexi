package nexi.api.client;

import java.util.List;
import nexi.core.ingredient.IngredientValue;

/** Shared item/fluid/custom/tag/list contract; quantities belong to each explicit alternative. */
public interface IngredientView {
    List<IngredientValue> alternatives();
    boolean matches(IngredientValue candidate);
    default boolean empty() { return this.alternatives().isEmpty(); }
}

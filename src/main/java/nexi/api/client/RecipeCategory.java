package nexi.api.client;

import java.util.List;
import net.minecraft.network.chat.Component;
import nexi.core.ingredient.IngredientValue;

/** Stable namespaced category with localized title, icon, priority and non-consumed workstations. */
public record RecipeCategory(String id, Component title, IngredientValue icon, int order, List<IngredientValue> workstations) {
    public RecipeCategory {
        net.minecraft.resources.Identifier.parse(id);
        java.util.Objects.requireNonNull(title); java.util.Objects.requireNonNull(icon);
        workstations = List.copyOf(workstations);
    }
}

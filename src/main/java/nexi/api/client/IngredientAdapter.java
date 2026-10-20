package nexi.api.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nexi.core.ingredient.IngredientValue;

/** Custom data stays serialized in IngredientValue; adapters resolve/render only for the current client revision. */
public interface IngredientAdapter {
    String type();
    Component name(IngredientValue value);
    default List<Component> tooltip(IngredientValue value) { return List.of(this.name(value)); }
    void render(GuiGraphicsExtractor graphics, IngredientValue value, int x, int y, int width, int height);
    default boolean available(IngredientValue value) { return true; }
    default boolean matches(IngredientValue expected, IngredientValue candidate) { return expected.sameIdentity(candidate); }
    default List<IngredientValue> index() { return List.of(); }
}

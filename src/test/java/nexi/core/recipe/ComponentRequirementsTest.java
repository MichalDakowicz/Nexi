package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ComponentRequirementsTest {
    @Test
    void potionOrEnchantmentRequirementsKeepVariantsSeparate() {
        var required = Map.of("potion", Optional.of("healing"));
        assertTrue(ComponentRequirements.matches(required.entrySet(), Map.of("potion", "healing")::get));
        assertFalse(ComponentRequirements.matches(required.entrySet(), Map.of("potion", "poison")::get));
    }

    @Test
    void plainToolRecipeAcceptsRenamedDamagedOrEnchantedTool() {
        var required = Map.<String, Optional<?>>of();
        var actual = Map.of("name", "favorite pickaxe", "damage", 8, "enchantments", "efficiency");
        assertTrue(ComponentRequirements.matches(required.entrySet(), actual::get));
    }

    @Test
    void requiredComponentCannotBeAbsent() {
        var required = Map.of("stored_enchantments", Optional.of("sharpness"));
        assertFalse(ComponentRequirements.matches(required.entrySet(), key -> null));
    }

    @Test
    void explicitRemovalRequiresAbsenceWhileUnrelatedComponentsRemainAllowed() {
        var required = Map.of("trim", Optional.empty());
        assertTrue(ComponentRequirements.matches(required.entrySet(), Map.of("name", "armor")::get));
        assertFalse(ComponentRequirements.matches(required.entrySet(), Map.of("trim", "coast")::get));
    }
}

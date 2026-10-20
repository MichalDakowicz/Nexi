package nexi.core.recipe;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeneratedRecipeIdTest {
    @Test void codecObjectOrderAndNumericRepresentationDoNotChangeIdentity() {
        String first = GeneratedRecipeId.of("brewing", JsonParser.parseString("{\"count\":1,\"components\":{\"b\":2,\"a\":1}}"));
        String second = GeneratedRecipeId.of("brewing", JsonParser.parseString("{\"components\":{\"a\":1.0,\"b\":2.0},\"count\":1.0}"));
        assertEquals(first, second);
        assertTrue(first.matches("nexi-generated/brewing/[0-9a-f]{64}"));
    }

    @Test void slotOrderComponentsAndFamiliesRemainDistinct() {
        var first = JsonParser.parseString("[\"item\",{\"potion\":\"water\"}]");
        var second = JsonParser.parseString("[{\"potion\":\"water\"},\"item\"]");
        var third = JsonParser.parseString("[\"item\",{\"potion\":\"awkward\"}]");
        assertNotEquals(GeneratedRecipeId.of("brewing", first), GeneratedRecipeId.of("brewing", second));
        assertNotEquals(GeneratedRecipeId.of("brewing", first), GeneratedRecipeId.of("brewing", third));
        assertNotEquals(GeneratedRecipeId.of("brewing", first), GeneratedRecipeId.of("crafting", first));
    }

    @Test void rejectsUnsafeFamilies() {
        assertThrows(IllegalArgumentException.class, () -> GeneratedRecipeId.of("../Bad family", JsonParser.parseString("[]")));
    }

    @Test void mapExpansionNamespacesBelongInIdentityRatherThanFamilyPath() {
        var vanilla = JsonParser.parseString("[\"minecraft:map_extending\",{\"id\":\"minecraft:filled_map\"},{\"id\":\"minecraft:paper\",\"count\":8}]");
        var custom = JsonParser.parseString("[\"test.maps:custom/map_extending\",{\"id\":\"minecraft:filled_map\"},{\"id\":\"minecraft:paper\",\"count\":8}]");
        String generated = GeneratedRecipeId.of("map-expansion-instructions", vanilla);
        assertTrue(generated.matches("nexi-generated/map-expansion-instructions/[0-9a-f]{64}"));
        assertNotEquals(generated, GeneratedRecipeId.of("map-expansion-instructions", custom));
        assertThrows(IllegalArgumentException.class, () -> GeneratedRecipeId.of("map-expansion-instructions/minecraft:map_extending", vanilla));
    }
}

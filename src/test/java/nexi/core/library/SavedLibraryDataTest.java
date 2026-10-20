package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SavedLibraryDataTest {
    @TempDir Path directory;

    private static JsonObject oldFile() {
        return JsonParser.parseString("""
                {"version":1,"favorites":[{"stack":{"id":"absent:relic","components":{"absent:data":{"v":3}}},
                "recipe":"absent:route/1","uses":false}],"recent":[{"stack":{"id":"minecraft:iron_ingot"},"uses":true}]}
                """).getAsJsonObject();
    }

    @Test
    void originalVersionOneLoadsWithoutLosingUnresolvedComponentsOrLookupMode() {
        var original = oldFile();
        var data = SavedLibraryData.read(original);
        assertEquals(0, data.sidebarSource());
        assertTrue(data.crafted().isEmpty());
        assertEquals(original.get("favorites"), data.write().get("favorites"));
        assertEquals(original.get("recent"), data.write().get("recent"));
    }

    @Test
    void separateScopeFilesKeepHistoryAndSelectionIndependentAcrossAtomicWrites() throws Exception {
        var shared = oldFile();
        var world = oldFile();
        shared.add("crafted", shared.getAsJsonArray("favorites").deepCopy());
        shared.addProperty("sidebarSource", 3);
        world.addProperty("sidebarSource", 2);
        Path sharedPath = this.directory.resolve("shared.json");
        Path worldPath = this.directory.resolve("world.json");
        AtomicFile.write(sharedPath, SavedLibraryData.read(shared).write().toString());
        AtomicFile.write(worldPath, SavedLibraryData.read(world).write().toString());
        var restored = SavedLibraryData.read(JsonParser.parseString(Files.readString(sharedPath)).getAsJsonObject());
        assertEquals(3, restored.sidebarSource());
        assertEquals(shared.get("crafted"), restored.crafted());
        assertEquals(2, SavedLibraryData.read(JsonParser.parseString(Files.readString(worldPath)).getAsJsonObject()).sidebarSource());
    }

    @Test
    void allSidebarChoicesRoundTrip() {
        for (int source = 0; source < 4; source++) {
            var data = new SavedLibraryData(new JsonArray(), new JsonArray(), new JsonArray(), source);
            assertEquals(source, SavedLibraryData.read(data.write()).sidebarSource());
        }
    }

    @Test
    void futureFractionalOrStringVersionsAreRejected() {
        for (String version : new String[]{"2", "1.5", "\"1\"", "null"}) {
            JsonObject root = oldFile();
            root.add("version", JsonParser.parseString(version));
            assertThrows(RuntimeException.class, () -> SavedLibraryData.read(root));
        }
    }

    @Test
    void unknownOrFractionalSelectionAndMalformedHistoryAreRejected() {
        for (String value : new String[]{"-1", "5", "0.5", "\"3\""}) {
            JsonObject root = oldFile();
            root.add("sidebarSource", JsonParser.parseString(value));
            assertThrows(RuntimeException.class, () -> SavedLibraryData.read(root));
        }
        JsonObject root = oldFile();
        root.add("crafted", new JsonObject());
        assertThrows(RuntimeException.class, () -> SavedLibraryData.read(root));
    }

    @Test
    void overCapacityDataFailsRatherThanTruncatingUnresolvedEntries() {
        JsonObject root = oldFile();
        var crafted = new JsonArray();
        for (int index = 0; index < 129; index++) crafted.add(root.getAsJsonArray("favorites").get(0).deepCopy());
        root.add("crafted", crafted);
        assertThrows(IllegalArgumentException.class, () -> SavedLibraryData.read(root));
    }

    @Test
    void writingEnvelopeDoesNotShareMutableArrayWithSerializedResult() {
        var data = SavedLibraryData.read(oldFile());
        var written = data.write();
        written.getAsJsonArray("favorites").remove(0);
        assertEquals(1, data.favorites().size());
    }

    @Test
    void generatedFuelAndCompostPinsKeepExactIdsAndComponentsAcrossRestart() throws Exception {
        var root = oldFile();
        var pins = root.getAsJsonArray("favorites");
        pins.get(0).getAsJsonObject().addProperty("recipe", "nexi-generated/fuel/smelting/absent:fuels/relic");
        var compost = pins.get(0).deepCopy().getAsJsonObject();
        compost.addProperty("recipe", "nexi-generated/composting/absent:plants/flower");
        pins.add(compost);
        Path path = this.directory.resolve("generated.json");
        AtomicFile.write(path, SavedLibraryData.read(root).write().toString());
        var restored = SavedLibraryData.read(JsonParser.parseString(Files.readString(path)).getAsJsonObject());
        assertEquals(pins, restored.favorites());
        assertEquals(root.get("recent"), restored.recent());
    }
}

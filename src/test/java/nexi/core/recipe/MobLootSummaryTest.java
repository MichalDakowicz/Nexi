package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MobLootSummaryTest {
    @Test void dropsKeepPoolConditionsCountsAndLootingWithoutClaimingFixedOdds() {
        var table = JsonParser.parseString("""
                {"pools":[{"rolls":1,"conditions":[{"condition":"minecraft:killed_by_player"}],"entries":[
                {"type":"minecraft:item","name":"minecraft:rotten_flesh","functions":[{"function":"minecraft:set_count","count":{"min":0,"max":2}}]},
                {"type":"minecraft:item","name":"minecraft:iron_ingot","conditions":[{"condition":"minecraft:random_chance","chance":0.025}]}]}]}
                """);
        var drops = MobLootSummary.read(table, id -> null);
        assertEquals(2, drops.size());
        assertTrue(drops.getFirst().details().contains("Killed by player"));
        assertTrue(drops.getFirst().details().contains("Count 0–2"));
        assertTrue(drops.get(1).details().contains("2.5%"));
        assertFalse(drops.getFirst().tag());
    }
    @Test void referencesAndAlternativeBranchesRetainAncestorConditionsAndStopCycles() {
        var root = JsonParser.parseString("""
                {"pools":[{"rolls":1,"entries":[{"type":"minecraft:loot_table","value":"test:shared"}]}]}
                """);
        var shared = JsonParser.parseString("""
                {"pools":[{"entries":[{"type":"minecraft:alternatives","children":[
                {"type":"minecraft:tag","name":"test:wool"},{"type":"minecraft:loot_table","value":"test:shared"}]}]}]}
                """);
        var drops = MobLootSummary.read(root, Map.of("test:shared", shared)::get);
        assertEquals(1, drops.size());
        assertEquals("test:wool", drops.getFirst().id());
        assertTrue(drops.getFirst().tag());
        assertTrue(drops.getFirst().details().contains("conditional possibilities"));
        assertTrue(drops.getFirst().details().contains("Pool rolls: 1"));
    }
    @Test void inlineTablesAndEmptyEntriesDoNotManufactureDrops() {
        var table = JsonParser.parseString("""
                {"pools":[{"entries":[{"type":"minecraft:empty"},
                {"type":"minecraft:loot_table","value":{"pools":[{"entries":[{"type":"minecraft:item","name":"minecraft:bone"}]}]}}]}]}
                """);
        assertEquals("minecraft:bone", MobLootSummary.read(table, id -> null).getFirst().id());
        assertTrue(MobLootSummary.read(JsonParser.parseString("{}"), id -> null).isEmpty());
    }
    @Test void smeltingFlagsSurviveReferencesAndKeepTheirNativeConditionsVisible() {
        var table = JsonParser.parseString("""
                {"functions":[{"function":"minecraft:furnace_smelt","conditions":[{"condition":"minecraft:entity_properties","entity":"this","predicate":{"flags":{"is_on_fire":true}}}]}],
                "pools":[{"entries":[{"type":"minecraft:item","name":"minecraft:porkchop"}]}]}
                """);
        var drop = MobLootSummary.read(table, id -> null).getFirst();
        assertTrue(drop.smelt());
        assertTrue(drop.details().contains("Smelt drop if"));
        assertTrue(drop.details().contains("is on fire: true"));
    }
    @Test void oversizedTablesStopAtBoundedDropCount() {
        var table = new com.google.gson.JsonObject();
        var entries = new com.google.gson.JsonArray();
        for (int i = 0; i < 1000; i++) entries.add(JsonParser.parseString("{\"type\":\"minecraft:item\",\"name\":\"minecraft:bone\"}"));
        table.add("entries", entries);
        assertEquals(512, MobLootSummary.read(table, id -> null).size());
    }
}

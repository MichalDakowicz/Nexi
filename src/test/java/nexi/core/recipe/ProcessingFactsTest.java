package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Random;
import nexi.core.recipe.ProcessingFacts.Compost;
import nexi.core.recipe.ProcessingFacts.Fuel;
import nexi.core.recipe.ProcessingFacts.Key;
import nexi.core.recipe.ProcessingFacts.Station;
import org.junit.jupiter.api.Test;

class ProcessingFactsTest {
    @Test
    void coalHasEightySecondsAndEightStandardSmelts() {
        var fuel = Fuel.fromNative(Station.FURNACE, 1600).orElseThrow();
        assertEquals(1600, fuel.burnTicks());
        assertEquals(80, fuel.seconds());
        assertEquals(8, fuel.items());
    }

    @Test
    void fastStationsHalveBurnDurationAndStandardRecipeDuration() {
        for (var station : new Station[]{Station.BLAST_FURNACE, Station.SMOKER}) {
            var fuel = Fuel.fromNative(station, 1600).orElseThrow();
            assertEquals(800, fuel.burnTicks());
            assertEquals(40, fuel.seconds());
            assertEquals(8, fuel.items());
        }
    }

    @Test
    void nativeTypeSpecificBurnTimeIsNotReplacedByFurnaceValue() {
        assertEquals(3, Fuel.fromNative(Station.SMOKER, 600).orElseThrow().items());
        assertEquals(0.25, Fuel.fromNative(Station.FURNACE, 50).orElseThrow().items());
    }

    @Test
    void oddDurationsFollowNativeIntegerTruncation() {
        assertEquals(33, Fuel.fromNative(Station.BLAST_FURNACE, 67).orElseThrow().burnTicks());
        assertEquals(0.33, Fuel.fromNative(Station.SMOKER, 67).orElseThrow().items());
        assertTrue(Fuel.fromNative(Station.SMOKER, 1).isEmpty());
        assertEquals(1, Fuel.fromNative(Station.FURNACE, 1).orElseThrow().burnTicks());
    }

    @Test
    void zeroBurnNeverBecomesFuel() {
        for (var station : Station.values()) assertTrue(Fuel.fromNative(station, 0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Fuel.fromNative(Station.FURNACE, -1));
        assertThrows(IllegalArgumentException.class, () -> new Fuel(Station.FURNACE, 0));
    }

    @Test
    void largeModdedDurationsDoNotOverflowOrBecomeNegative() {
        for (var station : Station.values()) {
            var fuel = Fuel.fromNative(station, Integer.MAX_VALUE).orElseThrow();
            assertTrue(fuel.seconds() > 0);
            assertTrue(fuel.items() > 0);
            assertTrue(fuel.burnTicks() * 50L > Integer.MAX_VALUE);
        }
    }

    @Test
    void randomizedBurnEquivalenceAccountsForAtMostOneLostTick() {
        var random = new Random(702);
        for (int index = 0; index < 2000; index++) {
            int ticks = 2 + random.nextInt(Integer.MAX_VALUE - 2);
            double normal = Fuel.fromNative(Station.FURNACE, ticks).orElseThrow().items();
            double fast = Fuel.fromNative(Station.SMOKER, ticks).orElseThrow().items();
            assertTrue(normal >= fast && normal - fast < 0.00500001);
        }
    }

    @Test
    void guaranteedCompostNeedsSevenItemsNotOne() {
        assertEquals(7, new Compost(1).expectedItems());
        assertEquals(100, new Compost(1).percent());
    }

    @Test
    void firstGuaranteedLayerReducesAverageForSeeds() {
        assertEquals(21, new Compost(0.3f).expectedItems(), 0.00001);
        assertEquals(30, new Compost(0.3f).percent(), 0.00001);
        assertEquals(13, new Compost(0.5f).expectedItems());
    }

    @Test
    void zeroChanceNeverGetsFiniteCompletionBudget() {
        assertEquals(Double.POSITIVE_INFINITY, new Compost(0).expectedItems());
        assertEquals(0, new Compost(0).percent());
    }

    @Test
    void invalidChancesAreRefusedRatherThanInventingCosts() {
        for (float chance : new float[]{-0.1f, 1.1f, Float.NaN, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new Compost(chance));
        }
    }

    @Test
    void betterCompostNeverNeedsMoreExpectedInputs() {
        double previous = Double.POSITIVE_INFINITY;
        for (int step = 1; step <= 1000; step++) {
            var facts = new Compost(step / 1000f);
            assertTrue(facts.expectedItems() >= 7 && facts.expectedItems() <= previous);
            previous = facts.expectedItems();
        }
    }

    @Test
    void stableKeysKeepFamiliesAndStationsSeparate() {
        var ids = new HashSet<String>();
        for (var station : Station.values()) {
            var key = new Key("fuel", station.path(), "minecraft:coal");
            assertTrue(ids.add(key.id()));
            assertEquals(key, ProcessingFacts.parse(key.id()).orElseThrow());
        }
        var compost = new Key("composting", "", "minecraft:coal");
        assertTrue(ids.add(compost.id()));
        assertEquals(compost, ProcessingFacts.parse(compost.id()).orElseThrow());
    }

    @Test
    void moddedNestedPathsSurviveSavedKeyRoundTrip() {
        for (var key : new Key[]{new Key("fuel", "smelting", "example:fuels/charcoal.2"),
                new Key("composting", "", "example:plants/flower_2")}) {
            assertEquals(key, ProcessingFacts.parse(key.id()).orElseThrow());
        }
    }

    @Test
    void nativeBookUnknownAndMalformedIdsNeverResolveAsGenerated() {
        for (String id : new String[]{"minecraft:coal/0", "book/42", "", "nexi-generated/",
                "nexi-generated/fuel/", "nexi-generated/fuel/unknown/minecraft:coal",
                "nexi-generated/composting/minecraft:", "nexi-generated/composting/Bad:item",
                "nexi-generated/future/minecraft:coal", "nexi-generated/fuel/smelting/minecraft:coal:bad"}) {
            assertTrue(ProcessingFacts.parse(id).isEmpty(), id);
        }
        assertTrue(ProcessingFacts.parse(null).isEmpty());
    }
}

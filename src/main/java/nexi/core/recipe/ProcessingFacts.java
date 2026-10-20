package nexi.core.recipe;

import java.util.Optional;

/** Display facts are deliberately separate from executable recipes and material-plan formulas. */
public final class ProcessingFacts {
    private ProcessingFacts() {}

    public enum Station {
        FURNACE("smelting", 1, 200), BLAST_FURNACE("blasting", 2, 100), SMOKER("smoking", 2, 100);

        private final String path;
        private final int burnDivisor;
        private final int ticksPerItem;

        Station(String path, int burnDivisor, int ticksPerItem) {
            this.path = path;
            this.burnDivisor = burnDivisor;
            this.ticksPerItem = ticksPerItem;
        }

        public String path() { return this.path; }
    }

    public sealed interface Info permits Fuel, Compost, Notice, NativePlan {}

    public enum Process { BREWING, WATER_FILLING, FIREWORK_CRAFTING }

    /** A read-only plan still requires its client adapter to revalidate the native operation. */
    public record NativePlan(String description, boolean translated, String source, Process process, String recipeId) implements Info {
        public NativePlan {
            java.util.Objects.requireNonNull(description); java.util.Objects.requireNonNull(source);
            java.util.Objects.requireNonNull(process); java.util.Objects.requireNonNull(recipeId);
        }
    }

    /** Informational examples carry their own provenance; they are never executable material formulas. */
    public record Notice(String description, boolean translated, String source) implements Info {
        public Notice {
            java.util.Objects.requireNonNull(description);
            java.util.Objects.requireNonNull(source);
        }
    }

    public record Fuel(Station station, int burnTicks) implements Info {
        public Fuel {
            if (station == null || burnTicks <= 0) throw new IllegalArgumentException("Invalid fuel facts");
        }

        public static Optional<Fuel> fromNative(Station station, int nativeTicks) {
            if (station == null || nativeTicks < 0) throw new IllegalArgumentException("Invalid native fuel facts");
            int ticks = nativeTicks / station.burnDivisor;
            return ticks > 0 ? Optional.of(new Fuel(station, ticks)) : Optional.empty();
        }

        public double seconds() { return this.burnTicks / 20.0; }
        public double items() { return (double) this.burnTicks / this.station.ticksPerItem; }
    }

    public record Compost(float chance) implements Info {
        public Compost {
            if (!Float.isFinite(chance) || chance < 0 || chance > 1) {
                throw new IllegalArgumentException("Invalid compost chance");
            }
        }

        // Native addItem guarantees the first layer for a positive chance. Seven independent trials
        // would overstate the expected cost; these are explanatory averages, never inventory budgets.
        public double expectedItems() { return this.chance == 0 ? Double.POSITIVE_INFINITY : 1 + 6.0 / this.chance; }
        public double percent() { return Double.parseDouble(Float.toString(this.chance)) * 100; }
    }

    public record Key(String family, String station, String item) {
        public Key {
            if (!family.equals("fuel") && !family.equals("composting")
                    || family.equals("fuel") && java.util.Arrays.stream(Station.values()).noneMatch(s -> s.path.equals(station))
                    || family.equals("composting") && !station.isEmpty()
                    || !item.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) {
                throw new IllegalArgumentException("Invalid generated recipe key");
            }
        }

        public String id() {
            return "nexi-generated/" + this.family + "/" + (this.station.isEmpty() ? "" : this.station + "/") + this.item;
        }
    }

    public static Optional<Key> parse(String id) {
        if (id == null || !id.startsWith("nexi-generated/")) return Optional.empty();
        String[] parts = id.substring("nexi-generated/".length()).split("/", 3);
        try {
            if (parts.length >= 2 && parts[0].equals("composting")) {
                return Optional.of(new Key("composting", "", id.substring("nexi-generated/composting/".length())));
            }
            if (parts.length == 3 && parts[0].equals("fuel")) return Optional.of(new Key(parts[0], parts[1], parts[2]));
        } catch (IllegalArgumentException exception) {
            // Unknown/future saved ids stay unresolved instead of being rebound to a native recipe.
        }
        return Optional.empty();
    }
}

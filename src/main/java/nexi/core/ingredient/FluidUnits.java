package nexi.core.ingredient;

import nexi.core.recipe.CostFraction;

/** Display conversion only. Inventory/protocol amounts always remain native millibuckets. */
public enum FluidUnits {
    MILLIBUCKETS(1, "mB"), BUCKETS(1000, "B"), LITERS(1000, "L"), DROPLETS(1, "droplets");
    private final long divisor;
    private final String suffix;
    FluidUnits(long divisor, String suffix) { this.divisor = divisor; this.suffix = suffix; }
    public String format(CostFraction millibuckets) {
        CostFraction value = millibuckets.divide(CostFraction.of(this.divisor, 1));
        if (this == DROPLETS) value = value.multiply(CostFraction.of(81, 1));
        return value.display() + " " + this.suffix;
    }
}

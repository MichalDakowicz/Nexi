package nexi.core.recipe;

import java.math.BigInteger;

/** Bounded exact nonnegative ratios. Expected costs never use floating-point inventory arithmetic. */
public record CostFraction(BigInteger numerator, BigInteger denominator) {
    public static final CostFraction ZERO = of(0, 1);
    public static final CostFraction ONE = of(1, 1);

    public CostFraction {
        if (numerator.signum() < 0 || denominator.signum() <= 0) throw new IllegalArgumentException("Invalid cost ratio");
        var divisor = numerator.gcd(denominator);
        numerator = numerator.divide(divisor);
        denominator = denominator.divide(divisor);
        if (numerator.bitLength() > 256 || denominator.bitLength() > 256) throw new ArithmeticException("Cost ratio limit");
    }

    public static CostFraction of(long numerator, long denominator) {
        return new CostFraction(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
    }

    public CostFraction multiply(CostFraction other) {
        return new CostFraction(this.numerator.multiply(other.numerator), this.denominator.multiply(other.denominator));
    }

    public CostFraction divide(CostFraction other) {
        if (other.numerator.signum() == 0) throw new ArithmeticException("Zero cost divisor");
        return new CostFraction(this.numerator.multiply(other.denominator), this.denominator.multiply(other.numerator));
    }

    public long ceil() {
        return this.numerator.add(this.denominator).subtract(BigInteger.ONE).divide(this.denominator).longValueExact();
    }

    public boolean probability() { return this.numerator.compareTo(this.denominator) <= 0; }

    public String display() {
        return this.denominator.equals(BigInteger.ONE) ? this.numerator.toString() : this.numerator + "/" + this.denominator;
    }
}

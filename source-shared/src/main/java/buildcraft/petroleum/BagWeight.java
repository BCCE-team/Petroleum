package buildcraft.petroleum;

import java.math.BigInteger;

final class BagWeight {
    private BigInteger numerator = BigInteger.ZERO;
    private BigInteger denominator = BigInteger.ONE;

    void add(int count, int stackSize) {
        BigInteger size = BigInteger.valueOf(stackSize);
        numerator = numerator.multiply(size).add(denominator.multiply(BigInteger.valueOf(64L * count)));
        denominator = denominator.multiply(size);
        BigInteger divisor = numerator.gcd(denominator);
        numerator = numerator.divide(divisor);
        denominator = denominator.divide(divisor);
    }

    int fitting(int capacity, int stackSize, int count) {
        BigInteger remaining = denominator.multiply(BigInteger.valueOf(capacity)).subtract(numerator);
        if (remaining.signum() <= 0) return 0;
        return remaining.multiply(BigInteger.valueOf(stackSize)).divide(denominator.shiftLeft(6))
                .min(BigInteger.valueOf(count)).intValueExact();
    }

    int scaled(int capacity, int width) {
        return numerator.multiply(BigInteger.valueOf(width)).divide(denominator.multiply(BigInteger.valueOf(capacity)))
                .min(BigInteger.valueOf(width)).intValueExact();
    }

    int wholeUnits() {
        return numerator.divide(denominator).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValueExact();
    }
}

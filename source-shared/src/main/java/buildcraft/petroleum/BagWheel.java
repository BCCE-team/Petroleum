package buildcraft.petroleum;

/** A wheel detent is one selection step; fractional trackpad input accumulates. */
final class BagWheel {
    private double accumulatedX;
    private double accumulatedY;

    int direction(double horizontal, double vertical) {
        if (!Double.isFinite(horizontal) || !Double.isFinite(vertical)) return 0;
        if (accumulatedX != 0 && Math.signum(horizontal) != Math.signum(accumulatedX)) accumulatedX = 0;
        if (accumulatedY != 0 && Math.signum(vertical) != Math.signum(accumulatedY)) accumulatedY = 0;
        accumulatedX += horizontal;
        accumulatedY += vertical;
        int x = (int) accumulatedX;
        int y = (int) accumulatedY;
        accumulatedX -= x;
        accumulatedY -= y;
        return y == 0 ? -Integer.signum(x) : Integer.signum(y);
    }

    static int nextIndex(int previous, int count, int direction) {
        if (count <= 0) return -1;
        if (direction == 0) return previous;
        return Math.floorMod(Math.max(-1, previous - Integer.signum(direction)), count);
    }
}

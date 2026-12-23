package buildcraft.petroleum;

public final class BagWheelTest {
    private static int checks;
    public static void main(String[] args) {
        for (int count = 1; count <= 12; count++) {
            for (int index = -1; index < count; index++) {
                for (int direction : new int[]{-1, 1}) {
                    int expected = Math.max(-1, index - direction);
                    while (expected < 0) expected += count;
                    while (expected >= count) expected -= count;
                    check(BagWheel.nextIndex(index, count, direction) == expected);
                }
            }
        }
        BagWheel wheel = new BagWheel();
        check(wheel.direction(0, .4) == 0);
        check(wheel.direction(0, .4) == 0);
        check(wheel.direction(0, .4) == 1);
        check(wheel.direction(0, -.5) == 0);
        check(wheel.direction(0, -.5) == -1);
        check(wheel.direction(1, 0) == -1);
        check(wheel.direction(-1, 0) == 1);
        check(wheel.direction(1, 1) == 1);
        check(wheel.direction(0, -4) == -1);
        check(wheel.direction(Double.NaN, 0) == 0);
        check(wheel.direction(0, Double.POSITIVE_INFINITY) == 0);
        System.out.println("BagWheel: " + checks + " checks passed");
    }
    private static void check(boolean condition) {
        checks++;
        if (!condition) throw new AssertionError("wheel check " + checks);
    }
}

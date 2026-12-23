package buildcraft.petroleum;

final class BagWeightTest {
    public static void main(String[] args) {
        var obsidian = new BagWeight();
        check(obsidian.scaled(256, 80) == 0, "empty progress bar");
        obsidian.add(64, 64);
        check(obsidian.wholeUnits() == 64 && obsidian.scaled(256, 80) == 20, "a quarter full, not full");
        check(obsidian.fitting(256, 64, 256) == 192, "three stacks still fit");
        obsidian.add(16, 16);
        obsidian.add(1, 1);
        check(obsidian.wholeUnits() == 192 && obsidian.fitting(256, 16, 64) == 16, "mixed stack sizes");
        obsidian.add(64, 64);
        check(obsidian.scaled(256, 80) == 80 && obsidian.fitting(256, 64, 1) == 0, "exactly full");

        var bag = new BagWeight();
        bag.add(64, 64);
        check(bag.fitting(96, 64, 64) == 32 && bag.fitting(96, 16, 16) == 8, "partial transfer");
        var unusual = new BagWeight();
        unusual.add(2, 3);
        check(unusual.fitting(64, 3, 2) == 1, "fractional weights are not rounded before transfer");
        unusual.add(1, 3);
        check(unusual.wholeUnits() == 64 && unusual.fitting(64, 64, 64) == 0, "thirds add up exactly");
        unusual.add(1, 1);
        check(unusual.wholeUnits() == 128 && unusual.scaled(96, 80) == 80 && unusual.fitting(96, 64, 1) == 0,
                "overfilled legacy bags remain readable but reject inserts");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}

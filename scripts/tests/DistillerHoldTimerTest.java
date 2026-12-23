package buildcraft.petroleum;

/** Deterministic server tick-time regression; no wall clock, packet count, or client progress. */
public final class DistillerHoldTimerTest {
    private static int checks;
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
        checks++;
    }

    public static void main(String[] args) {
        var state = DistillerHoldTimer.update(null, "column/north/main", 1000, true);
        check(!state.complete(1000), "first packet cannot assemble immediately");
        for (int i = 0; i < 10_000; i++) state = DistillerHoldTimer.update(state, "column/north/main", 1000, true);
        check(state.startedAt() == 1000 && !state.complete(1000), "duplicate packet spam cannot advance gameplay time");
        for (long tick = 1002; tick <= 1098; tick += 2) {
            state = DistillerHoldTimer.update(state, "column/north/main", tick, true);
            check(!state.complete(tick), "not complete at tick " + tick);
        }
        state = DistillerHoldTimer.update(state, "column/north/main", 1099, true);
        check(!state.complete(1099), "99 ticks is insufficient");
        state = DistillerHoldTimer.update(state, "column/north/main", 1100, true);
        check(state.complete(1100), "100 elapsed server ticks completes");

        // Release, invalid target and different orientation/hand each reset the timer.
        state = DistillerHoldTimer.update(state, "column/north/main", 1101, false);
        check(state == null, "explicit cancel drops session");
        state = DistillerHoldTimer.update(state, "column/north/main", 1200, true);
        check(!state.complete(1200), "release never carries old progress");
        state = DistillerHoldTimer.update(state, null, 1202, true);
        check(state == null, "invalid target clears session");
        state = DistillerHoldTimer.update(state, "column/north/main", 1300, true);
        state = DistillerHoldTimer.update(state, "column/east/main", 1302, true);
        check(state.startedAt() == 1302, "orientation change resets progress");
        state = DistillerHoldTimer.update(state, "column/east/off", 1304, true);
        check(state.startedAt() == 1304, "hand change resets progress");
        state = DistillerHoldTimer.update(state, "other-column/east/off", 1306, true);
        check(state.startedAt() == 1306, "structure change resets progress");

        check(!state.expired(1314), "eight tick tolerance accepted");
        check(state.expired(1315), "heartbeat timeout at nine ticks");
        check(!state.complete(1406), "stale state cannot complete on server clock alone");
        state = DistillerHoldTimer.update(state, "other-column/east/off", 1406, true);
        check(state.startedAt() == 1406 && !state.complete(1406), "resume after timeout starts anew");
        state = DistillerHoldTimer.update(state, "other-column/east/off", 8, true);
        check(state.startedAt() == 8 && !state.complete(8), "backwards/new server clock restarts");
        System.out.println("PASS distiller hold server timer: " + checks + " checks");
    }
}

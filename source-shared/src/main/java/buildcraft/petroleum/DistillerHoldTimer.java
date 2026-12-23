package buildcraft.petroleum;

import java.util.Objects;

/** Pure tick-time state machine: independent of network packet frequency and client clocks. */
final class DistillerHoldTimer {
    static final int REQUIRED_TICKS = 100;
    static final int MAX_HEARTBEAT_GAP = 8;

    record State<T>(T target, long startedAt, long lastHeartbeat) {
        boolean expired(long now) {
            return now < lastHeartbeat || now - lastHeartbeat > MAX_HEARTBEAT_GAP;
        }

        boolean complete(long now) {
            return !expired(now) && now >= startedAt && now - startedAt >= REQUIRED_TICKS;
        }
    }

    private DistillerHoldTimer() {}

    static <T> State<T> update(State<T> previous, T validTarget, long now, boolean holding) {
        if (!holding || validTarget == null) return null;
        if (previous == null || previous.expired(now) || !Objects.equals(previous.target(), validTarget)) {
            return new State<>(validTarget, now, now);
        }
        return new State<>(validTarget, previous.startedAt(), now);
    }
}

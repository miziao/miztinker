package com.mizi.miztinker.util;

/** Shared gesture clock: the gameplay callback fires once, at palm contact. */
public final class WatchTransformationSequence {
    public static final int CONTACT_TICK = 12, DURATION_TICKS = 26;
    private boolean active = true, applied;

    public boolean update(int elapsed, boolean sourceValid, Runnable transformation) {
        if (!active) return false;
        if (!sourceValid) { active = false; return false; }
        if (!applied && elapsed >= CONTACT_TICK) {
            applied = true;
            transformation.run();
        }
        active = elapsed < DURATION_TICKS;
        return active;
    }
}

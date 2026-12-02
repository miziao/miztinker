package com.mizi.miztinker.util;


public final class UltramanCharge {
    public static final int CHARGE_TICKS = 100;
    public static final int RELEASE_TICKS = 6;

    private UltramanCharge() {}

    public static int ticksSince(long startedAt, long now) {
        return (int) Math.min(CHARGE_TICKS, Math.max(0L, now - startedAt) + 1);
    }

}

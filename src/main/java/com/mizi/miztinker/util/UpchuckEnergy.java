package com.mizi.miztinker.util;

/** One block equivalent gives one tick of fuel, 0.05 blocks of range and 0.1 base damage. */
public final class UpchuckEnergy {
    public static final double RANGE_PER_UNIT = 0.05;
    private double units;

    public double units() { return units; }
    public double seconds() { return units / 20; }
    public double range() { return units * RANGE_PER_UNIT; }
    public float damage() { return (float) Math.min(Float.MAX_VALUE, units * 0.1); }
    public boolean hasFuel() { return hasFuel(units); }
    public static boolean hasFuel(double units) { return Double.isFinite(units) && units > 1.0e-8; }
    public void addBlock() { addUnits(1); }
    /** Swallowed creatures contribute their captured current health, including fractions. */
    public void addUnits(double amount) {
        if (Double.isFinite(amount) && amount > 0) units = Math.min(Double.MAX_VALUE / 100, units + amount);
    }
    public void absorb(float damage) {
        if (Float.isFinite(damage) && damage > 0) addUnits(damage / 10.0);
    }
    public void consumeTick() { units = Math.max(0, units - 1); }
}

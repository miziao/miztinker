package com.mizi.miztinker.util;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public final class UpchuckCombat {
    private UpchuckCombat() {}

    public static float splitDamage(float total, int types) {
        if (!(total > 0) || !Float.isFinite(total) || types <= 0) return 0;
        return (float) Math.floor((double) total / types + 0.5);
    }

    /** Every type sees the pre-batch cooldown; the resulting cooldown is retained for the next tick. */
    public static void hurtBatch(LivingEntity target, List<DamageSource> sources, float total) {
        float damage = splitDamage(total, sources.size());
        if (damage <= 0) return;
        int beforeTime = target.invulnerableTime, afterTime = beforeTime;
        float beforeDamage = target.lastHurt, afterDamage = beforeDamage;
        boolean changed = false;
        try {
            for (DamageSource source : sources) {
                if (target.isRemoved() || target.isDeadOrDying()) break;
                target.invulnerableTime = beforeTime;
                target.lastHurt = beforeDamage;
                target.hurt(source, damage);
                if (target.invulnerableTime != beforeTime || target.lastHurt != beforeDamage) {
                    afterTime = Math.max(afterTime, target.invulnerableTime);
                    afterDamage = changed ? Math.max(afterDamage, target.lastHurt) : target.lastHurt;
                    changed = true;
                }
            }
        } finally {
            target.invulnerableTime = afterTime;
            target.lastHurt = afterDamage;
        }
    }
}

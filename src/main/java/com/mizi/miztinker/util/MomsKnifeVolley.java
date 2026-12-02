package com.mizi.miztinker.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

import java.util.UUID;

/** Symmetric knife spread and the persistent return count for a single throw. */
public final class MomsKnifeVolley {
    public static final int MAX_KNIVES = 16;
    private static final ResourceLocation STATE = ResourceLocation.fromNamespaceAndPath("miztinker", "moms_knife_volley");

    private MomsKnifeVolley() {}

    public static long count(int multishotLevel) {
        return 1L + Math.min(MAX_KNIVES - 1, Math.max(0, multishotLevel));
    }

    public static Vec3 direction(Vec3 forward, float yaw, long index, long count) {
        double step = Math.min(10.0, 60.0 / Math.max(1L, count - 1));
        double angle = Math.toRadians((index - (count - 1) * 0.5) * step);
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
        return forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle))).normalize();
    }

    public static void begin(ModDataNBT data, UUID volley, long count) {
        CompoundTag state = new CompoundTag();
        state.putUUID("Volley", volley);
        state.putLong("Remaining", count);
        data.put(STATE, state);
    }

    /** Returns true only when the last knife of this tool's current volley has finished. */
    public static boolean finish(ModDataNBT data, UUID volley) {
        CompoundTag state = data.get(STATE, CompoundTag::getCompound);
        if (!state.hasUUID("Volley") || !state.getUUID("Volley").equals(volley)) return false;
        long remaining = Math.max(0L, state.getLong("Remaining") - 1L);
        if (remaining == 0) {
            data.remove(STATE);
            return true;
        }
        state.putLong("Remaining", remaining);
        return false;
    }
}

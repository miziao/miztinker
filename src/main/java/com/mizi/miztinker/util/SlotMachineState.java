package com.mizi.miztinker.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import slimeknights.tconstruct.library.tools.nbt.IModDataView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public final class SlotMachineState {
    public static final ResourceLocation HISTORY = ResourceLocation.fromNamespaceAndPath("miztinker", "slot_machine_history");

    private SlotMachineState() { }

    /** Results are append-only. Lowering or removing the modifier never erases previous draws. */
    public static boolean ensureDraws(ModDataNBT data, int level, IntUnaryOperator random) {
        CompoundTag history = data.getCompound(HISTORY);
        boolean changed = false;
        for (int draw = 1; draw <= level / 3; draw++) {
            String key = Integer.toString(draw);
            if (!history.contains(key)) {
                history.putInt(key, SlotMachineRules.draw(random).encode());
                changed = true;
            }
        }
        if (changed) data.put(HISTORY, history);
        return changed;
    }

    public static List<SlotMachineRules.Result> results(IModDataView data, int level) {
        CompoundTag history = data.getCompound(HISTORY);
        List<SlotMachineRules.Result> results = new ArrayList<>();
        for (int draw = 1; draw <= level / 3; draw++) {
            String key = Integer.toString(draw);
            if (history.contains(key, Tag.TAG_INT)) {
                SlotMachineRules.Result result = SlotMachineRules.Result.decode(history.getInt(key));
                if (result != null) results.add(result);
            }
        }
        return results;
    }
}

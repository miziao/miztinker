package com.mizi.miztinker.tcon_gun;

import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.StatsNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.stat.INumericToolStat;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ToolStatId;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Objects;
import java.util.Map;

/** A temporary gun owned by the mount, with an explicit inverse for saving or dropping it. */
public final class GunMountStats {
    public static final String ACTIVE_MARKER = "miztinker:gun_mount_active";
    private static final String[] DERIVED = {"tic_stats", "tic_modifiers", "tic_multipliers", "tic_volatile_data"};
    private static final String[] PART_STATS = {"tconstruct:durability", "tconguns:gun_velocity",
        "tconguns:gun_accuracy", "tconguns:gun_recoil", "tconguns:gun_recoil_return"};
    private final CompoundTag nativeData;
    private final ItemStack gun;
    private final Set<String> restoredKeys = new LinkedHashSet<>();

    public GunMountStats(ItemStack originalGun, ItemStack mount) {
        gun = originalGun.copyWithCount(1);
        nativeData = new CompoundTag();
        CompoundTag data = gun.getOrCreateTag();
        for (String key : DERIVED) {
            restoredKeys.add(key);
            if (data.contains(key)) nativeData.put(key, data.get(key).copy());
        }
        var gunTool = ToolStack.from(gun);
        var mountTool = ToolStack.from(mount);
        StatsNBT stats = combineStats(gunTool.getStats(), mountTool.getStats());
        var modifiers = ModifierNBT.builder();
        modifiers.add(gunTool.getModifiers());
        modifiers.add(mountTool.getModifiers());
        data.put("tic_stats", stats.serializeToNBT());
        ModifierNBT combined = modifiers.build();
        data.put("tic_modifiers", combined.serializeToNBT());
        data.putBoolean(ACTIVE_MARKER, true);
        ToolStack view = ToolStack.from(gun);
        ToolDataNBT volatileData = new ToolDataNBT();
        view.getHook(ToolHooks.VOLATILE_DATA).addVolatileData(view, volatileData);
        for (ModifierEntry entry : combined) {
            entry.getHook(ModifierHooks.VOLATILE_DATA).addVolatileData(view, entry, volatileData);
        }
        data.put("tic_volatile_data", volatileData.getCopy());
        CompoundTag beforeRaw = data.copy();
        view = ToolStack.from(gun);
        for (ModifierEntry entry : combined) entry.getHook(ModifierHooks.RAW_DATA).addRawData(view, entry, view.getRestrictedNBT());
        Set<String> rawKeys = new LinkedHashSet<>(beforeRaw.getAllKeys());
        rawKeys.addAll(data.getAllKeys());
        for (String key : rawKeys) {
            if (!restoredKeys.contains(key) && !Objects.equals(beforeRaw.get(key), data.get(key))
                    && !key.equals("Damage") && !key.equals("tic_broken") && !key.equals("tic_persistent")) {
                restoredKeys.add(key);
                if (beforeRaw.contains(key)) nativeData.put(key, beforeRaw.get(key).copy());
            }
        }
    }

    public ItemStack gun() { return gun; }

    public static boolean isEnhanced(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(ACTIVE_MARKER);
    }

    public static StatsNBT combineStats(StatsNBT gun, StatsNBT mount) {
        Set<IToolStat<?>> stats = new LinkedHashSet<>(gun.getContainedStats());
        stats.addAll(mount.getContainedStats());
        // StatsNBT omits values equal to a stat's default. A barrel still contributes accuracy 1.
        for (String name : PART_STATS) {
            IToolStat<?> stat = ToolStats.getToolStat(new ToolStatId(name));
            if (stat != null) stats.add(stat);
        }
        CompoundTag result = gun.serializeToNBT();
        for (IToolStat<?> stat : stats) {
            if (stat instanceof INumericToolStat<?> && (mount.hasStat(stat) || isPartStat(stat))) {
                Object a = gun.get(stat), b = mount.get(stat);
                if (a instanceof Number left && b instanceof Number right) {
                    writeNumber(result, stat, left.doubleValue() + right.doubleValue());
                }
            }
        }
        // Native recoil is bullet recoil * (1 + gun bonus), so -1 means an exact zero multiplier.
        result.putFloat("tconguns:gun_recoil", -1F);
        return StatsNBT.readFromNBT(result);
    }

    private static boolean isPartStat(IToolStat<?> stat) {
        for (String name : PART_STATS) if (name.equals(stat.getName().toString())) return true;
        return false;
    }

    private static <T> void writeNumber(CompoundTag result, IToolStat<T> stat, double value) {
        if (!Double.isFinite(value)) return;
        T combined = stat.deserialize(new JsonPrimitive(value));
        if (!isSignedBonus(stat)) combined = stat.clamp(combined);
        Tag encoded = stat.write(combined);
        if (encoded != null) result.put(stat.getName().toString(), encoded);
    }

    private static boolean isSignedBonus(IToolStat<?> stat) {
        String name = stat.getName().toString();
        return name.equals("tconguns:gun_recoil") || name.equals("tconguns:gun_recoil_return") || name.equals("tconguns:gun_velocity");
    }

    /** Gun handles supply signed bonuses, but upstream 0.1.0 declares a positive minimum for them. */
    public static StatsNBT buildSupportStats(ModifierStatsBuilder builder, Map<IToolStat<?>, Object> builders) {
        CompoundTag stats = builder.build().serializeToNBT();
        for (var entry : builders.entrySet()) {
            IToolStat<?> stat = entry.getKey();
            if (isSignedBonus(stat)) {
                Object raw = stat.build(builder, entry.getValue());
                if (raw instanceof Number number && Double.isFinite(number.doubleValue())) {
                    writeNumber(stats, stat, number.doubleValue());
                }
            }
        }
        return StatsNBT.readFromNBT(stats);
    }

    /** Preserves changed ammunition, damage and persistent trait data, without baking the support bonus in. */
    public ItemStack cleanCopy() {
        ItemStack clean = gun.copyWithCount(1);
        CompoundTag data = clean.getOrCreateTag();
        int damage = data.getInt("Damage");
        for (String key : restoredKeys) {
            if (nativeData.contains(key)) data.put(key, nativeData.get(key).copy());
            else data.remove(key);
        }
        data.remove(ACTIVE_MARKER);
        ToolStack tool = ToolStack.from(clean);
        tool.rebuildStats();
        tool.setDamage(Math.min(Math.max(damage, 0), tool.getStats().getInt(ToolStats.DURABILITY)));
        return clean;
    }
}

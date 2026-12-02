package com.mizi.miztinker.modifier.hook;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.Collection;
import java.util.function.Predicate;


@FunctionalInterface
public interface FlightModifierHook {
    FlightModifierHook NONE = (tool, entry, player, slot) -> false;
    FlightModifierHook ARMOR = (tool, entry, player, slot) -> slot.isArmor();
    FlightModifierHook HELD = (tool, entry, player, slot) -> slot.getType() == EquipmentSlot.Type.HAND;

    boolean canFly(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot);

    default int getFlightPriority(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) { return 0; }

    default void onFlyingTick(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {}

    static FlightModifierHook armorWhen(Predicate<Player> condition) {
        return (tool, entry, player, slot) -> slot.isArmor() && condition.test(player);
    }

    static FlightModifierHook heldWithDurability(int damage, int intervalTicks) {
        return new DurabilityFlight(damage, intervalTicks);
    }

    record DurabilityFlight(int damage, int intervalTicks) implements FlightModifierHook {
        public DurabilityFlight {
            if (damage <= 0 || intervalTicks <= 0) throw new IllegalArgumentException("Flight damage and interval must be positive");
        }

        @Override
        public boolean canFly(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            return HELD.canFly(tool, entry, player, slot);
        }

        @Override
        public int getFlightPriority(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) { return -1; }

        @Override
        public void onFlyingTick(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            if (player.level().getGameTime() % intervalTicks == 0) {
                ToolDamageUtil.damage(tool, damage, player, player.getItemBySlot(slot));
            }
        }
    }

    record AllMerger(Collection<FlightModifierHook> modules) implements FlightModifierHook {
        private FlightModifierHook selected(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            FlightModifierHook selected = null;
            int priority = Integer.MIN_VALUE;
            for (FlightModifierHook module : modules) {
                if (module.canFly(tool, entry, player, slot)) {
                    int candidate = module.getFlightPriority(tool, entry, player, slot);
                    if (selected == null || candidate > priority) { selected = module; priority = candidate; }
                }
            }
            return selected;
        }

        @Override
        public boolean canFly(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            return selected(tool, entry, player, slot) != null;
        }

        @Override
        public int getFlightPriority(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            FlightModifierHook selected = selected(tool, entry, player, slot);
            return selected == null ? Integer.MIN_VALUE : selected.getFlightPriority(tool, entry, player, slot);
        }

        @Override
        public void onFlyingTick(IToolStackView tool, ModifierEntry entry, Player player, EquipmentSlot slot) {
            FlightModifierHook selected = selected(tool, entry, player, slot);
            if (selected != null) selected.onFlyingTick(tool, entry, player, slot);
        }
    }
}

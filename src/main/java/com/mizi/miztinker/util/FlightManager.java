package com.mizi.miztinker.util;

import com.mizi.miztinker.modifier.hook.FlightModifierHook;
import com.mizi.miztinker.modifier.hook.MiztinkerHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

@Mod.EventBusSubscriber(modid = "miztinker", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FlightManager {
    private static final String STATE_KEY = "miztinker:modifier_flight";
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private FlightManager() {}

    private record Source(IToolStackView tool, ModifierEntry entry, FlightModifierHook hook,
                          EquipmentSlot slot, ItemStack stack, int priority) {
        boolean available(ServerPlayer player) {
            return player.getItemBySlot(slot) == stack && !tool.isBroken() && hook.canFly(tool, entry, player, slot);
        }
    }

    private static Source findSource(ServerPlayer player) {
        Source selected = null;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof IModifiable)) continue;
            IToolStackView tool = ToolStack.from(stack);
            if (tool.isBroken()) continue;
            for (ModifierEntry entry : tool.getModifierList()) {
                FlightModifierHook hook = entry.getHook(MiztinkerHooks.FLIGHT);
                if (!hook.canFly(tool, entry, player, slot)) continue;
                int priority = hook.getFlightPriority(tool, entry, player, slot);
                if (selected == null || priority > selected.priority) {
                    selected = new Source(tool, entry, hook, slot, stack, priority);
                }
            }
        }
        return selected;
    }

    private static FlightState readState(CompoundTag data) {
        CompoundTag state = data.getCompound(STATE_KEY);
        boolean owned = state.getBoolean("Owned");
        boolean originalMayfly = state.getBoolean("OriginalMayfly");
        // Migrate the old Ultraman ownership flag, rather than mistaking it for external flight.
        if (!owned && data.getBoolean("miztinker:ultraman_flight_granted")) {
            owned = true;
            originalMayfly = data.getBoolean("miztinker:ultraman_original_flight");
        }
        data.remove("miztinker:ultraman_flight_granted");
        data.remove("miztinker:ultraman_original_flight");
        return new FlightState(owned, originalMayfly);
    }

    private static void saveState(CompoundTag data, FlightState state) {
        if (!state.isOwned()) { data.remove(STATE_KEY); return; }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Owned", true);
        tag.putBoolean("OriginalMayfly", state.hasIndependentFlight());
        data.put(STATE_KEY, tag);
    }

    private static void update(ServerPlayer player, boolean payCost) {
        var abilities = player.getAbilities();
        boolean oldMayfly = abilities.mayfly;
        boolean oldFlying = abilities.flying;
        CompoundTag data = player.getPersistentData();
        FlightState state = readState(data);
        boolean nativeFlight = player.isCreative() || player.isSpectator();
        Source source = player.isAlive() && !nativeFlight ? findSource(player) : null;
        state.update(abilities, source != null, nativeFlight);
        if (payCost && source != null && abilities.flying && !state.hasIndependentFlight()) {
            source.hook.onFlyingTick(source.tool, source.entry, player, source.slot);
            // A paid source may break this tick. Fall back to another source before revoking.
            if (!source.available(player)) {
                state.update(abilities, findSource(player) != null, nativeFlight);
            }
        }
        saveState(data, state);
        if (oldMayfly != abilities.mayfly || oldFlying != abilities.flying) player.onUpdateAbilities();
    }

    public static void refresh(ServerPlayer player) { update(player, false); }

    private static void release(ServerPlayer player) {
        var abilities = player.getAbilities();
        FlightState state = readState(player.getPersistentData());
        boolean changed = state.update(abilities, false, player.isCreative() || player.isSpectator());
        saveState(player.getPersistentData(), state);
        if (changed) player.onUpdateAbilities();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) update(player, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, false);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) release(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) release(player);
    }
}

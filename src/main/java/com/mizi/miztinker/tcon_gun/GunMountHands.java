package com.mizi.miztinker.tcon_gun;

import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Projects a mounted gun into the hand without putting a duplicate in the player's inventory. */
public final class GunMountHands {
    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();
    private GunMountHands() {}

    @Nullable
    public static TinkerGunMountEntity mount(Player player) {
        return player.getVehicle() instanceof TinkerGunMountEntity mount && mount.isUsing(player) ? mount : null;
    }

    @Nullable
    public static ItemStack get(Player player, EquipmentSlot slot) {
        Scope scope = scope(player);
        if (scope != null) {
            if (slot == EquipmentSlot.MAINHAND) return scope.main;
            if (slot == EquipmentSlot.OFFHAND) return scope.off;
        }
        TinkerGunMountEntity mount = mount(player);
        return mount != null && slot == EquipmentSlot.MAINHAND ? mount.getGun() : null;
    }

    public static boolean set(Player player, EquipmentSlot slot, ItemStack stack) {
        Scope scope = scope(player);
        if (scope != null) {
            if (slot == EquipmentSlot.MAINHAND) { scope.main = stack; return true; }
            if (slot == EquipmentSlot.OFFHAND) { scope.off = stack; return true; }
        }
        // Equipment updates and item callbacks must never write the projected gun into an inventory slot.
        return slot == EquipmentSlot.MAINHAND && (mount(player) != null || GunMountStats.isEnhanced(stack));
    }

    @Nullable
    private static Scope scope(Player player) {
        for (Scope scope = CURRENT.get(); scope != null; scope = scope.previous) {
            if (scope.owner == player) return scope;
        }
        return null;
    }

    public static Scope attack(LivingEntity owner) { return new Scope(owner); }

    public static final class Scope implements AutoCloseable {
        private final LivingEntity owner;
        private final Scope previous;
        private ItemStack main, off;

        private Scope(LivingEntity owner) {
            this.owner = owner;
            main = owner.getMainHandItem();
            off = owner.getOffhandItem();
            previous = CURRENT.get();
            CURRENT.set(this);
        }

        @Override public void close() {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }
}

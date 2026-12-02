package com.mizi.miztinker.util;

import com.mizi.miztinker.modifier.modifiers.Ghostfreak;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.GhostfreakStatePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "miztinker", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GhostfreakState {
    private static final String ENABLED = "miztinker:ghostfreak_enabled";
    private static final String PHASING = "miztinker:ghostfreak_phasing";
    private static final Map<UUID, Boolean> CLIENT_STATES = new HashMap<>();

    private GhostfreakState() {}

    public static boolean isEnabled(Player player) {
        return player.level().isClientSide ? CLIENT_STATES.getOrDefault(player.getUUID(), false)
                : player.getPersistentData().getBoolean(ENABLED);
    }

    public static void receiveClient(UUID id, boolean enabled) {
        if (enabled) CLIENT_STATES.put(id, true);
        else CLIENT_STATES.remove(id);
    }

    public static void clearClient() { CLIENT_STATES.clear(); }

    public static boolean hasWatch(Player player) {
        return WatchTransformation.hasModifier(player, Ghostfreak.ID);
    }

    /** Query real fluid volumes: flying/noPhysics can bypass the vanilla fluid contact cache. */
    public static boolean touchesFluid(Player player) {
        return touchesFluid(player.getBoundingBox(), player.level());
    }

    public static boolean touchesFluid(AABB box, BlockGetter level) {
        AABB bounds = box.deflate(0.000001D);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) {
            var fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && pos.getY() + fluid.getHeight(level, pos) > bounds.minY) return true;
        }
        return false;
    }

    // A death event may already have zero health. It must still be cancellable in ghost form.
    public static boolean isEffective(Player player) {
        return isEnabled(player) && !player.isRemoved() && !player.isSpectator() && hasWatch(player) && !touchesFluid(player);
    }

    public static void setEnabled(ServerPlayer player, boolean enabled) {
        boolean changed = isEnabled(player) != enabled;
        if (enabled) player.getPersistentData().putBoolean(ENABLED, true);
        else player.getPersistentData().remove(ENABLED);
        if (changed) MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet(player));
        updatePhysics(player);
    }

    public static GhostfreakStatePacket packet(Player player) {
        return new GhostfreakStatePacket(player.getUUID(), isEnabled(player));
    }

    /** Also called immediately after Player.tick resets noPhysics to the spectator flag. */
    public static void updatePhysics(Player player) {
        if (player.level().isClientSide && !player.isLocalPlayer()) return;
        if (player instanceof ServerPlayer serverPlayer && isEnabled(player)
                && (!hasWatch(player) || !player.isAlive() || player.isSpectator())) {
            setEnabled(serverPlayer, false);
            return;
        }
        boolean wasPhasing = player.getPersistentData().getBoolean(PHASING);
        boolean effective = isEffective(player);
        if (player instanceof ServerPlayer serverPlayer && wasPhasing != effective) FlightManager.refresh(serverPlayer);
        if (effective) {
            boolean wasFlying = player.getAbilities().flying;
            player.noPhysics = true;
            player.setOnGround(false);
            player.horizontalCollision = false;
            player.verticalCollision = false;
            player.verticalCollisionBelow = false;
            player.minorHorizontalCollision = false;
            player.getAbilities().flying = true;
            player.fallDistance = 0;
            if (!wasFlying && player instanceof ServerPlayer) player.onUpdateAbilities();
            player.getPersistentData().putBoolean(PHASING, true);
        } else if (wasPhasing) {
            player.noPhysics = player.isSpectator();
            player.fallDistance = 0;
            player.getPersistentData().remove(PHASING);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer) updatePhysics(event.player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isEffective(player)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isEffective(player)) {
            event.setCanceled(true);
            player.setHealth(Math.max(0.5F, Math.min(player.getHealth(), player.getMaxHealth())));
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target) {
            MiztinkerNetwork.sendToPlayer(packet(target), observer);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reset(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reset(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reset(player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reset(player);
    }

    private static void reset(ServerPlayer player) {
        setEnabled(player, false);
        // Respawn creates a new Player whose NBT is already false, but observers may cache the old form.
        MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet(player));
    }
}

package com.mizi.miztinker.tcon_gun;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.mizi.miztinker.tcon_gun.integration.TconGunAccess;
import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStoppedEvent;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "miztinker")
public final class GunMountEvents {
    private static final Map<Player, TinkerGunMountEntity> PENDING_STOPS = new HashMap<>();
    private GunMountEvents() {}

    public static void stopShootingAfterTick(Player player, TinkerGunMountEntity mount) { PENDING_STOPS.put(player, mount); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void finishShooting(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !PENDING_STOPS.isEmpty()) {
            var players = Map.copyOf(PENDING_STOPS);
            PENDING_STOPS.clear();
            for (var entry : players.entrySet()) {
                Player player = entry.getKey();
                if (GunMountHands.mount(player) == null) {
                    TconGunAccess.stopShooting(player);
                    if (player instanceof ServerPlayer serverPlayer && !player.isPassenger() && player.isAlive() && !player.isRemoved()) {
                        // Confirm the final safe exit position after vanilla's complete dismount sequence.
                        // Detach the client first so its riding tick cannot move it back onto the mount.
                        if (!entry.getValue().isRemoved()) serverPlayer.connection.send(new ClientboundSetPassengersPacket(entry.getValue()));
                        serverPlayer.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
                    }
                }
            }
        }
    }

    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { PENDING_STOPS.clear(); }

    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && !event.player.level().isClientSide && GunMountHands.mount(event.player) != null) {
            event.player.setForcedPose(Pose.SWIMMING);
            event.player.setPose(Pose.SWIMMING);
            event.player.setDeltaMovement(Vec3.ZERO);
            if (event.player.isShiftKeyDown()) event.player.stopRiding();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && GunMountHands.mount(player) != null) player.stopRiding();
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (GunMountHands.mount(event.getEntity()) != null) event.getEntity().stopRiding();
    }
}

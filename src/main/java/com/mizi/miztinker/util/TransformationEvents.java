package com.mizi.miztinker.util;

import com.mizi.miztinker.modifier.modifiers.AwakenUltraman;
import com.mizi.miztinker.modifier.modifiers.GreyMatter;
import com.mizi.miztinker.network.MiztinkerNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "miztinker", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TransformationEvents {
    private static boolean available() { return ModList.get().isLoaded("pehkui"); }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && available()) {
            AwakenUltraman.tick(player);
            GreyMatter.tick(player);
            UpchuckState.tick(player);
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (available() && event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target) {
            MiztinkerNetwork.sendToPlayer(AwakenUltraman.animationPacket(target), observer);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (available() && event.getEntity() instanceof ServerPlayer player) cleanup(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (available() && event.getEntity() instanceof ServerPlayer player) cleanup(player);
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (available() && event.getEntity() instanceof ServerPlayer player) cleanup(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (available() && event.getEntity() instanceof ServerPlayer player) cleanup(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!event.isCanceled() && available() && event.getEntity() instanceof ServerPlayer player) cleanup(player);
    }

    private static void cleanup(ServerPlayer player) {
        AwakenUltraman.resetTransformationImmediately(player);
        GreyMatter.resetTransformation(player, true);
        UpchuckState.setEnabled(player, false, true);
        player.getPersistentData().remove("miztinker:ultraman_last_toggle");
    }
}

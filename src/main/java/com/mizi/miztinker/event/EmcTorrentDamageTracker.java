package com.mizi.miztinker.event;

import com.mizi.miztinker.util.EmcTorrentUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Queue;

@Mod.EventBusSubscriber(modid = "miztinker")
public final class EmcTorrentDamageTracker {
    private record Hit(ServerPlayer player, LivingDamageEvent event) {}

    private static final Queue<Hit> PENDING = new ArrayDeque<>();

    private EmcTorrentDamageTracker() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer player
                && ModList.get().isLoaded("projecte") && EmcTorrentUtil.hasEmcTorrent(player)) {
            PENDING.add(new Hit(player, event));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Hit hit;
        while ((hit = PENDING.poll()) != null) {
            if (!hit.event().isCanceled()) EmcTorrentUtil.addEmc(hit.player(), hit.event().getAmount());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }
}

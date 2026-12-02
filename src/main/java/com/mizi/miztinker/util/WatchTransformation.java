package com.mizi.miztinker.util;

import com.mizi.miztinker.client.watch.WatchTransformationClient;
import com.mizi.miztinker.item.tool.TinkerWatchItem;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.WatchTransformationAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Shared source validation for transformations installed on a held Tinker's watch. */
@Mod.EventBusSubscriber(modid = "miztinker")
public final class WatchTransformation {
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private record Pending(InteractionHand hand, ItemStack stack, ModifierId modifier, ResourceKey<Level> dimension,
                           long started, WatchTransformationSequence sequence, Consumer<ServerPlayer> transformation) {}
    private WatchTransformation() {}

    public static boolean isHeldWatch(Player player, ItemStack stack) {
        return stack.getItem() instanceof TinkerWatchItem
                && (stack == player.getMainHandItem() || stack == player.getOffhandItem());
    }

    public static boolean canToggle(IToolStackView tool, ItemStack carried, Slot slot, Player player) {
        return carried.isEmpty() && !tool.isBroken() && player.isAlive() && !player.isSpectator()
                && isHeldWatch(player, slot.getItem());
    }

    public static boolean hasModifier(Player player, ModifierId id) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof TinkerWatchItem)) continue;
            ToolStack tool = ToolStack.from(stack);
            if (!tool.isBroken() && tool.getModifierLevel(id) > 0) return true;
        }
        return false;
    }

    /** Complete entry point for future watch forms: validate, animate, then run the callback at contact. */
    public static boolean start(IToolStackView tool, ModifierEntry entry, ItemStack carried, Slot slot, Player player,
                                Consumer<ServerPlayer> transformation) {
        if (!canToggle(tool, carried, slot, player)) return false;
        InteractionHand hand = slot.getItem() == player.getMainHandItem() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (player.level().isClientSide && player.isCreative()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WatchTransformationClient.requestToggle(hand));
        }
        if (player instanceof ServerPlayer server && !PENDING.containsKey(player.getUUID())) {
            PENDING.put(player.getUUID(), new Pending(hand, slot.getItem(), entry.getId(), player.level().dimension(),
                    now(server), new WatchTransformationSequence(), transformation));
            broadcast(server, hand, 0);
        }
        return true;
    }

    private static long now(ServerPlayer player) { return player.getServer().overworld().getGameTime(); }
    private static int elapsed(ServerPlayer player, Pending pending) {
        return (int) Math.max(0, Math.min(WatchTransformationSequence.DURATION_TICKS, now(player) - pending.started));
    }
    private static boolean valid(ServerPlayer player, Pending pending) {
        if (!player.isAlive() || player.isSpectator() || !player.level().dimension().equals(pending.dimension)
                || player.getItemInHand(pending.hand) != pending.stack || !(pending.stack.getItem() instanceof TinkerWatchItem)) return false;
        var tool = ToolStack.from(pending.stack);
        return !tool.isBroken() && tool.getModifierLevel(pending.modifier) > 0;
    }
    private static void broadcast(ServerPlayer player, InteractionHand hand, int elapsed) {
        MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new WatchTransformationAnimationPacket(player.getUUID(), hand, elapsed));
    }
    private static void cancel(ServerPlayer player, boolean notify) {
        Pending pending = PENDING.remove(player.getUUID());
        if (pending != null && notify) broadcast(player, pending.hand, -1);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return;
        boolean valid = valid(player, pending);
        if (!pending.sequence.update(elapsed(player, pending), valid, () -> pending.transformation.accept(player))) {
            PENDING.remove(player.getUUID());
            if (!valid) broadcast(player, pending.hand, -1);
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer player) {
            Pending pending = PENDING.get(player.getUUID());
            if (pending != null) MiztinkerNetwork.sendToPlayer(new WatchTransformationAnimationPacket(player.getUUID(),
                    pending.hand, elapsed(player, pending)), observer);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player, false);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player, false);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player, true);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancel(player, true);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) cancel(player, true);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { PENDING.clear(); }
}

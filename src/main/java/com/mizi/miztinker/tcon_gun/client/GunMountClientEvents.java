package com.mizi.miztinker.tcon_gun.client;

import com.mizi.miztinker.tcon_gun.GunMountHands;
import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import com.mizi.miztinker.tcon_gun.mixin.GunMountCrosshairAccessor;
import com.mizi.miztinker.tcon_gun.mixin.GunMountAttackInputAccessor;
import com.mizi.miztinker.tcon_gun.mixin.GunMountRecoilAccessor;
import com.mizi.miztinker.tcon_gun.mixin.GunMountScopeAccessor;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class GunMountClientEvents {
    private static final Map<Player, PreviousPose> POSES = new WeakHashMap<>();
    private static ClientSession session;
    private GunMountClientEvents() {}

    @SubscribeEvent public static void movement(MovementInputUpdateEvent event) {
        if (GunMountHands.mount(event.getEntity()) != null) {
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.jumping = false;
            // Leave the sneak key intact so vanilla's dismount request still reaches the server.
        }
    }

    @SubscribeEvent public static void pose(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !event.player.level().isClientSide) return;
        Player player = event.player;
        if (GunMountHands.mount(player) != null) {
            POSES.computeIfAbsent(player, p -> new PreviousPose(p.getForcedPose()));
            player.setForcedPose(Pose.SWIMMING);
            player.setPose(Pose.SWIMMING);
        } else {
            restorePose(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void sendAim(TickEvent.ClientTickEvent event) {
        updateSession();
        if (session != null) {
            LocalPlayer player = session.player;
            float yaw = player.getYRot(), pitch = player.getXRot();
            if (yaw != session.sentYaw || pitch != session.sentPitch) {
                // The native gun's fire packet contains no rotation; flush it first, including on the press tick.
                player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround()));
                session.sentYaw = yaw;
                session.sentPitch = pitch;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void render(TickEvent.RenderTickEvent event) {
        updateSession();
        if (session == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = session.player;
        // Remove vanilla hand lag, which otherwise moves the sight away from the actual view direction.
        player.xBob = player.xBobO = player.getXRot();
        player.yBob = player.yBobO = player.getYRot();
        boolean aiming = minecraft.screen == null && player.isUsingItem()
            && player.getUsedItemHand() == InteractionHand.MAIN_HAND && !player.getUseItem().isEmpty();
        if (aiming) {
            if (session.beforeScope == null) session.beforeScope = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (session.beforeScope != null) {
            minecraft.options.setCameraType(session.beforeScope);
            session.beforeScope = null;
        }
        GunMountScopeAccessor.gunMount$setDualRate(0);
        GunMountCrosshairAccessor.gunMount$setBlocking(aiming);
    }

    /** Also called before camera setup so dismount cleanup cannot be delayed until the next player tick. */
    public static void updateSession() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        TinkerGunMountEntity mount = player == null ? null : GunMountHands.mount(player);
        if (session != null && (session.player != player || session.mount != mount)) {
            ClientSession previous = session;
            session = null;
            TconGunClientAccess.releaseTrigger(previous.player);
            previous.player.stopUsingItem();
            restorePose(previous.player);
            previous.player.xBob = previous.player.xBobO = previous.player.getXRot();
            previous.player.yBob = previous.player.yBobO = previous.player.getYRot();
            previous.player.xo = previous.player.getX();
            previous.player.yo = previous.player.getY();
            previous.player.zo = previous.player.getZ();
            minecraft.options.setCameraType(previous.beforeMount);
            resetGunView();
        }
        if (mount != null && session == null) {
            session = new ClientSession(player, mount, minecraft.options.getCameraType());
            POSES.computeIfAbsent(player, p -> new PreviousPose(p.getForcedPose()));
            player.setForcedPose(Pose.SWIMMING);
            player.setPose(Pose.SWIMMING);
            resetGunView();
        }
    }

    private static void restorePose(Player player) {
        PreviousPose previous = POSES.remove(player);
        if (previous != null && player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(previous.pose);
            Pose restored = player.getForcedPose();
            player.setPose(restored != null ? restored : player.isShiftKeyDown() ? Pose.CROUCHING : Pose.STANDING);
        }
    }

    private static void resetGunView() {
        GunMountAttackInputAccessor.gunMount$setTriggerDown(false);
        GunMountScopeAccessor.gunMount$setUseRate(0);
        GunMountScopeAccessor.gunMount$setDualRate(0);
        GunMountCrosshairAccessor.gunMount$setBlocking(false);
        GunMountRecoilAccessor.gunMount$setRecoil(0);
        GunMountRecoilAccessor.gunMount$setLastRecoil(0);
        GunMountRecoilAccessor.gunMount$setLastPitch(Float.NaN);
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (session != null) {
            TconGunClientAccess.releaseTrigger(session.player);
            session.player.stopUsingItem();
            restorePose(session.player);
            Minecraft.getInstance().options.setCameraType(session.beforeMount);
            resetGunView();
            session = null;
        }
        POSES.clear();
    }

    private static final class ClientSession {
        private final LocalPlayer player;
        private final TinkerGunMountEntity mount;
        private final CameraType beforeMount;
        private CameraType beforeScope;
        private float sentYaw = Float.NaN, sentPitch = Float.NaN;

        private ClientSession(LocalPlayer player, TinkerGunMountEntity mount, CameraType beforeMount) {
            this.player = player;
            this.mount = mount;
            this.beforeMount = beforeMount;
        }
    }

    private record PreviousPose(Pose pose) {}
}

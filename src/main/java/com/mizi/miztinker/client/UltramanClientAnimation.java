package com.mizi.miztinker.client;

import com.mizi.miztinker.util.UltramanCharge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UltramanClientAnimation {
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        int chargeTicks;
        long receivedAt;
        double stoppedAt = -1;
        float stoppedPose;
        float stoppedWeight;

        State(int chargeTicks, long now) { this.chargeTicks = chargeTicks; this.receivedAt = now; }
        float progress(double now) { return Math.min(UltramanCharge.CHARGE_TICKS, chargeTicks + (float) (now - receivedAt)); }
        void stop(double now) {
            if (stoppedAt < 0) {
                stoppedPose = progress(now);
                float weight = Mth.clamp(stoppedPose / 8, 0, 1);
                stoppedWeight = weight * weight * (3 - 2 * weight);
                stoppedAt = now;
            }
        }
    }

    public record Sample(float tick, float weight) {}

    public static void receive(UUID playerId, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        if (ticks <= 0) {
            State state = STATES.get(playerId);
            if (state != null) state.stop(now);
        } else {
            if (mc.player != null && mc.player.getUUID().equals(playerId) && !mc.player.isShiftKeyDown()) return;
            STATES.put(playerId, new State(Mth.clamp(ticks, 1, UltramanCharge.CHARGE_TICKS), now));
        }
    }

    public static Sample sample(Player player, float partialTick) {
        State state = STATES.get(player.getUUID());
        if (state == null) return null;
        double now = player.level().getGameTime() + partialTick;
        if (!player.isAlive() || player.isSpectator()) {
            STATES.remove(player.getUUID());
            return null;
        }
        if (now - state.receivedAt > 45 || player instanceof LocalPlayer && !player.isShiftKeyDown()) state.stop(now);
        if (state.stoppedAt >= 0) {
            float weight = 1 - (float) (now - state.stoppedAt) / UltramanCharge.RELEASE_TICKS;
            if (weight <= 0) { STATES.remove(player.getUUID()); return null; }
            weight = Mth.clamp(weight, 0, 1);
            return new Sample(state.stoppedPose, state.stoppedWeight * weight * weight * (3 - 2 * weight));
        }
        float tick = state.progress(now);
        float weight = Mth.clamp(tick / 8, 0, 1);
        return new Sample(tick, weight * weight * (3 - 2 * weight));
    }

    public static void apply(HumanoidModel<?> model, Player player, float partialTick) {
        Sample sample = sample(player, partialTick);
        if (sample == null) return;
        UltramanPose.Frame frame = UltramanPose.sample(sample.tick);
        Quaternionf aim = new Quaternionf().rotationX(model.head.xRot);
        applyArm(model.rightArm, frame.right(), aim, sample.weight);
        applyArm(model.leftArm, frame.left(), aim, sample.weight);
    }

    private static void applyArm(ModelPart part, UltramanPose.Arm pose, Quaternionf aim, float weight) {
        Quaternionf original = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
        Quaternionf target = new Quaternionf(aim).mul(pose.shoulder());
        Vector3f euler = original.slerp(target, weight).getEulerAnglesZYX(new Vector3f());
        part.setRotation(euler.x, euler.y, euler.z);
        ((UltramanArmBone) (Object) part).miztinker$setForearm(new Quaternionf().slerp(pose.forearm(), weight));
    }

    /** Uses exactly the same shoulder/elbow pose as third person, including Alex sleeves. */
    public static boolean renderFirstPerson(float partialTick, PoseStack poses, MultiBufferSource buffers,
                                            LocalPlayer player, int light) {
        if (sample(player, partialTick) == null || player.isInvisible()) return false;
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return false;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        // This model is already in camera space, so head pitch must not be applied a second time.
        model.setupAnim(player, 0, 0, player.tickCount + partialTick, 0, 0);
        model.rightArm.visible = model.leftArm.visible = true;
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        poses.pushPose();
        poses.translate(0, -0.25, -0.35);
        poses.scale(-1, -1, 1);
        var consumer = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        model.rightArm.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
        model.leftArm.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
        if (player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE)) model.rightSleeve.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
        if (player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)) model.leftSleeve.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
        poses.popPose();
        return true;
    }

    @SubscribeEvent
    public static void beforeRender(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (sample(player, event.getPartialTick()) != null) {
            player.yBodyRotO = player.yRotO;
            player.yBodyRot = player.getYRot();
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { STATES.clear(); }

    @SubscribeEvent
    public static void unload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) STATES.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = Minecraft.getInstance().level;
        if (level == null) { STATES.clear(); return; }
        STATES.entrySet().removeIf(entry -> level.getGameTime() - entry.getValue().receivedAt > 45
                && level.getPlayerByUUID(entry.getKey()) == null);
    }
}

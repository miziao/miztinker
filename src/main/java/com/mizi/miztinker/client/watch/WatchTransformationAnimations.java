package com.mizi.miztinker.client.watch;

import com.mizi.miztinker.client.GhostfreakClient;
import com.mizi.miztinker.client.UltramanArmBone;
import com.mizi.miztinker.util.WatchTransformationSequence;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Shared first/third-person playback for every watch transformation. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class WatchTransformationAnimations {
    private record Playback(InteractionHand hand, long started) {}
    private record Sample(InteractionHand hand, float tick) {}
    private static final Map<UUID, Playback> PLAYING = new HashMap<>();
    private static ClientLevel world;
    private WatchTransformationAnimations() {}

    public static void receive(UUID player, InteractionHand hand, int elapsed) {
        checkWorld();
        if (world == null) return;
        if (elapsed < 0 || elapsed >= WatchTransformationSequence.DURATION_TICKS) PLAYING.remove(player);
        else PLAYING.put(player, new Playback(hand, world.getGameTime() - elapsed));
    }
    private static void checkWorld() {
        ClientLevel current = Minecraft.getInstance().level;
        if (world != current) { PLAYING.clear(); world = current; }
    }
    private static Sample sample(Player player, float partialTick) {
        checkWorld();
        Playback playback = PLAYING.get(player.getUUID());
        if (playback == null) return null;
        float elapsed = (float) (player.level().getGameTime() - playback.started) + partialTick;
        if (!player.isAlive() || player.isSpectator() || player.isRemoved() || elapsed >= WatchTransformationSequence.DURATION_TICKS) {
            PLAYING.remove(player.getUUID());
            return null;
        }
        return new Sample(playback.hand, Math.max(0, elapsed));
    }
    public static boolean isPlaying(Player player) { return sample(player, 0) != null; }

    public static void apply(HumanoidModel<?> model, Player player, float partialTick) {
        Sample sample = sample(player, partialTick);
        if (sample == null) return;
        boolean slim = player instanceof AbstractClientPlayer client && "slim".equals(client.getModelName());
        var frame = WatchTapPose.sample(sample.tick, slim, WatchTapPose.watchArm(sample.hand, player.getMainArm()),
                new Vector3f(model.rightArm.x, model.rightArm.y, model.rightArm.z), new Vector3f(model.leftArm.x, model.leftArm.y, model.leftArm.z));
        applyArm(model.rightArm, frame.right(), frame.weight(), frame.offset());
        applyArm(model.leftArm, frame.left(), frame.weight(), frame.offset());
    }
    private static void applyArm(ModelPart part, Quaternionf rotation, float weight, Vector3f offset) {
        Vector3f euler = WatchTapPose.modelAngles(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).slerp(rotation, weight));
        part.setRotation(euler.x, euler.y, euler.z);
        part.setPos(part.x + offset.x, part.y + offset.y, part.z + offset.z);
        ((UltramanArmBone) (Object) part).miztinker$setForearm(null);
    }

    public static boolean renderFirstPerson(float partialTick, PoseStack poses, MultiBufferSource buffers, LocalPlayer player, int light) {
        if (!isPlaying(player) || player.isInvisible() || player.isSpectator()) return false;
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return false;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0; model.crouching = false; model.swimAmount = 0;
        var rightPose = model.rightArmPose; var leftPose = model.leftArmPose;
        model.rightArmPose = model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        model.setupAnim(player, 0, 0, player.tickCount + partialTick, 0, 0);
        model.rightArmPose = rightPose; model.leftArmPose = leftPose;
        model.rightArm.visible = model.leftArm.visible = true;
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        MultiBufferSource target = GhostfreakClient.buffers(player, buffers);
        poses.pushPose();
        try {
            WatchTapPose.firstPersonSpace(poses);
            var consumer = target.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
            model.rightArm.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
            model.leftArm.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
            if (model.rightSleeve.visible) model.rightSleeve.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
            if (model.leftSleeve.visible) model.leftSleeve.render(poses, consumer, light, OverlayTexture.NO_OVERLAY);
            TinkerWatchRenderer.render(poses, target, light, player, model.rightArm, HumanoidArm.RIGHT);
            TinkerWatchRenderer.render(poses, target, light, player, model.leftArm, HumanoidArm.LEFT);
        } finally { poses.popPose(); }
        return true;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        checkWorld();
        if (world != null) PLAYING.entrySet().removeIf(entry -> world.getGameTime() - entry.getValue().started >= WatchTransformationSequence.DURATION_TICKS);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { PLAYING.clear(); world = null; }
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) { PLAYING.clear(); world = null; }
    }
}

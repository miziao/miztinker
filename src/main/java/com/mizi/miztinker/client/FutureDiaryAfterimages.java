package com.mizi.miztinker.client;

import com.mizi.miztinker.util.FutureDiaryRules;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import virtuoel.pehkui.util.ScaleUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Frozen skin models, with no extra entities, equipment rendering, shadows, or nameplates. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FutureDiaryAfterimages {
    private static final int MAX_TRAILS = 32;
    private static final Deque<Trail> TRAILS = new ArrayDeque<>();
    private static final MultiBufferSource.BufferSource BUFFERS =
            MultiBufferSource.immediate(new BufferBuilder(2048));
    private static ClientLevel world;

    private record Trail(PlayerModel<AbstractClientPlayer> model, ResourceLocation skin,
                         Matrix4f transform, Matrix3f normal, Vec3 from, Vec3 to, long born) {}

    private FutureDiaryAfterimages() {}

    public static void receive(UUID playerId, Vec3 from, Vec3 to) {
        Minecraft mc = Minecraft.getInstance();
        checkWorld(mc.level);
        if (world == null || from.distanceToSqr(to) > 16) return;
        if (!(world.getPlayerByUUID(playerId) instanceof AbstractClientPlayer player)
                || player.isInvisible() || player.isSpectator()) return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;

        // Bake a separate model so its frozen pose cannot mutate the live player's renderer.
        boolean slim = "slim".equals(player.getModelName());
        PlayerModel<AbstractClientPlayer> model = new PlayerModel<>(mc.getEntityModels()
                .bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        // EntityModel defaults to young=true; match LivingEntityRenderer before freezing the pose.
        model.young = player.isBaby();
        model.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
        model.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        model.crouching = player.isCrouching();
        model.attackTime = player.getAttackAnim(1);
        HumanoidModel.ArmPose main = PlayerRenderer.getArmPose(player, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose off = PlayerRenderer.getArmPose(player, InteractionHand.OFF_HAND);
        if (main.isTwoHanded()) off = player.getOffhandItem().isEmpty()
                ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        model.rightArmPose = player.getMainArm() == HumanoidArm.RIGHT ? main : off;
        model.leftArmPose = player.getMainArm() == HumanoidArm.RIGHT ? off : main;
        float walk = player.walkAnimation.position(1);
        float speed = Math.min(1, player.walkAnimation.speed(1));
        model.prepareMobModel(player, walk, speed, 1);
        model.setupAnim(player, walk, speed, player.tickCount + 1,
                player.yHeadRot - player.yBodyRot, player.getXRot());

        PoseStack pose = new PoseStack();
        Vec3 offset = renderer.getRenderOffset(player, 1);
        pose.translate(offset.x, offset.y, offset.z);
        if (ModList.get().isLoaded("pehkui")) {
            float width = ScaleUtils.getModelWidthScale(player, 1);
            pose.scale(width, ScaleUtils.getModelHeightScale(player, 1), width);
        }
        renderer.setupRotations(player, pose, player.tickCount + 1, player.yBodyRot, 1);
        pose.scale(-1, -1, 1);
        renderer.scale(player, pose, 1);
        pose.translate(0, -1.501, 0);
        while (TRAILS.size() >= MAX_TRAILS) TRAILS.removeFirst();
        TRAILS.addLast(new Trail(model, player.getSkinTextureLocation(), new Matrix4f(pose.last().pose()),
                new Matrix3f(pose.last().normal()), from, to, world.getGameTime()));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        checkWorld(mc.level);
        if (world == null || TRAILS.isEmpty()) return;
        double now = world.getGameTime() + event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (Trail trail : TRAILS) {
            for (int i = 0; i < FutureDiaryRules.TRAIL_COPIES; i++) {
                float alpha = FutureDiaryRules.trailAlpha(now - trail.born, i);
                if (alpha <= 0) continue;
                Vec3 pos = trail.from.lerp(trail.to, (double) i / FutureDiaryRules.TRAIL_COPIES);
                if (pos.add(0, 1, 0).distanceToSqr(camera) < 0.3) continue;
                pose.pushPose();
                pose.translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z);
                pose.last().pose().mul(trail.transform);
                pose.last().normal().mul(trail.normal);
                trail.model.renderToBuffer(pose, BUFFERS.getBuffer(FutureDiaryAfterimageRenderType.forSkin(trail.skin)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, alpha);
                pose.popPose();
            }
        }
        BUFFERS.endBatch();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        checkWorld(Minecraft.getInstance().level);
        if (world != null) TRAILS.removeIf(trail -> world.getGameTime() - trail.born >= FutureDiaryRules.TRAIL_TICKS);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { checkWorld(null); }

    private static void checkWorld(ClientLevel level) {
        if (world != level) {
            TRAILS.clear();
            world = level;
        }
    }
}

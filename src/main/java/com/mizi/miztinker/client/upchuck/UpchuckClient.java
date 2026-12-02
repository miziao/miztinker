package com.mizi.miztinker.client.upchuck;

import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.entity.UpchuckBlockEntity;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.*;
import com.mizi.miztinker.util.UpchuckGeometry;
import com.mizi.miztinker.util.UpchuckEnergy;
import com.mizi.miztinker.util.UpchuckState;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class UpchuckClient {
    private static final Map<UUID, UpchuckBlockEntity> BLOCKS = new HashMap<>();
    private static final Map<UUID, UpchuckMobCapture> MOBS = new HashMap<>();
    private static final Map<UUID, Stream> STREAMS = new HashMap<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(8192));
    private static final DustParticleOptions TONGUE = new DustParticleOptions(new Vector3f(0.2F, 1, 0.08F), 0.9F);
    private static ClientLevel world;
    static boolean enabled, eating, spitting;
    static double units;
    static int absorptionTicks, cooldownTicks;
    private static boolean heldEat, heldSpit;
    private static int clientTicks;
    private static final class Stream {
        final UpchuckVomitPacket packet;
        int remaining;
        Stream(UpchuckVomitPacket packet) { this.packet = packet; remaining = packet.ticks(); }
    }

    private UpchuckClient() {}

    public static void receive(UpchuckStatePacket packet) {
        checkWorld();
        enabled = packet.enabled();
        units = enabled && Double.isFinite(packet.units()) ? Math.max(0, packet.units()) : 0;
        eating = enabled && packet.eating();
        spitting = enabled && packet.spitting();
        absorptionTicks = enabled ? Math.max(0, packet.absorptionTicks()) : 0;
        cooldownTicks = enabled ? Math.max(0, packet.cooldownTicks()) : 0;
        if (!enabled && Minecraft.getInstance().player != null) {
            cancelCapture(Minecraft.getInstance().player.getUUID());
            STREAMS.remove(Minecraft.getInstance().player.getUUID());
        }
    }

    public static void capture(UpchuckBlockPacket packet) {
        checkWorld();
        if (world == null || !world.dimension().location().equals(packet.dimension())) return;
        cancelCapture(packet.owner());
        if (!acceptCapture(packet.owner(), packet.ticks())) return;
        UpchuckBlockEntity entity = MiztinkerEntityRegister.UPCHUCK_BLOCK.get().create(world);
        if (entity != null) {
            entity.initialize(packet.owner(), packet.origin(), packet.block(), packet.blockData(), packet.ticks());
            BLOCKS.put(packet.owner(), entity);
        }
    }

    public static void capture(UpchuckEntityPacket packet) {
        checkWorld();
        if (world == null || !world.dimension().location().equals(packet.dimension())) return;
        cancelCapture(packet.owner());
        if (!acceptCapture(packet.owner(), packet.ticks())) return;
        UpchuckMobCapture capture = UpchuckMobCapture.create(world, packet);
        if (capture != null) MOBS.put(packet.owner(), capture);
    }

    private static boolean acceptCapture(UUID owner, int ticks) {
        if (ticks <= 0) return false;
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null || !owner.equals(minecraft.player.getUUID())
                || enabled && heldEat && minecraft.screen == null;
    }

    public static void vomit(UpchuckVomitPacket packet) {
        checkWorld();
        if (packet.ticks() <= 0) { STREAMS.remove(packet.owner()); return; }
        if (world == null || !world.dimension().location().equals(packet.dimension())) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && packet.owner().equals(minecraft.player.getUUID()) && (!enabled || !heldSpit)) return;
        STREAMS.put(packet.owner(), new Stream(packet));
    }

    private static void cancelCapture(UUID owner) {
        UpchuckBlockEntity block = BLOCKS.remove(owner);
        if (block != null) block.discard();
        MOBS.remove(owner);
    }

    @SubscribeEvent
    public static void input(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!enabled || minecraft.player == null || !UpchuckState.canUseMouth(minecraft.player)
                || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.isAttack() && UpchuckEnergy.hasFuel(units)
                || event.isUseItem() && (heldEat || minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.MISS)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        checkWorld();
        Minecraft minecraft = Minecraft.getInstance();
        if (world == null || minecraft.player == null) return;
        clientTicks++;
        boolean canUse = enabled && minecraft.screen == null && UpchuckState.canUseMouth(minecraft.player);
        boolean attack = canUse && minecraft.options.keyAttack.isDown();
        boolean spit = attack && UpchuckEnergy.hasFuel(units);
        boolean use = canUse && !attack && minecraft.options.keyUse.isDown()
                && (heldEat || minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.MISS);
        if (heldEat && !use) {
            send(UpchuckActionPacket.EAT_STOP);
            cancelCapture(minecraft.player.getUUID());
        }
        if (heldSpit && !spit) {
            send(UpchuckActionPacket.SPIT_STOP);
            STREAMS.remove(minecraft.player.getUUID());
        }
        if (use && (!heldEat || clientTicks % 10 == 0)) send(UpchuckActionPacket.EAT_START);
        if (spit && (!heldSpit || clientTicks % 10 == 0)) send(UpchuckActionPacket.SPIT_START);
        heldEat = use;
        heldSpit = spit;
        if (minecraft.isPaused()) return;
        if (spitting && spit) units = Math.max(0, units - 1);
        if (absorptionTicks > 0) absorptionTicks--;
        else if (cooldownTicks > 0) cooldownTicks--;
        BLOCKS.values().removeIf(entity -> {
            entity.tick();
            if (!entity.isRemoved()) tongue(entity.owner(), entity.position());
            return entity.isRemoved();
        });
        MOBS.values().removeIf(capture -> {
            if (!capture.tick(world)) return true;
            tongue(capture.owner(), capture.position());
            return false;
        });
        STREAMS.values().removeIf(stream -> --stream.remaining <= 0);
    }

    private static void send(int action) { MiztinkerNetwork.sendToServer(new UpchuckActionPacket(action)); }

    private static void tongue(UUID owner, Vec3 end) {
        var player = world.getPlayerByUUID(owner);
        if (player == null) return;
        Vec3 start = UpchuckGeometry.mouth(player);
        Vec3 side = player.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();
        for (int arm = 0; arm < 2; arm++) {
            for (int i = 0; i <= 16; i++) {
                double t = i / 16.0;
                Vec3 point = start.lerp(end, t).add(side.scale(Math.sin(t * Math.PI) * (arm == 0 ? 0.13 : -0.13)))
                        .add(0, Math.sin(t * Math.PI) * 0.1, 0);
                var particle = Minecraft.getInstance().particleEngine.createParticle(TONGUE, point.x, point.y, point.z, 0, 0, 0);
                if (particle != null) particle.setLifetime(3);
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        checkWorld();
        if (world == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        for (UpchuckBlockEntity entity : BLOCKS.values()) {
            var renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
            if (!renderer.shouldRender(entity, event.getFrustum(), camera.x, camera.y, camera.z)) continue;
            Vec3 at = new Vec3(entity.xOld, entity.yOld, entity.zOld).lerp(entity.position(), event.getPartialTick());
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            renderer.render(entity, 0, event.getPartialTick(), pose, BUFFERS, 0xF000F0);
            pose.popPose();
        }
        for (Stream stream : STREAMS.values()) {
            UpchuckVomitRenderer.render(stream.packet, clientTicks + event.getPartialTick(), camera, pose, BUFFERS);
        }
        for (UpchuckMobCapture capture : MOBS.values()) {
            capture.render(event.getPartialTick(), camera, event.getFrustum(), pose, BUFFERS);
        }
        BUFFERS.endBatch();
    }

    private static void checkWorld() {
        ClientLevel current = Minecraft.getInstance().level;
        if (current != world) {
            clear();
            world = current;
        }
    }
    private static void clear() {
        BLOCKS.values().forEach(UpchuckBlockEntity::discard);
        BLOCKS.clear();
        MOBS.clear();
        STREAMS.clear();
        enabled = eating = spitting = heldEat = heldSpit = false;
        units = 0;
        absorptionTicks = cooldownTicks = 0;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); world = null; }
}

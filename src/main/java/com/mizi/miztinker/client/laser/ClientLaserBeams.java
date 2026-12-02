package com.mizi.miztinker.client.laser;

import com.mizi.miztinker.entity.LaserBeamEntity;
import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.network.packets.LaserBeamPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owns real Entity instances locally, outside vanilla collision, targeting, saving and chunk tracking. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class ClientLaserBeams {
    public static final int MAX_ENTITIES = 256;
    private static final LinkedHashMap<UUID, List<LaserBeamEntity>> GROUPS = new LinkedHashMap<>();
    private static final MultiBufferSource.BufferSource BUFFERS = createBuffers();
    private static ClientLevel world;

    private ClientLaserBeams() {}

    private static MultiBufferSource.BufferSource createBuffers() {
        Map<RenderType, BufferBuilder> fixed = new LinkedHashMap<>();
        // Batch each pass across all beams, rather than flushing when every entity switches its material.
        fixed.put(LaserBeamRenderTypes.CORE, new BufferBuilder(8192));
        fixed.put(LaserBeamRenderTypes.PLASMA, new BufferBuilder(8192));
        fixed.put(LaserBeamRenderTypes.GLOW, new BufferBuilder(8192));
        return MultiBufferSource.immediateWithBuffers(fixed, new BufferBuilder(256));
    }

    /** Must run on the client thread. Also usable by other client-only visual effects. */
    public static void receive(LaserBeamPacket packet) {
        checkWorld();
        if (world == null || !world.dimension().location().equals(packet.dimension())) return;
        if (packet.ticks() == 0) {
            remove(packet.id());
            return;
        }

        List<LaserBeamEntity> entities = GROUPS.remove(packet.id());
        if (entities == null) entities = new ArrayList<>();
        entities.removeIf(LaserBeamEntity::isRemoved);
        int density = packet.style().density();
        while (entities.size() > density) entities.remove(entities.size() - 1).discard();

        int existing = GROUPS.values().stream().mapToInt(List::size).sum();
        while (existing + density > MAX_ENTITIES && !GROUPS.isEmpty()) {
            UUID oldest = GROUPS.keySet().iterator().next();
            existing -= GROUPS.get(oldest).size();
            remove(oldest);
        }
        for (int i = 0; i < density; i++) {
            if (i < entities.size()) {
                entities.get(i).refresh(packet.start(), packet.end(), packet.style(), i, packet.ticks());
            } else {
                LaserBeamEntity entity = MiztinkerEntityRegister.LASER_BEAM.get().create(world);
                if (entity == null) break;
                entity.initialize(packet.start(), packet.end(), packet.style(), i, packet.ticks());
                entities.add(entity);
            }
        }
        if (!entities.isEmpty()) GROUPS.put(packet.id(), entities);
    }

    public static void clear() {
        GROUPS.values().forEach(entities -> entities.forEach(LaserBeamEntity::discard));
        GROUPS.clear();
    }

    private static void remove(UUID id) {
        List<LaserBeamEntity> entities = GROUPS.remove(id);
        if (entities != null) entities.forEach(LaserBeamEntity::discard);
    }

    private static void checkWorld() {
        ClientLevel current = Minecraft.getInstance().level;
        if (world != current) {
            clear();
            world = current;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        checkWorld();
        if (world == null || Minecraft.getInstance().isPaused()) return;
        GROUPS.values().removeIf(entities -> {
            entities.forEach(LaserBeamEntity::tick);
            entities.removeIf(LaserBeamEntity::isRemoved);
            return entities.isEmpty();
        });
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        checkWorld();
        if (world == null || GROUPS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        EntityRenderer<? super LaserBeamEntity> renderer = minecraft.getEntityRenderDispatcher()
                .getRenderer(GROUPS.values().iterator().next().get(0));
        for (List<LaserBeamEntity> entities : GROUPS.values()) {
            for (LaserBeamEntity entity : entities) {
                if (entity.isRemoved() || !renderer.shouldRender(entity, event.getFrustum(), camera.x, camera.y, camera.z)) continue;
                Vec3 start = new Vec3(entity.xOld, entity.yOld, entity.zOld).lerp(entity.position(), event.getPartialTick());
                pose.pushPose();
                pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
                renderer.render(entity, 0, event.getPartialTick(), pose, BUFFERS, 0xF000F0);
                pose.popPose();
            }
        }
        BUFFERS.endBatch();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        world = null;
    }
}

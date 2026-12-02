package com.mizi.miztinker.client.upchuck;

import com.mizi.miztinker.network.packets.UpchuckEntityPacket;
import com.mizi.miztinker.util.UpchuckGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Reuses the captured mob's registered renderer; never joins the client world's entity storage. */
final class UpchuckMobCapture {
    private final LivingEntity model;
    private final UUID owner;
    private final Vec3 origin;
    private final int duration;
    private int age;
    private Vec3 previous, position;

    private UpchuckMobCapture(LivingEntity model, UUID owner, int duration) {
        this.model = model;
        this.owner = owner;
        this.duration = Math.max(1, duration);
        origin = model.getBoundingBox().getCenter();
        previous = position = origin;
    }

    static UpchuckMobCapture create(ClientLevel world, UpchuckEntityPacket packet) {
        try {
            var copy = EntityType.create(packet.entityData(), world).orElse(null);
            if (!(copy instanceof LivingEntity model) || copy instanceof Player) return null;
            model.setId(packet.syncedData().id());
            model.getEntityData().assignValues(packet.syncedData().packedItems());
            model.yBodyRot = model.yBodyRotO = model.getYRot();
            model.yHeadRot = model.yHeadRotO = model.getYRot();
            if (world.getEntity(packet.syncedData().id()) instanceof LivingEntity original) {
                model.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
                model.yBodyRot = model.yBodyRotO = original.yBodyRot;
                model.yHeadRot = model.yHeadRotO = original.yHeadRot;
                model.tickCount = original.tickCount;
            }
            model.setOldPosAndRot();
            return new UpchuckMobCapture(model, packet.owner(), packet.ticks());
        } catch (RuntimeException error) {
            com.mojang.logging.LogUtils.getLogger().debug("Unable to copy swallowed entity {}", packet.entityData().getString("id"), error);
            return null;
        }
    }

    UUID owner() { return owner; }
    Vec3 position() { return position; }

    /** Returns false when finished or when the transforming player is no longer in this world. */
    boolean tick(ClientLevel world) {
        Player player = world.getPlayerByUUID(owner);
        if (player == null || ++age >= duration) return false;
        previous = position;
        position = UpchuckGeometry.capturePosition(origin, UpchuckGeometry.mouth(player), (double) age / duration);
        model.tickCount++; // Animation clock only: no AI, movement, damage or entity ticks.
        return true;
    }

    void render(float partialTick, Vec3 camera, net.minecraft.client.renderer.culling.Frustum frustum,
                PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = previous.lerp(position, partialTick);
        float scale = UpchuckGeometry.captureScale((age + partialTick) / duration);
        double radius = Math.max(model.getBbWidth(), model.getBbHeight()) * scale;
        if (!frustum.isVisible(new AABB(at.subtract(radius, radius, radius), at.add(radius, radius, radius)))) return;
        model.setPos(at.x, at.y - model.getBbHeight() * scale / 2, at.z);
        pose.pushPose();
        try {
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            pose.scale(scale, scale, scale);
            pose.translate(0, -model.getBbHeight() / 2, 0);
            Minecraft.getInstance().getEntityRenderDispatcher()
                    .render(model, 0, 0, 0, model.getYRot(), partialTick, pose, buffers, 0xF000F0);
        } finally {
            pose.popPose();
        }
    }
}

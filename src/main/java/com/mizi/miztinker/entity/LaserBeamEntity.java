package com.mizi.miztinker.entity;

import com.mizi.miztinker.util.LaserBeamStyle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A local visual entity. ClientLaserBeams owns/ticks it; it is never added to a level's entity storage. */
public final class LaserBeamEntity extends Entity {
    private LaserBeamStyle style = LaserBeamStyle.DEFAULT;
    private Vec3 end = Vec3.ZERO;
    private Vec3 previousEnd = Vec3.ZERO;
    private Vec3 targetStart = Vec3.ZERO;
    private Vec3 targetEnd = Vec3.ZERO;
    private int remainingTicks;
    private int layer;
    private int layers = 1;

    private LaserBeamEntity(EntityType<? extends LaserBeamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** The common registry contains a type, but its factory refuses to create server instances. */
    public static LaserBeamEntity create(EntityType<LaserBeamEntity> type, Level level) {
        return level.isClientSide ? new LaserBeamEntity(type, level) : null;
    }

    public void initialize(Vec3 start, Vec3 end, LaserBeamStyle style, int layer, int ticks) {
        setPos(start);
        setOldPosAndRot();
        this.end = this.previousEnd = end;
        refresh(start, end, style, layer, ticks);
    }

    public void refresh(Vec3 start, Vec3 end, LaserBeamStyle style, int layer, int ticks) {
        targetStart = start;
        targetEnd = end;
        this.style = style;
        this.layer = layer;
        layers = style.density();
        remainingTicks = ticks;
    }

    @Override
    public void tick() {
        if (!level().isClientSide || --remainingTicks <= 0) {
            discard();
            return;
        }
        setOldPosAndRot();
        tickCount++;
        previousEnd = end;
        setPos(position().lerp(targetStart, 0.65));
        end = end.lerp(targetEnd, 0.65);
    }

    public Vec3 end(float partialTick) {
        return previousEnd.lerp(end, partialTick);
    }

    public LaserBeamStyle style() {
        return style;
    }

    public float opacity(float partialTick) {
        return style.opacityAt(remainingTicks - partialTick);
    }

    public float radius() {
        return style.radius() * (1 - 0.25F * layer / Math.max(1, layers - 1));
    }

    public float rotation() {
        return layer * 2.3999632F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Cover both interpolated positions, including a moving beam's far end.
        return new AABB(position(), end).minmax(new AABB(xOld, yOld, zOld,
                previousEnd.x, previousEnd.y, previousEnd.z)).inflate(style.radius());
    }

    @Override
    public void defineSynchedData() {}

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {}
}

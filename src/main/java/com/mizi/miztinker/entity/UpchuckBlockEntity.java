package com.mizi.miztinker.entity;

import com.mizi.miztinker.util.UpchuckGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Client-owned visual; never added to a world's entity storage or spawned on the server. */
public final class UpchuckBlockEntity extends Entity {
    private UUID owner;
    private BlockPos origin = BlockPos.ZERO;
    private BlockState block = Blocks.AIR.defaultBlockState();
    private CompoundTag blockData = new CompoundTag();
    private int duration;

    private UpchuckBlockEntity(EntityType<? extends UpchuckBlockEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }
    public static UpchuckBlockEntity create(EntityType<UpchuckBlockEntity> type, Level level) {
        return level.isClientSide ? new UpchuckBlockEntity(type, level) : null;
    }
    public void initialize(UUID owner, BlockPos origin, BlockState block, CompoundTag data, int duration) {
        this.owner = owner;
        this.origin = origin.immutable();
        this.block = block;
        this.blockData = data == null ? new CompoundTag() : data.copy();
        this.duration = Math.max(1, duration);
        setPos(Vec3.atCenterOf(origin));
        setOldPosAndRot();
    }
    public UUID owner() { return owner; }
    public BlockPos origin() { return origin; }
    public BlockState block() { return block; }
    public CompoundTag blockData() { return blockData; }
    public float scale(float partialTick) {
        return UpchuckGeometry.captureScale((tickCount + partialTick) / duration);
    }
    @Override
    public void tick() {
        Player player = level().getPlayerByUUID(owner);
        if (!level().isClientSide || player == null || ++tickCount >= duration) {
            discard();
            return;
        }
        setOldPosAndRot();
        setPos(UpchuckGeometry.capturePosition(Vec3.atCenterOf(origin), UpchuckGeometry.mouth(player), (double) tickCount / duration));
    }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(position().subtract(1, 1, 1), position().add(1, 1, 1)); }
    @Override public void defineSynchedData() {}
    @Override public void readAdditionalSaveData(CompoundTag tag) {}
    @Override public void addAdditionalSaveData(CompoundTag tag) {}
}

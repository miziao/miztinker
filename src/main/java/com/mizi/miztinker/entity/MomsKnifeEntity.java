package com.mizi.miztinker.entity;

import com.mizi.miztinker.item.tool.moms_knife;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MomsKnifeEntity extends Projectile {
    private static final EntityDataAccessor<ItemStack> DATA_TOOL = SynchedEntityData.defineId(MomsKnifeEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_RETURNING = SynchedEntityData.defineId(MomsKnifeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_POWER_THROW = SynchedEntityData.defineId(MomsKnifeEntity.class, EntityDataSerializers.BOOLEAN);

    private static final double FLIGHT_RADIUS = 0.6D;
    private static final int DAMAGE_INTERVAL = 5;
    private static final int MAX_LIFETIME = 160;

    private Vec3 direction = Vec3.ZERO;
    private double maxDistance;
    private double traveled;
    private UUID volley;
    private final Map<Integer, Long> hitTimes = new HashMap<>();

    public MomsKnifeEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(ServerPlayer owner, ItemStack stack, Vec3 start, Vec3 direction, double maxDistance, boolean powerThrow, UUID volley) {
        this.setOwner(owner);
        this.setKnifeStack(stack);
        this.setPowerThrow(powerThrow);
        this.direction = direction.normalize();
        this.maxDistance = maxDistance;
        this.traveled = 0.0D;
        this.volley = volley;
        this.setPos(start);
        this.setDeltaMovement(this.direction.scale(moms_knife.getKnifeSpeedPerTick(owner)));
        this.updateRotationFromMotion(this.getDeltaMovement());
    }

    public void setKnifeStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        this.entityData.set(DATA_TOOL, copy);
    }

    public ItemStack getItem() {
        return this.entityData.get(DATA_TOOL);
    }

    public boolean isReturning() {
        return this.entityData.get(DATA_RETURNING);
    }

    private void setReturning(boolean returning) {
        this.entityData.set(DATA_RETURNING, returning);
    }

    private boolean isPowerThrow() {
        return this.entityData.get(DATA_POWER_THROW);
    }

    private void setPowerThrow(boolean powerThrow) {
        this.entityData.set(DATA_POWER_THROW, powerThrow);
    }

    @Override
    public void defineSynchedData() {
        this.entityData.define(DATA_TOOL, ItemStack.EMPTY);
        this.entityData.define(DATA_RETURNING, false);
        this.entityData.define(DATA_POWER_THROW, false);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setKnifeStack(ItemStack.of(tag.getCompound("Tool")));
        this.maxDistance = tag.getDouble("MaxDistance");
        this.traveled = tag.getDouble("Traveled");
        this.direction = new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ"));
        this.setReturning(tag.getBoolean("Returning"));
        this.setPowerThrow(tag.getBoolean("PowerThrow"));
        this.volley = tag.hasUUID("Volley") ? tag.getUUID("Volley") : null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Tool", this.getItem().save(new CompoundTag()));
        tag.putDouble("MaxDistance", this.maxDistance);
        tag.putDouble("Traveled", this.traveled);
        tag.putDouble("DirX", this.direction.x);
        tag.putDouble("DirY", this.direction.y);
        tag.putDouble("DirZ", this.direction.z);
        tag.putBoolean("Returning", this.isReturning());
        tag.putBoolean("PowerThrow", this.isPowerThrow());
        if (this.volley != null) tag.putUUID("Volley", this.volley);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);

        if (this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.lengthSqr() > 0.0D) {
                updateRotationFromMotion(motion);
            }
            return;
        }

        Entity owner = this.getOwner();
        if (!(owner instanceof ServerPlayer player) || !player.isAlive()) {
            this.discard();
            return;
        }

        if (this.tickCount > MAX_LIFETIME) {
            this.discard();
            return;
        }

        Vec3 previous = this.position();
        Vec3 motion = this.nextMotion(player);
        if (motion.lengthSqr() <= 0.0D) {
            this.discard();
            return;
        }

        this.setDeltaMovement(motion);
        this.updateRotationFromMotion(motion);
        this.move(MoverType.SELF, motion);

        if (previous.distanceToSqr(this.position()) > 0.0D) {
            damageAlongSegment(player, previous, this.position());
        }
    }

    private Vec3 nextMotion(ServerPlayer player) {
        double flightSpeed = moms_knife.getKnifeSpeedPerTick(player);
        if (this.isReturning()) {
            Vec3 target = player.getEyePosition().add(0.0D, -0.25D, 0.0D);
            Vec3 toPlayer = target.subtract(this.position());
            double distance = toPlayer.length();
            if (distance <= flightSpeed) {
                Vec3 previous = this.position();
                this.setPos(target);
                damageAlongSegment(player, previous, target);
                this.discard();
                return Vec3.ZERO;
            }
            return toPlayer.normalize().scale(flightSpeed);
        }

        double remaining = this.maxDistance - this.traveled;
        if (remaining <= 0.0D) {
            this.setReturning(true);
            return this.nextMotion(player);
        }

        double step = Math.min(flightSpeed, remaining);
        this.traveled += step;
        if (this.traveled >= this.maxDistance) {
            this.setReturning(true);
        }
        return this.direction.scale(step);
    }

    private void damageAlongSegment(Player player, Vec3 from, Vec3 to) {
        ItemStack stack = getDamageStack(player);
        if (stack.isEmpty()) {
            stack = this.getItem();
        }
        if (stack.isEmpty()) {
            return;
        }

        ToolStack tool = ToolStack.from(stack);
        AABB searchBox = new AABB(
                Math.min(from.x, to.x),
                Math.min(from.y, to.y),
                Math.min(from.z, to.z),
                Math.max(from.x, to.x),
                Math.max(from.y, to.y),
                Math.max(from.z, to.z)
        ).inflate(FLIGHT_RADIUS);

        List<LivingEntity> targets = this.level().getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                target -> moms_knife.canKnifeHit(player, target) && moms_knife.intersectsSegment(target, from, to, FLIGHT_RADIUS)
        );

        long gameTime = this.level().getGameTime();
        for (LivingEntity target : targets) {
            Long lastHit = this.hitTimes.get(target.getId());
            if (lastHit != null && gameTime - lastHit < DAMAGE_INTERVAL) {
                continue;
            }
            float damageMultiplier = !this.isReturning() && this.isPowerThrow() ? moms_knife.POWER_THROW_DAMAGE_MULTIPLIER : 1.0F;
            if (moms_knife.attackKnifeTarget(stack, tool, player, target, stack != player.getMainHandItem(), damageMultiplier)) {
                this.hitTimes.put(target.getId(), gameTime);
            }
        }
    }

    private ItemStack getDamageStack(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof moms_knife) {
            return mainHand;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void remove(RemovalReason reason) {
        Entity owner = !this.isRemoved() && !this.level().isClientSide && reason.shouldDestroy() ? this.getOwner() : null;
        super.remove(reason);
        if (owner instanceof Player player) moms_knife.finishKnifeFlight(player, this.volley);
    }

    private void updateRotationFromMotion(Vec3 motion) {
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Mth.atan2(motion.x, motion.z) * (180F / Math.PI)));
        this.setXRot((float) (Mth.atan2(motion.y, horizontal) * (180F / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void checkInsideBlocks() {
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }
}

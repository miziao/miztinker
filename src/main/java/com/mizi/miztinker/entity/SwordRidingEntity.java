package com.mizi.miztinker.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

public class SwordRidingEntity extends PathfinderMob {
    private static final EntityDataAccessor<ItemStack> DATA_TOOL = SynchedEntityData.defineId(SwordRidingEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICKS = SynchedEntityData.defineId(SwordRidingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TYPE = SynchedEntityData.defineId(SwordRidingEntity.class, EntityDataSerializers.INT);

    private static final double FOLLOW_DISTANCE = 2.5D;
    private static final double TELEPORT_DISTANCE_SQR = 576.0D;
    private static final double TARGET_SCAN_RANGE = 18.0D;
    private static final double ATTACK_RANGE = 2.7D;
    private static final float ATTACK_CHANCE = 0.5F;
    private static final int ATTACK_ANIMATION_TICKS = 12;

    private UUID ownerUuid;
    private int attackCooldown;
    private float formationAngle;
    private float attackAngle;
    private float formationRadius = 1.8F;
    private float hoverOffset;

    public SwordRidingEntity(EntityType<? extends SwordRidingEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.FLYING_SPEED, 0.65D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    public void setup(ServerPlayer owner, ItemStack stack, Vec3 position) {
        this.ownerUuid = owner.getUUID();
        this.setSwordStack(stack);
        this.randomizeFormation();
        this.setPos(position);

        ToolStack tool = ToolStack.from(stack);
        float durability = Math.max(1.0F, tool.getStats().get(ToolStats.DURABILITY));
        float maxHealth = Math.max(1.0F, durability / 100.0F);
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        this.setHealth(maxHealth);

        this.setCustomName(Component.translatable("entity.miztinker.sword_riding.named", owner.getName(), stack.getHoverName()));
        this.setCustomNameVisible(true);
        this.attackCooldown = this.random.nextInt(Math.max(1, this.getAttackCooldown(tool)));
    }

    public ItemStack getSwordStack() {
        return this.entityData.get(DATA_TOOL);
    }

    public UUID getOwnerUUID() {
        return this.ownerUuid;
    }

    private void setSwordStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        this.entityData.set(DATA_TOOL, copy);
    }

    public int getAttackType() {
        return this.entityData.get(DATA_ATTACK_TYPE);
    }

    public float getAttackAnimation(float partialTicks) {
        int ticks = this.entityData.get(DATA_ATTACK_TICKS);
        if (ticks <= 0) {
            return 0.0F;
        }
        return Mth.clamp((ATTACK_ANIMATION_TICKS - ticks + partialTicks) / (float) ATTACK_ANIMATION_TICKS, 0.0F, 1.0F);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TOOL, ItemStack.EMPTY);
        this.entityData.define(DATA_ATTACK_TICKS, 0);
        this.entityData.define(DATA_ATTACK_TYPE, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.put("Tool", this.getSwordStack().save(new CompoundTag()));
        tag.putFloat("FormationAngle", this.formationAngle);
        tag.putFloat("AttackAngle", this.attackAngle);
        tag.putFloat("FormationRadius", this.formationRadius);
        tag.putFloat("HoverOffset", this.hoverOffset);
        tag.putInt("AttackCooldown", this.attackCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.setSwordStack(ItemStack.of(tag.getCompound("Tool")));
        if (tag.contains("FormationAngle")) {
            this.formationAngle = tag.getFloat("FormationAngle");
            this.attackAngle = tag.getFloat("AttackAngle");
            this.formationRadius = tag.getFloat("FormationRadius");
            this.hoverOffset = tag.getFloat("HoverOffset");
            this.attackCooldown = tag.getInt("AttackCooldown");
        } else {
            this.randomizeFormation();
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);

        int attackTicks = this.entityData.get(DATA_ATTACK_TICKS);
        if (attackTicks > 0) {
            this.entityData.set(DATA_ATTACK_TICKS, attackTicks - 1);
        }

        if (this.level().isClientSide) {
            return;
        }

        if (--this.attackCooldown < 0) {
            this.attackCooldown = 0;
        }

        ServerPlayer owner = this.getOwnerPlayer();
        ItemStack stack = this.getSwordStack();
        if (owner == null || !owner.isAlive() || stack.isEmpty() || ToolStack.from(stack).isBroken()) {
            this.discard();
            return;
        }

        LivingEntity target = this.chooseTarget(owner);
        if (target != null) {
            this.followTarget(target);
            if (this.distanceToSqr(target) <= ATTACK_RANGE * ATTACK_RANGE && this.attackCooldown <= 0) {
                this.tryAttackTarget(owner, stack, target);
            }
        } else {
            this.followOwner(owner);
        }
    }

    private ServerPlayer getOwnerPlayer() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.ownerUuid == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.ownerUuid);
    }

    private LivingEntity chooseTarget(ServerPlayer owner) {
        LivingEntity lastHurtMob = owner.getLastHurtMob();
        if (this.canTarget(owner, lastHurtMob, TARGET_SCAN_RANGE * 2.0D)) {
            return lastHurtMob;
        }

        LivingEntity attacker = owner.getLastHurtByMob();
        if (this.canTarget(owner, attacker, TARGET_SCAN_RANGE * 2.0D)) {
            return attacker;
        }

        AABB box = owner.getBoundingBox().inflate(TARGET_SCAN_RANGE);
        Optional<LivingEntity> nearestHostile = this.level().getEntitiesOfClass(
                        LivingEntity.class,
                        box,
                        entity -> entity instanceof Enemy && this.canTarget(owner, entity, TARGET_SCAN_RANGE))
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(owner)));
        return nearestHostile.orElse(null);
    }

    private boolean canTarget(ServerPlayer owner, LivingEntity target, double maxDistance) {
        if (target == null || target == owner || !target.isAlive() || target.isSpectator() || !target.isAttackable()) {
            return false;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (target instanceof TamableAnimal tamable && owner.getUUID().equals(tamable.getOwnerUUID())) {
            return false;
        }
        return target.distanceToSqr(owner) <= maxDistance * maxDistance;
    }

    private void followTarget(LivingEntity target) {
        Vec3 desired = this.getTargetOrbitPosition(target);
        Vec3 toTarget = target.getEyePosition().subtract(this.position());
        double distance = toTarget.length();
        if (distance > 0.001D) {
            this.updateRotationFromMotion(toTarget);
        }

        if (this.distanceToSqr(desired) > 0.35D) {
            this.moveToward(desired, 0.42D);
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.55D));
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
    }

    private void followOwner(ServerPlayer owner) {
        float angle = this.formationAngle + owner.tickCount * 0.025F;
        double wave = Mth.sin((owner.tickCount + this.hoverOffset) * 0.12F) * 0.25D;
        Vec3 desired = owner.getEyePosition()
                .add(this.getPlanarOffset(angle, this.formationRadius))
                .add(0.0D, -0.15D + this.hoverOffset * 0.015D + wave, 0.0D);
        double distanceSqr = this.distanceToSqr(desired);
        if (distanceSqr > TELEPORT_DISTANCE_SQR) {
            this.setPos(desired);
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (distanceSqr > FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            this.moveToward(desired, 0.36D);
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.65D));
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
    }

    private Vec3 getTargetOrbitPosition(LivingEntity target) {
        float angle = this.attackAngle + target.tickCount * 0.035F;
        double radius = 1.15D + this.formationRadius * 0.25D;
        double wave = Mth.sin((target.tickCount + this.hoverOffset) * 0.17F) * 0.18D;
        return target.getEyePosition()
                .add(this.getPlanarOffset(angle, radius))
                .add(0.0D, -0.25D + wave, 0.0D);
    }

    private Vec3 getPlanarOffset(float angle, double radius) {
        return new Vec3(Mth.cos(angle) * radius, 0.0D, Mth.sin(angle) * radius);
    }

    private void moveToward(Vec3 desired, double speed) {
        Vec3 to = desired.subtract(this.position());
        if (to.lengthSqr() <= 0.0001D) {
            return;
        }
        Vec3 motion = to.normalize().scale(Math.min(speed, Math.max(0.08D, to.length() * 0.2D)));
        this.setDeltaMovement(this.getDeltaMovement().scale(0.35D).add(motion.scale(0.65D)));
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.updateRotationFromMotion(this.getDeltaMovement());
    }

    private void tryAttackTarget(ServerPlayer owner, ItemStack stack, LivingEntity target) {
        ToolStack tool = ToolStack.from(stack);
        this.attackCooldown = this.getAttackCooldown(tool);
        if (this.random.nextFloat() >= ATTACK_CHANCE) {
            return;
        }

        this.attackAngle += (this.random.nextFloat() - 0.5F) * 0.9F;
        this.attackTarget(owner, tool, target);
    }

    private void attackTarget(ServerPlayer owner, ToolStack tool, LivingEntity target) {
        boolean didHit = AttackUtil.attackEntity(
                tool,
                this,
                owner,
                InteractionHand.MAIN_HAND,
                target,
                () -> 1.0D,
                true,
                EquipmentSlot.MAINHAND,
                -1.0F,
                1.0F,
                false,
                false,
                false,
                true,
                false
        );

        this.entityData.set(DATA_ATTACK_TICKS, ATTACK_ANIMATION_TICKS);
        this.entityData.set(DATA_ATTACK_TYPE, this.random.nextInt(3));
        this.spawnSlashParticles(target);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                didHit ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_NODAMAGE,
                SoundSource.PLAYERS, 0.8F, 0.9F + this.random.nextFloat() * 0.25F);

        if (tool.isBroken()) {
            this.discard();
        }
    }

    private int getAttackCooldown(ToolStack tool) {
        float attackSpeed = Math.max(0.1F, tool.getStats().get(ToolStats.ATTACK_SPEED));
        return Math.max(1, Math.round(20.0F / attackSpeed));
    }

    private void randomizeFormation() {
        this.formationAngle = this.random.nextFloat() * Mth.TWO_PI;
        this.attackAngle = this.random.nextFloat() * Mth.TWO_PI;
        this.formationRadius = 1.4F + this.random.nextFloat() * 1.8F;
        this.hoverOffset = this.random.nextFloat() * 40.0F;
    }

    private void spawnSlashParticles(LivingEntity target) {
        if (this.level() instanceof ServerLevel serverLevel) {
            double x = target.getX();
            double y = target.getY(0.55D);
            double z = target.getZ();
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.CRIT, x, y, z, 12, 0.35D, 0.25D, 0.35D, 0.05D);
        }
    }

    private void updateRotationFromMotion(Vec3 motion) {
        if (motion.lengthSqr() <= 0.0001D) {
            return;
        }
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Mth.atan2(motion.x, motion.z) * (180F / Math.PI)));
        this.setXRot((float) (Mth.atan2(motion.y, horizontal) * (180F / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player || source.getDirectEntity() instanceof Player) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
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
    public boolean canCollideWith(Entity entity) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void checkInsideBlocks() {
    }
}

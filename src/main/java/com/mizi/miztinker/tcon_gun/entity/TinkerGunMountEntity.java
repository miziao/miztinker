package com.mizi.miztinker.tcon_gun.entity;

import net.minecraft.core.BlockPos;
import com.mizi.miztinker.item.tool.until.MiztinkerTools;
import com.mizi.miztinker.item.tool.until.ToolDefinitions;
import com.mizi.miztinker.tcon_gun.GunMountStats;
import com.mizi.miztinker.tcon_gun.GunMountEvents;
import com.mizi.miztinker.tcon_gun.integration.TconGunAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/** A single owner for the placed tool and its gun. Hands and packets only expose display copies. */
public final class TinkerGunMountEntity extends Entity {
    public static final int LEFT_LEG = 0, RIGHT_LEG = 1, TOP = 2, PART_COUNT = 3;
    public static final double GUN_HEIGHT = 15.5 / 16.0;
    private static final double SIGHT_HEIGHT = GUN_HEIGHT + 1.5 / 16.0;
    private static final String[] KEYS = {"LeftLeg", "RightLeg", "Top"};
    private static final String[] DEFAULTS = {"tconstruct:iron", "tconstruct:copper", "tconstruct:cobalt"};
    private static final EntityDataAccessor<CompoundTag> MATERIALS = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<ItemStack> MOUNT = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> GUN = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MAX_HEALTH = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_YAW = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH = SynchedEntityData.defineId(TinkerGunMountEntity.class, EntityDataSerializers.FLOAT);
    private ItemStack mountStack = ItemStack.EMPTY;
    private ItemStack gun = ItemStack.EMPTY;
    @Nullable private GunMountStats boost;
    @Nullable private Pose previousPose;
    @Nullable private Vec3 returnPosition;
    private int selectedSlot;
    private boolean dropped;
    private CompoundTag lastGunData = new CompoundTag();

    public TinkerGunMountEntity(EntityType<? extends TinkerGunMountEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override public void defineSynchedData() {
        CompoundTag materials = new CompoundTag();
        for (int part = 0; part < PART_COUNT; part++) materials.putString(KEYS[part], DEFAULTS[part]);
        entityData.define(MATERIALS, materials);
        entityData.define(MOUNT, ItemStack.EMPTY);
        entityData.define(GUN, ItemStack.EMPTY);
        entityData.define(HEALTH, 1F);
        entityData.define(MAX_HEALTH, 1F);
        entityData.define(AIM_YAW, 0F);
        entityData.define(AIM_PITCH, 0F);
    }

    public MaterialVariantId getMaterial(int part) {
        checkPart(part);
        return MaterialVariantId.parse(entityData.get(MATERIALS).getString(KEYS[part]));
    }

    public void setMaterial(int part, MaterialVariantId material) {
        checkPart(part);
        CompoundTag materials = entityData.get(MATERIALS).copy();
        materials.putString(KEYS[part], material.toString());
        entityData.set(MATERIALS, materials);
    }

    public void setMaterialsFromTool(IToolStackView tool) {
        if (tool.getMaterials().size() != PART_COUNT) throw new IllegalArgumentException("Gun mount requires three materials");
        CompoundTag materials = new CompoundTag();
        for (int part = 0; part < PART_COUNT; part++) materials.putString(KEYS[part], tool.getMaterial(part).getVariant().toString());
        entityData.set(MATERIALS, materials);
    }

    private static void checkPart(int part) {
        if (part < 0 || part >= PART_COUNT) throw new IndexOutOfBoundsException("Gun mount part: " + part);
    }

    public void setMountStack(ItemStack stack) {
        mountStack = stack.copyWithCount(1);
        ToolStack tool = ToolStack.from(mountStack);
        tool.ensureHasData();
        setMaterialsFromTool(tool);
        syncMount();
    }

    public ItemStack getMountStack() { return level().isClientSide ? entityData.get(MOUNT) : mountStack; }
    public ItemStack getGun() { return level().isClientSide ? entityData.get(GUN) : gun; }
    public float getHealth() { return entityData.get(HEALTH); }
    public float getMaxHealth() { return entityData.get(MAX_HEALTH); }
    public float getAimYaw() { return entityData.get(AIM_YAW); }
    public float getAimPitch() { return entityData.get(AIM_PITCH); }

    /** The mounted sight is shared by the camera, picking and server-side projectile launches. */
    public Vec3 getAimOrigin(float partialTick) {
        return getPosition(partialTick).add(0, SIGHT_HEIGHT, 0);
    }

    public void setAim(float yaw, float pitch) {
        entityData.set(AIM_YAW, yaw);
        entityData.set(AIM_PITCH, Math.max(-90F, Math.min(90F, pitch)));
    }

    public boolean isUsing(Player player) {
        return !isRemoved() && player.getVehicle() == this && getFirstPassenger() == player && !getGun().isEmpty();
    }

    private void ensureMount() {
        if (mountStack.isEmpty() && MiztinkerTools.tinker_gun_mount != null) {
            ListTag materials = new ListTag();
            for (int part = 0; part < PART_COUNT; part++) materials.add(StringTag.valueOf(getMaterial(part).toString()));
            setMountStack(ToolStack.createTool(MiztinkerTools.tinker_gun_mount.get(), ToolDefinitions.TINKER_GUN_MOUNT,
                MaterialNBT.readFromNBT(materials)).createStack());
        }
    }

    private void syncMount() {
        if (mountStack.isEmpty()) return;
        var tool = ToolStack.from(mountStack);
        entityData.set(MOUNT, mountStack.copy());
        entityData.set(HEALTH, (float)tool.getCurrentDurability());
        entityData.set(MAX_HEALTH, (float)tool.getStats().getInt(ToolStats.DURABILITY));
    }

    private void syncGun() {
        CompoundTag serialized = gun.save(new CompoundTag());
        if (!serialized.equals(lastGunData)) {
            lastGunData = serialized;
            entityData.set(GUN, gun.copy());
        }
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!getPassengers().isEmpty()) return InteractionResult.FAIL;
        boolean emptyHands = player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
        if (emptyHands && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide) {
                ensureMount();
                if (player.isShiftKeyDown()) {
                    if (!gun.isEmpty()) {
                        spawnAtLocation(gun.copy());
                        gun = ItemStack.EMPTY;
                        syncGun();
                    } else dropContents(false);
                } else if (!gun.isEmpty()) {
                    startUsing(player);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!held.isEmpty() && TconGunAccess.isGun(held) && getGun().isEmpty()) {
            if (!level().isClientSide) {
                gun = held.copyWithCount(1);
                held.shrink(1);
                syncGun();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    public boolean startUsing(Player player) {
        if (level().isClientSide || !getPassengers().isEmpty() || gun.isEmpty() || player.isPassenger()
                || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return false;
        ensureMount();
        if (ToolStack.from(mountStack).isBroken() || ToolStack.from(gun).isBroken()) {
            player.displayClientMessage(Component.translatable("message.miztinker.tinker_gun_mount.broken"), true);
            return false;
        }
        boost = new GunMountStats(gun, mountStack);
        gun = boost.gun();
        previousPose = player.getForcedPose();
        returnPosition = player.position();
        selectedSlot = player.getInventory().selected;
        if (!player.startRiding(this)) {
            gun = boost.cleanCopy();
            boost = null;
            return false;
        }
        player.setForcedPose(Pose.SWIMMING);
        player.setPose(Pose.SWIMMING);
        setAim(player.getYRot(), player.getXRot());
        positionRider(player);
        syncGun();
        return true;
    }

    @Override public void removePassenger(Entity passenger) {
        if (passenger instanceof Player player) player.stopUsingItem();
        if (passenger instanceof Player player && !level().isClientSide) {
            GunMountEvents.stopShootingAfterTick(player, this);
            if (boost != null) {
                gun = boost.cleanCopy();
                boost = null;
            }
            if (player.getForcedPose() == Pose.SWIMMING) player.setForcedPose(previousPose);
            Pose restored = player.getForcedPose();
            player.setPose(restored != null ? restored : player.isShiftKeyDown() ? Pose.CROUCHING : Pose.STANDING);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            previousPose = null;
            syncGun();
        }
        super.removePassenger(passenger);
    }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (getFirstPassenger() instanceof Player player && !getGun().isEmpty()) {
            getGun().inventoryTick(level(), player, player.getInventory().selected, true);
        }
        if (!level().isClientSide) {
            ensureMount();
            if (getFirstPassenger() instanceof Player player) {
                if (!player.isAlive() || player.isShiftKeyDown() || player.getInventory().selected != selectedSlot
                        || !player.getInventory().getSelected().isEmpty() || !player.getOffhandItem().isEmpty()
                        || gun.isEmpty() || getHealth() <= 0) {
                    player.stopRiding();
                } else {
                    player.setForcedPose(Pose.SWIMMING);
                    player.setPose(Pose.SWIMMING);
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                    setAim(player.getYRot(), player.getXRot());
                }
            }
            syncGun();
        }
    }

    @Override public void positionRider(Entity passenger, MoveFunction move) {
        if (hasPassenger(passenger)) {
            Vec3 look = Vec3.directionFromRotation(0, passenger.getYRot());
            // Keep the prone body on the supporting surface. The sight is independently anchored above the gun.
            Vec3 anchor = position().subtract(look.scale(0.9));
            move.accept(passenger, anchor.x, anchor.y, anchor.z);
        }
    }

    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean canAddPassenger(Entity passenger) { return getPassengers().isEmpty() && !getGun().isEmpty(); }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 preferred = returnPosition != null ? returnPosition : passenger.position();
        // LivingEntity asks for this after removePassenger; retain the entry position until this point.
        returnPosition = null;
        Vec3 behind = position().subtract(Vec3.directionFromRotation(0, passenger.getYRot()).scale(1.1));
        for (Pose pose : new Pose[]{Pose.STANDING, Pose.CROUCHING}) {
            for (Vec3 candidate : new Vec3[]{preferred, behind}) {
                if (canExitAt(passenger, pose, candidate)) {
                    passenger.setPose(pose);
                    return candidate;
                }
            }
        }
        // If the original spot has become obstructed, use a nearby supported position instead of the mount's top.
        BlockPos center = BlockPos.containing(behind);
        for (int dy : new int[]{0, -1, 1}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Vec3 candidate = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), center.offset(dx, dy, dz), true);
                    if (candidate != null && canExitAt(passenger, Pose.STANDING, candidate)) {
                        passenger.setPose(Pose.STANDING);
                        return candidate;
                    }
                }
            }
        }
        // A low ceiling may only permit the current crawling position; vanilla can stand the player up later.
        passenger.setPose(Pose.SWIMMING);
        return passenger.position();
    }

    private boolean canExitAt(LivingEntity passenger, Pose pose, Vec3 candidate) {
        var bounds = passenger.getLocalBoundsForPose(pose).move(candidate);
        return !bounds.intersects(getBoundingBox()) && level().getWorldBorder().isWithinBounds(bounds)
            && level().noCollision(passenger, bounds);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || !Float.isFinite(amount) || amount <= 0 || dropped) return false;
        if (!level().isClientSide) {
            ensureMount();
            ToolStack tool = ToolStack.from(mountStack);
            int maximum = tool.getStats().getInt(ToolStats.DURABILITY);
            tool.setDamage((int)Math.min(maximum, Math.ceil((double)tool.getDamage() + amount)));
            syncMount();
            markHurt();
            if (tool.isBroken()) dropContents(true);
        }
        return true;
    }

    private void dropContents(boolean broken) {
        if (dropped || level().isClientSide) return;
        dropped = true;
        ejectPassengers();
        ensureMount();
        if (!mountStack.isEmpty()) {
            if (broken) {
                ToolStack tool = ToolStack.from(mountStack);
                tool.setDamage(tool.getStats().getInt(ToolStats.DURABILITY));
            }
            spawnAtLocation(mountStack.copy());
        }
        ItemStack droppedGun = boost != null ? boost.cleanCopy() : gun;
        if (!droppedGun.isEmpty()) spawnAtLocation(droppedGun.copy());
        boost = null;
        gun = ItemStack.EMPTY;
        mountStack = ItemStack.EMPTY;
        discard();
    }

    @Override public void kill() { dropContents(true); }

    @Override public void remove(RemovalReason reason) {
        if (!level().isClientSide) ejectPassengers();
        super.remove(reason);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        CompoundTag saved = tag.getCompound("Materials");
        for (int part = 0; part < PART_COUNT; part++) {
            MaterialVariantId material = MaterialVariantId.tryParse(saved.getString(KEYS[part]));
            if (material != null) setMaterial(part, material);
        }
        if (tag.contains("Mount", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of(tag.getCompound("Mount"));
            if (!stack.isEmpty()) setMountStack(stack);
        }
        gun = tag.contains("Gun", Tag.TAG_COMPOUND) ? ItemStack.of(tag.getCompound("Gun")) : ItemStack.EMPTY;
        setAim(tag.contains("AimYaw", Tag.TAG_FLOAT) ? tag.getFloat("AimYaw") : getYRot(), tag.getFloat("AimPitch"));
        syncGun();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Materials", entityData.get(MATERIALS).copy());
        if (!mountStack.isEmpty()) tag.put("Mount", mountStack.save(new CompoundTag()));
        ItemStack savedGun = boost != null ? boost.cleanCopy() : gun;
        if (!savedGun.isEmpty()) tag.put("Gun", savedGun.save(new CompoundTag()));
        tag.putFloat("AimYaw", getAimYaw());
        tag.putFloat("AimPitch", getAimPitch());
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return true; }
}

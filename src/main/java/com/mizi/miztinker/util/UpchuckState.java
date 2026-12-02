package com.mizi.miztinker.util;

import com.mizi.miztinker.item.tool.TinkerWatchItem;
import com.mizi.miztinker.modifier.modifiers.Upchuck;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server gameplay only. Captured targets and the vomit stream are visualized exclusively by clients. */
public final class UpchuckState {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final String READY_AT = "miztinker:upchuck_absorb_ready";
    public static final int SWALLOW_TICKS = 20, ABSORB_TICKS = 100, COOLDOWN_TICKS = 400;

    private static final class Session {
        final UpchuckEnergy energy = new UpchuckEnergy();
        final Set<Holder<DamageType>> types = new LinkedHashSet<>();
        boolean eating, spitting, wasSneaking, visibleSpit;
        long inputUntil, absorbUntil, lastSneak = Long.MIN_VALUE / 2;
        Capture capture;
    }
    private record Capture(long finishesAt, double units) {}

    private UpchuckState() {}
    private static long now(ServerPlayer player) { return player.getServer().overworld().getGameTime(); }

    public static boolean isEnabled(Player player) { return SESSIONS.containsKey(player.getUUID()); }

    public static boolean hasWatch(Player player) {
        return WatchTransformation.hasModifier(player, Upchuck.ID);
    }

    public static boolean canUseMouth(Player player) {
        var stack = player.getMainHandItem();
        return stack.isEmpty() || stack.getItem() instanceof TinkerWatchItem;
    }

    public static void setEnabled(ServerPlayer player, boolean enabled, boolean immediate) {
        if (enabled) {
            if (isEnabled(player)) return;
            Session session = new Session();
            session.types.add(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION));
            SESSIONS.put(player.getUUID(), session);
            TransformationScaleState.UPCHUCK.begin(player.getPersistentData(), ScaleTypes.HEIGHT.getScaleData(player));
            sync(player, session);
        } else {
            Session removed = SESSIONS.remove(player.getUUID());
            if (removed != null) {
                stopCapture(player, removed);
                stopVomit(player, removed);
                MiztinkerNetwork.sendToPlayer(new UpchuckStatePacket(false, 0, false, false, 0, 0), player);
            }
            if (TransformationScaleState.UPCHUCK.hasSavedState(player.getPersistentData())) {
                TransformationScaleState.UPCHUCK.restore(player.getPersistentData(), ScaleTypes.HEIGHT.getScaleData(player), immediate);
            }
        }
    }

    public static void action(ServerPlayer player, int action) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !hasWatch(player) || !player.isAlive() || player.isSpectator()) return;
        if (action == UpchuckActionPacket.EAT_STOP) {
            session.eating = false;
            stopCapture(player, session);
        } else if (action == UpchuckActionPacket.SPIT_STOP) {
            session.spitting = false;
            stopVomit(player, session);
        } else if (canUseMouth(player)) {
            if (action == UpchuckActionPacket.EAT_START) {
                session.spitting = false;
                stopVomit(player, session);
                session.eating = true;
            } else if (action == UpchuckActionPacket.SPIT_START) {
                if (!session.energy.hasFuel()) return;
                session.eating = false;
                stopCapture(player, session);
                session.spitting = true;
            } else return;
            session.inputUntil = now(player) + 30;
        }
        sync(player, session);
    }

    public static boolean absorb(ServerPlayer player, DamageSource source, float amount) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || now(player) >= session.absorbUntil || !hasWatch(player)) return false;
        session.energy.absorb(amount);
        session.types.add(source.typeHolder());
        sync(player, session);
        return true;
    }

    public static void tick(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            if (TransformationScaleState.UPCHUCK.hasSavedState(player.getPersistentData())) setEnabled(player, false, false);
            return;
        }
        if (!hasWatch(player) || !player.isAlive() || player.isSpectator()) {
            setEnabled(player, false, false);
            return;
        }
        long now = now(player);
        boolean sneaking = player.isShiftKeyDown();
        if (sneaking && !session.wasSneaking) {
            if (now - session.lastSneak <= 7) {
                if (now >= player.getPersistentData().getLong(READY_AT)) {
                    session.absorbUntil = now + ABSORB_TICKS;
                    // Keep cooldown across cancel/re-enable, preventing a transformation toggle from bypassing it.
                    player.getPersistentData().putLong(READY_AT, session.absorbUntil + COOLDOWN_TICKS);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.miztinker.upchuck.absorbing"), true);
                }
                session.lastSneak = Long.MIN_VALUE / 2;
                sync(player, session);
            } else session.lastSneak = now;
        }
        session.wasSneaking = sneaking;
        if (!canUseMouth(player) || now > session.inputUntil) {
            session.eating = session.spitting = false;
            stopCapture(player, session);
            stopVomit(player, session);
        }
        if (session.eating) eat(player, session, now);
        if (session.spitting) spit(player, session, now);
        if (now % 5 == 0) sync(player, session);
    }

    private static void eat(ServerPlayer player, Session session, long now) {
        if (session.capture != null) {
            if (now < session.capture.finishesAt) return;
            session.energy.addUnits(session.capture.units);
            session.capture = null;
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.4F, 1.2F);
            sync(player, session);
        }
        ServerLevel level = player.serverLevel();
        BlockPos center = BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(2)));
        List<BlockPos> blocks = new ArrayList<>(27);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()) blocks.add(pos.immutable());
        }
        AABB area = new AABB(center.offset(-1, -1, -1), center.offset(2, 2, 2));
        List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, area, UpchuckState::canEat);
        int aimedIndex = aimedIndex(pickTarget(player), blocks, mobs);
        while (!blocks.isEmpty() || !mobs.isEmpty()) {
            int index = aimedIndex >= 0 ? aimedIndex : player.getRandom().nextInt(blocks.size() + mobs.size());
            aimedIndex = -1;
            boolean captured = index < blocks.size()
                    ? captureBlock(player, session, blocks.remove(index), now)
                    : captureMob(player, session, mobs.remove(index - blocks.size()), now);
            if (captured) return;
        }
    }

    static boolean canEat(LivingEntity entity) {
        return !(entity instanceof Player) && !entity.isRemoved() && entity.isAlive() && !entity.isSpectator()
                && Float.isFinite(entity.getHealth()) && entity.getHealth() > 0;
    }

    /** Both kinds share one candidate pool; a nearer entity also occludes the block behind it. */
    static int aimedIndex(HitResult hit, List<BlockPos> blocks, List<LivingEntity> mobs) {
        if (hit instanceof EntityHitResult entityHit) {
            int index = mobs.indexOf(entityHit.getEntity());
            return index < 0 ? -1 : blocks.size() + index;
        }
        return hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                ? blocks.indexOf(blockHit.getBlockPos()) : -1;
    }

    private static HitResult pickTarget(ServerPlayer player) {
        HitResult block = player.pick(Math.min(6, player.getBlockReach()), 1, false);
        Vec3 start = player.getEyePosition();
        Vec3 reach = player.getLookAngle().scale(Math.min(6, player.getEntityReach()));
        double distance = block.getType() == HitResult.Type.BLOCK
                ? Math.min(reach.lengthSqr(), start.distanceToSqr(block.getLocation())) : reach.lengthSqr();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, start.add(reach),
                player.getBoundingBox().expandTowards(reach).inflate(1),
                target -> !target.isSpectator() && target.isPickable(), distance);
        return entity == null ? block : entity;
    }

    private static boolean captureBlock(ServerPlayer player, Session session, BlockPos pos, long now) {
        ServerLevel level = player.serverLevel();
        BlockState block = level.getBlockState(pos);
        if (block.isAir()) return false;
        CompoundTag data = new CompoundTag();
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile != null) {
            data = tile.getUpdateTag().copy();
            data.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(tile.getType()).toString());
        }
        // No destroy-speed, block tags or mod-name checks. Native onRemove drops container contents.
        if (!level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3)) return false;
        session.capture = new Capture(now + SWALLOW_TICKS, 1);
        sendTracking(player, new UpchuckBlockPacket(player.getUUID(), level.dimension().location(), pos, block, data, SWALLOW_TICKS));
        return true;
    }

    private static boolean captureMob(ServerPlayer player, Session session, LivingEntity target, long now) {
        if (!canEat(target)) return false;
        double units = target.getHealth();
        // Snapshot before removal, so clients can keep the exact model/variant without a server visual entity.
        UpchuckEntityPacket packet = UpchuckEntityPacket.capture(player, target, SWALLOW_TICKS);
        target.discard(); // No hurt/death/loot calls; native removal dismounts passengers without deleting them.
        if (!target.isRemoved()) return false;
        session.capture = new Capture(now + SWALLOW_TICKS, units);
        sendTracking(player, packet);
        return true;
    }

    private static void spit(ServerPlayer player, Session session, long now) {
        if (!session.energy.hasFuel()) {
            stopVomit(player, session);
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = UpchuckGeometry.mouth(player);
        double range = loadedRange(level, start, look, session.energy.range());
        Vec3 intended = start.add(look.scale(range));
        Vec3 end = level.clip(new ClipContext(start, intended, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        List<DamageSource> sources = session.types.stream().map(type -> new DamageSource(type, player, player)).toList();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(UpchuckGeometry.STREAM_RADIUS),
                entity -> entity != player && !entity.isSpectator() && LaserBeams.canHit(entity))) {
            AABB bounds = target.getBoundingBox().inflate(UpchuckGeometry.STREAM_RADIUS);
            if (bounds.contains(start) || bounds.clip(start, end).isPresent()) UpchuckCombat.hurtBatch(target, sources, session.energy.damage());
        }
        if (!session.visibleSpit || now % 2 == 0) {
            sendTracking(player, new UpchuckVomitPacket(player.getUUID(), level.dimension().location(), start, end, 6));
            if (!session.visibleSpit) level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.6F, 0.7F);
            session.visibleSpit = true;
        }
        session.energy.consumeTick();
    }

    /** Do not load chunks just to extend a very highly charged stream. */
    private static double loadedRange(ServerLevel level, Vec3 start, Vec3 direction, double requested) {
        double range = Math.min(60_000_000, requested);
        for (double distance = 0; distance <= range; distance += 4) {
            BlockPos pos = BlockPos.containing(start.add(direction.scale(distance)));
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return Math.max(0, distance - 4);
        }
        return range;
    }

    private static void stopCapture(ServerPlayer player, Session session) {
        if (session.capture == null) return;
        session.capture = null;
        MiztinkerNetwork.sendToClient(UpchuckBlockPacket.stop(player.getUUID(), player.level().dimension().location()));
    }

    private static void stopVomit(ServerPlayer player, Session session) {
        if (!session.visibleSpit) return;
        session.visibleSpit = false;
        MiztinkerNetwork.sendToClient(new UpchuckVomitPacket(player.getUUID(), player.level().dimension().location(), Vec3.ZERO, Vec3.ZERO, 0));
    }

    private static <T> void sendTracking(ServerPlayer player, T packet) {
        MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    private static void sync(ServerPlayer player, Session session) {
        long now = now(player);
        int absorbing = (int) Math.max(0, session.absorbUntil - now);
        int cooldown = (int) Math.max(0, player.getPersistentData().getLong(READY_AT) - Math.max(now, session.absorbUntil));
        MiztinkerNetwork.sendToPlayer(new UpchuckStatePacket(true, session.energy.units(), session.eating,
                session.spitting && session.energy.hasFuel(), absorbing, cooldown), player);
    }
}

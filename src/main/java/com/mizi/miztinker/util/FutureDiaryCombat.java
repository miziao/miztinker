package com.mizi.miztinker.util;

import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.FutureDiaryDodgePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = "miztinker", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FutureDiaryCombat {
    private static final ModifierId ID = new ModifierId("miztinker", "futurediary");
    private static final Map<ServerPlayer, Long> LAST_DODGE = new WeakHashMap<>();
    private static final Set<UUID> DEAD_END = new HashSet<>();

    private FutureDiaryCombat() {}

    public static boolean isActive(Entity entity) {
        if (!(entity instanceof ServerPlayer player) || !player.isAlive() || isDeadEnd(player)) return false;
        ItemStack stack = player.getOffhandItem();
        return !stack.isEmpty() && ModifierUtil.getModifierLevel(stack, ID) > 0
                && !ToolStack.from(stack).isBroken();
    }

    public static float outgoingDamage(Entity attacker, float damage) {
        return FutureDiaryRules.amplify(damage, isActive(attacker));
    }

    public static float outgoingDamage(DamageSource source, float damage) {
        Entity attacker = source.getEntity();
        if (attacker == null && source.getDirectEntity() instanceof Projectile projectile) {
            attacker = projectile.getOwner();
        }
        return outgoingDamage(attacker, damage);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void amplifyDamage(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            event.setAmount(outgoingDamage(event.getSource(), event.getAmount()));
        }
    }

    public static void dodge(ServerPlayer player, DamageSource source) {
        Vec3 origin = source.getSourcePosition();
        if (origin == null || player.isPassenger() || player.isSleeping()) return;
        long now = player.serverLevel().getGameTime();
        Long previous = LAST_DODGE.get(player);
        if (previous != null && now >= previous && now - previous < FutureDiaryRules.DODGE_INTERVAL_TICKS) return;
        Vec3 from = player.position();
        Vec3 away = from.subtract(origin);
        if (away.horizontalDistanceSqr() < 1.0e-6 && source.getEntity() != null) {
            away = from.subtract(source.getEntity().position());
        }
        if (away.horizontalDistanceSqr() < 1.0e-6 && source.getDirectEntity() != null) {
            away = source.getDirectEntity().getDeltaMovement().scale(-1);
        }
        if (away.horizontalDistanceSqr() < 1.0e-6) away = player.getLookAngle().scale(-1);
        FutureDiaryRules.findDodge(from, away, player.getRandom().nextBoolean(),
                (previousPos, nextPos) -> isSafe(player, from, previousPos, nextPos)).ifPresent(to -> {
            LAST_DODGE.put(player, now);
            MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new FutureDiaryDodgePacket(player.getUUID(), from, to));
            player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
            player.fallDistance = 0;
        });
    }

    private static boolean isSafe(ServerPlayer player, Vec3 origin, Vec3 from, Vec3 to) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().move(to.subtract(origin)).deflate(1.0e-4);
        AABB swept = box.minmax(player.getBoundingBox().move(from.subtract(origin)).deflate(1.0e-4));
        if (box.minY < level.getMinBuildHeight() || box.maxY >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(swept)) return false;
        BlockPos min = BlockPos.containing(swept.minX, swept.minY - 0.08, swept.minZ);
        BlockPos max = BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ);
        if (!level.hasChunksAt(min, max)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
                    || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE)
                    || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.END_PORTAL)
                    || state.is(Blocks.NETHER_PORTAL)
                    || state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) return false;
        }
        AABB support = new AABB(to.x - 0.1, box.minY - 0.08, to.z - 0.1,
                to.x + 0.1, box.minY, to.z + 0.1);
        return level.noCollision(player, swept)
                && level.getBlockCollisions(player, support).iterator().hasNext();
    }

    public static boolean isDeadEnd(LivingEntity entity) {
        return DEAD_END.contains(entity.getUUID());
    }

    public static void killFromDeadEnd(LivingEntity entity) {
        if (entity.level().isClientSide() || !entity.isAlive() || !DEAD_END.add(entity.getUUID())) return;
        try {
            DamageSource source = entity.damageSources().genericKill();
            entity.getCombatTracker().recordDamage(source, entity.getHealth());
            entity.setHealth(0);
            // kill() calls hurt(), which the diary itself could block. Enter death directly.
            entity.die(source);
        } finally {
            DEAD_END.remove(entity.getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void finishDeadEnd(LivingDeathEvent event) {
        if (isDeadEnd(event.getEntity())) {
            event.setCanceled(false);
            event.getEntity().setHealth(0);
        }
    }
}

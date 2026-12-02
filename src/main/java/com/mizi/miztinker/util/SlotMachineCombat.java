package com.mizi.miztinker.util;

import com.mizi.miztinker.modifier.modifiers.SlotMachine;
import com.mizi.miztinker.modifier.modifiers.base.EntityRemoveUtil;
import com.mizi.miztinker.modifier.modifiers.base.LootForceUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;
import org.joml.Vector3f;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.mizi.miztinker.modifier.modifiers.base.AbsoluteSeverance.dropLoot;
import static com.mizi.miztinker.modifier.modifiers.base.AbsoluteSeverance.triggerKillAdvancement;
import static com.mizi.miztinker.modifier.modifiers.base.AbsoluteSeverance.setEntityDead;
import static com.mizi.miztinker.modifier.modifiers.base.ForceHurtUtil.forceHurtWithNoHealable;
import static com.mizi.miztinker.modifier.modifiers.base.ForceHurtUtil.makeNoHealable;
import static com.mizi.miztinker.modifier.modifiers.base.LivingEntityUtil.forceSetAllCandidateHealth;

@Mod.EventBusSubscriber(modid = "miztinker")
public final class SlotMachineCombat {
    private SlotMachineCombat() { }

    public static List<SlotMachineRules.Result> heldResults(LivingEntity holder) {
        List<SlotMachineRules.Result> results = new ArrayList<>();
        for (ItemStack stack : List.of(holder.getMainHandItem(), holder.getOffhandItem())) {
            if (!stack.isEmpty() && stack.is(TinkerTags.Items.MODIFIABLE)) {
                results.addAll(SlotMachine.results(ToolStack.from(stack)));
            }
        }
        return results;
    }

    private static LivingEntity attacker(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity living) return living;
        if (source.getDirectEntity() instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity living) return living;
        return null;
    }

    public static float multiplyDamage(float damage, List<SlotMachineRules.Result> results) {
        if (!(damage > 0)) return damage;
        for (SlotMachineRules.Result result : results) {
            damage = (float) Math.min(Float.MAX_VALUE, (double) damage * result.damageMultiplier());
        }
        return damage;
    }

    public static float incomingDamage(LivingEntity target, DamageSource source, float damage) {
        LivingEntity holder = attacker(source);
        return holder != null && holder != target ? multiplyDamage(damage, heldResults(holder)) : damage;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void damage(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        event.setAmount(incomingDamage(event.getEntity(), event.getSource(), event.getAmount()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hit(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !(event.getAmount() > 0)) return;
        LivingEntity holder = attacker(event.getSource());
        if (holder == null || holder == target) return;
        List<SlotMachineRules.Result> results = heldResults(holder);
        boolean gilded = false;
        double healing = 0;
        for (SlotMachineRules.Result result : results) {
            healing += result.hitHealing(holder.getMaxHealth());
            if (holder instanceof Player player) {
                if (result.experiencePoints() > 0) player.giveExperiencePoints(result.experiencePoints());
                if (result.experienceLevels() > 0) player.giveExperienceLevels(result.experienceLevels());
            }
            if (!gilded && result.treasureChance() > 0
                    && holder.getRandom().nextInt(100) < result.treasureChance()) gilded = true;
        }
        if (healing > 0 && holder.isAlive()) holder.heal((float) Math.min(Float.MAX_VALUE, healing));
        if (gilded && target.isAlive() && target.level() instanceof ServerLevel level) {
            gild(level, target, holder);
            // The forced kill has already settled this hit. Avoid subtracting the ordinary
            // hit again after Forge's damage event returns.
            event.setAmount(0);
        }
    }

    /** Called by ON_ATTACKED only after Tinkers' DAMAGE_BLOCK hooks have all declined. */
    public static void retaliate(LivingEntity holder, List<SlotMachineRules.Result> results) {
        double ratio = 0;
        for (SlotMachineRules.Result result : results) ratio += result.bellRatio();
        if (!(ratio > 0)) return;
        Vec3 center = holder.getBoundingBox().getCenter();
        AABB area = new AABB(center.subtract(2.5, 2.5, 2.5), center.add(2.5, 2.5, 2.5));
        DamageSource source = holder instanceof Player player ? holder.damageSources().playerAttack(player)
                : holder.damageSources().mobAttack(holder);
        for (LivingEntity target : holder.level().getEntitiesOfClass(LivingEntity.class, area,
                living -> living != holder && living.isAlive())) {
            float damage = (float) Math.min(Float.MAX_VALUE, target.getMaxHealth() * ratio);
            target.getCombatTracker().recordDamage(source, damage);
            target.setHealth(Math.max(0, target.getHealth() - damage));
            if (target.getHealth() <= 0) target.die(source);
        }
    }

    private static void gild(ServerLevel level, LivingEntity target, LivingEntity holder) {
        Vec3 position = target.position();
        float maximumHealth = target.getMaxHealth();
        DamageSource source = holder instanceof Player player ? holder.damageSources().playerAttack(player)
                : holder.damageSources().mobAttack(holder);
        level.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.78f, 0.12f), 1.25f),
                position.x, target.getY(0.5), position.z, 36, target.getBbWidth() * 0.5,
                target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.05);

        Collection<ItemEntity> previousCapture = target.captureDrops();
        try {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                forceHurtWithNoHealable(target, source, target.getHealth());
            } else {
                // The existing forceHurt helper calls Minecraft.getInstance(). Keep its
                // no-healing behavior without entering that client-only code on a server.
                makeNoHealable(target);
                target.getCombatTracker().recordDamage(source, target.getHealth());
                forceSetAllCandidateHealth(target, 0F);
                target.setHealth(0F);
                target.dropAllDeathLoot(source);
                target.captureDrops(new ArrayList<>());
            }
            forceSetAllCandidateHealth(target, 0F);
            target.setHealth(0F);
            dropLoot(target, source);
            target.dropAllDeathLoot(source);
            LootForceUtil.generateEntityLoot(target, holder instanceof Player player ? player.getLuck() : 0, holder instanceof Player);
            if (holder instanceof Player) triggerKillAdvancement(target, source);
        } finally {
            // forceHurt starts a new drop capture. Release it before removing the entity,
            // or its forced loot would remain in memory instead of appearing in the world.
            Collection<ItemEntity> captured = target.captureDrops(previousCapture);
            if (captured != null && captured != previousCapture) {
                if (previousCapture != null) previousCapture.addAll(captured);
                else for (ItemEntity item : captured) level.addFreshEntity(item);
            }
        }
        SlotMachineGoldDrops.enqueue(level, position, maximumHealth);
        if (!(target instanceof Player)) {
            // The enclosing vanilla hit must not start a second death/drop sequence.
            // Players finish their normal death sequence when that hit resumes.
            setEntityDead(target);
            EntityRemoveUtil.forceRemoveEntity(target);
        }
    }
}

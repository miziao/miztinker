package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.modifier.register.MiztinkerModifiers;
import com.mizi.miztinker.modifier.hook.FlightModifierHook;
import com.mizi.miztinker.modifier.hook.MiztinkerHooks;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.UltramanAnimationPacket;
import com.mizi.miztinker.util.LaserBeamStyle;
import com.mizi.miztinker.util.LaserBeams;
import com.mizi.miztinker.util.UltramanCharge;
import com.mizi.miztinker.util.TransformationScaleState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.display.RequirementsModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.KeybindInteractModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.UUID;

import static com.mizi.miztinker.modifier.modifiers.base.ForceHurtUtil.forceHurt;

public class AwakenUltraman extends NoLevelsModifier implements RequirementsModifierHook,
        ValidateModifierHook, KeybindInteractModifierHook {
    private static final String GIANT = "miztinker:ultraman_giant";
    private static final String CHARGE = "miztinker:ultraman_charge";
    private static final String CHARGE_START = "miztinker:ultraman_charge_start";
    private static final String GIANT_MAX_HEALTH = "miztinker:ultraman_max_health";
    private static final String LAST_TOGGLE = "miztinker:ultraman_last_toggle";
    private static final UUID HEALTH_UUID = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    private static final int BEAM_DAMAGE = 35;
    private static final double BEAM_LENGTH = 120.0D;
    // The Next's Evol-Ray: an intense blue-white core with cyan and violet energy around it.
    private static final LaserBeamStyle[] BEAM_LAYERS = {
            new LaserBeamStyle(0x8D8BFF, 0.7F, 0.5F, 4),
            new LaserBeamStyle(0x87DDFF, 0.9F, 0.38F, 4),
            new LaserBeamStyle(0xF5FDFF, 1, 0.26F, 5)
    };

    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.ARMOR_INTERACT, ModifierHooks.REQUIREMENTS, ModifierHooks.VALIDATE);
        builder.addHook(FlightModifierHook.ARMOR, MiztinkerHooks.FLIGHT);
    }

    @Override
    public @Nullable Component validate(IToolStackView tool, ModifierEntry entry) {
        return tool.getModifierLevel(MiztinkerModifiers.ULTRAMAN.getId()) > 0 ? null : requirementsError(entry);
    }

    @Override
    public Component requirementsError(ModifierEntry entry) {
        return Component.translatable("modifier.miztinker.awakenultraman.requirements");
    }

    @Override
    public boolean startInteract(IToolStackView tool, ModifierEntry modifier, Player player,
                                 EquipmentSlot slot, TooltipKey key) {
        if (!slot.isArmor() || tool.isBroken()) return false;
        if (!(player instanceof ServerPlayer serverPlayer)) return true;
        if (!player.isAlive() || player.isSpectator()) return false;

        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        // A single armor interaction can visit more than one piece of armor.
        if (tag.contains(LAST_TOGGLE) && tag.getLong(LAST_TOGGLE) == now) return true;
        tag.putLong(LAST_TOGGLE, now);
        if (tag.getBoolean(GIANT)) resetTransformation(serverPlayer);
        else enterGiant(serverPlayer);
        return true;
    }

    @Override
    public void stopInteract(IToolStackView tool, ModifierEntry modifier, Player player, EquipmentSlot slot) {}

    public static boolean hasArmor(Player player) {
        if (MiztinkerModifiers.AWAKEN_ULTRAMAN_STATIC_MODIFIER == null) return false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            var stack = player.getItemBySlot(slot);
            if (!stack.is(TinkerTags.Items.MODIFIABLE)) continue;
            ToolStack tool = ToolStack.from(stack);
            if (!tool.isBroken() && tool.getModifierLevel(MiztinkerModifiers.AWAKEN_ULTRAMAN_STATIC_MODIFIER.getId()) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Called once per player tick, regardless of the number of equipped modifiers. */
    public static void tick(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!hasArmor(player) || !player.isAlive() || player.isSpectator()) {
            resetTransformation(player);
            return;
        }
        if (!tag.getBoolean(GIANT)) {
            resetTransformation(player);
            return;
        }

        // Repair older saves which used a transient health modifier.
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(HEALTH_UUID) == null) {
            float previousMax = tag.contains(GIANT_MAX_HEALTH) ? tag.getFloat(GIANT_MAX_HEALTH) : player.getMaxHealth();
            addHealthModifier(health);
            player.setHealth(TransformationScaleState.rescaleHealth(player.getHealth(), previousMax, player.getMaxHealth()));
        }
        tag.putFloat(GIANT_MAX_HEALTH, player.getMaxHealth());
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10, 3, true, false, false));

        if (!player.isShiftKeyDown() || player.isSleeping() || player.isSwimming() || player.isFallFlying() || player.isPassenger()) {
            stopCharge(player);
            return;
        }
        long now = player.level().getGameTime();
        if (!tag.contains(CHARGE_START)) tag.putLong(CHARGE_START, now);
        int ticks = UltramanCharge.ticksSince(tag.getLong(CHARGE_START), now);
        int previousTicks = tag.getInt(CHARGE);
        tag.putInt(CHARGE, ticks);
        if (previousTicks == 0 || ticks == UltramanCharge.CHARGE_TICKS && previousTicks < ticks || now % 20 == 0) {
            syncAnimation(player);
        }
        if (ticks < UltramanCharge.CHARGE_TICKS) {
            if (ticks == 1 || ticks % 5 == 0) {
                player.displayClientMessage(Component.translatable("message.miztinker.ultraman.charging",
                        String.format(java.util.Locale.ROOT, "%.1f", (UltramanCharge.CHARGE_TICKS - ticks) / 20.0F)), true);
            }
        } else {
            if (previousTicks < UltramanCharge.CHARGE_TICKS) {
                player.displayClientMessage(Component.translatable("message.miztinker.ultraman.firing"), true);
            }
            shootBeam(player.serverLevel(), player, now);
        }
    }

    private static void enterGiant(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        TransformationScaleState.ULTRAMAN.begin(tag, ScaleTypes.BASE.getScaleData(player));

        float previousMax = player.getMaxHealth();
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) addHealthModifier(health);
        player.setHealth(TransformationScaleState.rescaleHealth(player.getHealth(), previousMax, player.getMaxHealth()));
        tag.putFloat(GIANT_MAX_HEALTH, player.getMaxHealth());
        tag.putBoolean(GIANT, true);
        stopCharge(player);
    }

    private static void addHealthModifier(AttributeInstance health) {
        health.removeModifier(HEALTH_UUID);
        // Save the attribute with health, so an interrupted session cannot load giant HP into a normal HP cap.
        health.addPermanentModifier(new AttributeModifier(HEALTH_UUID, "Ultraman Health", 1000,
                AttributeModifier.Operation.ADDITION));
    }

    public static void resetTransformation(ServerPlayer player) {
        resetTransformation(player, false);
    }

    public static void resetTransformationImmediately(ServerPlayer player) {
        resetTransformation(player, true);
    }

    private static void resetTransformation(ServerPlayer player, boolean immediate) {
        CompoundTag tag = player.getPersistentData();
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        boolean hasHealth = health != null && health.getModifier(HEALTH_UUID) != null;
        boolean transformed = tag.getBoolean(GIANT) || hasHealth;
        if (transformed) {
            float previousMax = hasHealth ? player.getMaxHealth()
                    : tag.contains(GIANT_MAX_HEALTH) ? tag.getFloat(GIANT_MAX_HEALTH) : player.getMaxHealth();
            if (hasHealth) health.removeModifier(HEALTH_UUID);
            player.setHealth(TransformationScaleState.rescaleHealth(player.getHealth(), previousMax, player.getMaxHealth()));
            tag.remove(GIANT);
            tag.remove(GIANT_MAX_HEALTH);
        }
        if (transformed || TransformationScaleState.ULTRAMAN.hasSavedState(tag)) {
            TransformationScaleState.ULTRAMAN.restore(tag, ScaleTypes.BASE.getScaleData(player), immediate);
        } else if (immediate && hasArmor(player)) {
            TransformationScaleState.ULTRAMAN.repairLegacyOrphan(tag, ScaleTypes.BASE.getScaleData(player));
        }
        stopCharge(player);
    }

    private static void stopCharge(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        int chargeTicks = tag.getInt(CHARGE);
        boolean charging = chargeTicks > 0;
        tag.remove(CHARGE_START);
        tag.remove(CHARGE);
        if (chargeTicks >= UltramanCharge.CHARGE_TICKS) {
            for (int layer = 0; layer < BEAM_LAYERS.length; layer++) {
                LaserBeams.remove(player.serverLevel(), beamId(player, layer));
            }
        }
        if (charging) {
            syncAnimation(player);
            player.displayClientMessage(Component.empty(), true);
        }
    }

    public static UltramanAnimationPacket animationPacket(ServerPlayer player) {
        return new UltramanAnimationPacket(player.getUUID(), player.getPersistentData().getInt(CHARGE));
    }

    private static void syncAnimation(ServerPlayer player) {
        MiztinkerNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), animationPacket(player));
    }

    private static UUID beamId(Player player, int layer) {
        UUID owner = player.getUUID();
        return new UUID(owner.getMostSignificantBits() ^ 0x5C76F8236BE14A90L,
                owner.getLeastSignificantBits() ^ layer);
    }

    private static void shootBeam(ServerLevel level, Player player, long now) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = new Vec3(-Math.cos(Math.toRadians(player.getYRot())), 0, -Math.sin(Math.toRadians(player.getYRot())));
        Vec3 up = right.cross(look).normalize();
        Vec3 start = player.getEyePosition().add(look.scale(player.getBbWidth() * 0.55))
                .add(right.scale(player.getBbWidth() * 0.18)).subtract(up.scale(player.getBbHeight() * 0.21));
        Vec3 end = start.add(look.scale(BEAM_LENGTH));
        // At the normal 7x transformation this triples the beam thickness; larger bodies scale further.
        float radiusScale = Math.min(LaserBeamStyle.MAX_RADIUS * 2, Math.max(3, player.getBbWidth() * 0.7F));
        double hitRadius = radiusScale * 0.5;
        if (now % 20 == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1);
        }
        // One broad-phase query per tick; each target is hurt only once along the ray.
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(hitRadius),
                entity -> entity != player && LaserBeams.canHit(entity))) {
            AABB hitbox = target.getBoundingBox().inflate(hitRadius);
            if (hitbox.contains(start) || hitbox.clip(start, end).isPresent()) {
                forceHurt(target, player.damageSources().generic(), BEAM_DAMAGE);
            }
        }
        if (now % 2 == 0) {
            for (int layer = 0; layer < BEAM_LAYERS.length; layer++) {
                LaserBeamStyle style = BEAM_LAYERS[layer];
                LaserBeams.update(level, beamId(player, layer), start, end, style.withRadius(style.radius() * radiusScale), 6);
            }
        }
    }
}

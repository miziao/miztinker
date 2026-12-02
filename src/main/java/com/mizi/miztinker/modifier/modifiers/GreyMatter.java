package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.util.TransformationScaleState;
import com.mizi.miztinker.util.WatchTransformation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.armor.EquipmentChangeModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.SlotStackModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentChangeContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.UUID;

public class GreyMatter extends NoLevelsModifier implements SlotStackModifierHook, EquipmentChangeModifierHook {
    private static final ModifierId ID = new ModifierId("miztinker", "greymatter");
    private static final String SHRUNK = "miztinker:grey_matter_shrunk";
    private static final String MAX_HEALTH = "miztinker:grey_matter_max_health";
    private static final UUID HEALTH_UUID = UUID.fromString("5f5e555d-aaaa-4f8e-b5aa-31c1e4a6a9cc");
    private static final float SHRUNK_MAX_HEALTH = 5;
    private static final long DUPLICATE_INTERVAL_TICKS = 5 * 60 * 20L;

    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.SLOT_STACK, ModifierHooks.EQUIPMENT_CHANGE);
    }

    @Override
    public boolean overrideOtherStackedOnMe(IToolStackView tool, ModifierEntry entry, ItemStack held,
                                           Slot slot, Player player, SlotAccess access) {
        return WatchTransformation.start(tool, entry, held, slot, player, serverPlayer -> {
            if (serverPlayer.getPersistentData().getBoolean(SHRUNK)) resetTransformation(serverPlayer, false);
            else enterShrunk(serverPlayer);
            serverPlayer.displayClientMessage(Component.translatable(serverPlayer.getPersistentData().getBoolean(SHRUNK)
                    ? "message.miztinker.greymatter.enabled" : "message.miztinker.transformation.disabled"), true);
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
        });
    }

    public static boolean hasWatch(Player player) {
        return WatchTransformation.hasModifier(player, ID);
    }

    private static void enterShrunk(ServerPlayer player) {
        TransformationScaleState.GREY_MATTER.begin(player.getPersistentData(), ScaleTypes.BASE.getScaleData(player));
        player.getPersistentData().putBoolean(SHRUNK, true);
        updateHealth(player);
    }

    private static void updateHealth(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        if (health.getModifier(HEALTH_UUID) == null || Math.abs(player.getMaxHealth() - SHRUNK_MAX_HEALTH) > 0.001F) {
            float previousMax = health.getModifier(HEALTH_UUID) != null ? player.getMaxHealth()
                    : player.getPersistentData().contains(MAX_HEALTH)
                    ? player.getPersistentData().getFloat(MAX_HEALTH) : player.getMaxHealth();
            health.removeModifier(HEALTH_UUID);
            health.addPermanentModifier(new AttributeModifier(HEALTH_UUID, "Grey Matter Health",
                    SHRUNK_MAX_HEALTH / health.getValue() - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            player.setHealth(TransformationScaleState.rescaleHealth(player.getHealth(), previousMax, player.getMaxHealth()));
        }
        player.getPersistentData().putFloat(MAX_HEALTH, player.getMaxHealth());
    }

    /** Once per player rather than once per inventory stack or armor piece. */
    public static void tick(ServerPlayer player) {
        if (!player.getPersistentData().getBoolean(SHRUNK) || !hasWatch(player) || !player.isAlive() || player.isSpectator()) {
            resetTransformation(player, false);
            return;
        }
        updateHealth(player);
        long now = player.level().getGameTime();
        if (now % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 25, 9, true, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 4, true, false, false));
        }
        if (now % DUPLICATE_INTERVAL_TICKS == 0) duplicateNearbyDrops(player.serverLevel(), player);
    }

    public static void resetTransformation(ServerPlayer player, boolean immediate) {
        CompoundTag tag = player.getPersistentData();
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        boolean hasHealth = health != null && health.getModifier(HEALTH_UUID) != null;
        boolean transformed = tag.getBoolean(SHRUNK) || hasHealth;
        if (transformed) {
            float previousMax = hasHealth ? player.getMaxHealth()
                    : tag.contains(MAX_HEALTH) ? tag.getFloat(MAX_HEALTH) : SHRUNK_MAX_HEALTH;
            if (hasHealth) health.removeModifier(HEALTH_UUID);
            player.setHealth(TransformationScaleState.rescaleHealth(player.getHealth(), previousMax, player.getMaxHealth()));
            tag.remove(SHRUNK);
            tag.remove(MAX_HEALTH);
        }
        if (transformed || TransformationScaleState.GREY_MATTER.hasSavedState(tag)) {
            TransformationScaleState.GREY_MATTER.restore(tag, ScaleTypes.BASE.getScaleData(player), immediate);
        } else if (immediate && hasWatch(player)) {
            TransformationScaleState.GREY_MATTER.repairLegacyOrphan(tag, ScaleTypes.BASE.getScaleData(player));
        }
    }

    @Override
    public void onUnequip(IToolStackView tool, ModifierEntry modifier, EquipmentChangeContext context) {
        if (context.getChangedSlot().getType() == EquipmentSlot.Type.HAND
                && context.getEntity() instanceof ServerPlayer player && !hasWatch(player)) {
            resetTransformation(player, false);
        }
    }

    private static void duplicateNearbyDrops(ServerLevel level, Player player) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(1.5),
                entity -> !entity.getItem().isEmpty())) {
            ItemEntity copy = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), item.getItem().copy());
            copy.setDeltaMovement(item.getDeltaMovement());
            level.addFreshEntity(copy);
        }
        player.displayClientMessage(Component.translatable("message.miztinker.greymatter.duplicate"), true);
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
    }
}

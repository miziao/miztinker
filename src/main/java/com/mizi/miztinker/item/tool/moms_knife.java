package com.mizi.miztinker.item.tool;

import com.mizi.miztinker.entity.AttackUtil;
import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.entity.MomsKnifeEntity;
import com.mizi.miztinker.client.MomsKnifeClientExtension;
import com.mizi.miztinker.item.tool.until.ToolDefinitions;
import com.mizi.miztinker.util.MomsKnifeVolley;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.helper.TooltipBuilder;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.utils.Util;
import slimeknights.tconstruct.tools.TinkerModifiers;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static com.mizi.miztinker.miztinker.getResource;

public class moms_knife extends ModifiableItem {
    private static final ResourceLocation CHARGING = getResource("moms_knife_charging");
    private static final ResourceLocation CHARGE_TICKS = getResource("moms_knife_charge_ticks");
    private static final ResourceLocation FLYING = getResource("moms_knife_flying");
    private static final ResourceLocation LAST_LEFT_CLICK_TICK = getResource("moms_knife_last_left_click_tick");

    public static final float POWER_THROW_THRESHOLD = 1.0F / 3.0F;
    public static final float POWER_THROW_DAMAGE_MULTIPLIER = 3.0F;
    private static final double HELD_RANGE = 0.5D;
    private static final double HELD_RADIUS = 0.18D;
    private static final double VANILLA_PLAYER_MOVEMENT_SPEED = 0.1D;
    private static final double VANILLA_PLAYER_WALK_BLOCKS_PER_SECOND = 4.317D;
    private static final double TICKS_PER_SECOND = 20.0D;
    private static final double MIN_FLIGHT_SPEED_PER_TICK = 0.02D;

    public moms_knife(Properties properties) {
        this(properties, ToolDefinitions.MOMS_KNIFE_TD);
    }

    public moms_knife(Properties properties, ToolDefinition toolDefinition) {
        super(properties, toolDefinition);
        MinecraftForge.EVENT_BUS.addListener(this::onLeftClickBlock);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(MomsKnifeClientExtension.INSTANCE);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        if (!player.level().isClientSide && stack.getItem() instanceof moms_knife) {
            handleLeftClick(player, stack);
        }
        return true;
    }

    private void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getItemStack().getItem() instanceof moms_knife) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            if (!event.getLevel().isClientSide) {
                handleLeftClick(event.getEntity(), event.getItemStack());
            }
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int itemSlot, boolean isSelected) {
        InventoryTickModifierHook.heldInventoryTick(stack, level, entity, itemSlot, isSelected);
        if (!(entity instanceof Player player)) {
            return;
        }

        ToolStack tool = ToolStack.from(stack);
        ModDataNBT data = tool.getPersistentData();
        boolean inMainHand = player.getMainHandItem() == stack;

        if (!isSelected || !inMainHand || tool.isBroken()) {
            clearCharge(data);
            return;
        }

        if (data.getBoolean(CHARGING)) {
            int fullChargeTicks = getFullChargeTicks(tool);
            int nextTicks = data.getInt(CHARGE_TICKS) + 1;
            data.putInt(CHARGE_TICKS, fullChargeTicks <= 0 ? 0 : Math.min(nextTicks, fullChargeTicks));
        }

        if (!level.isClientSide && !data.getBoolean(FLYING)) {
            attackHeldSegment(stack, tool, player);
        }
    }

    private static void handleLeftClick(Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(stack.getItem() instanceof moms_knife)) {
            return;
        }

        ToolStack tool = ToolStack.from(stack);
        ModDataNBT data = tool.getPersistentData();
        if (tool.isBroken() || data.getBoolean(FLYING)) {
            return;
        }

        int fullChargeTicks = getFullChargeTicks(tool);
        if (!data.getBoolean(CHARGING)) {
            if (fullChargeTicks <= 0) {
                launchKnife(serverPlayer, stack, tool, 1.0F);
            } else {
                data.putBoolean(CHARGING, true);
                data.putInt(CHARGE_TICKS, 0);
            }
        }
    }

    public static void releaseCharge(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof moms_knife) {
            ToolStack tool = ToolStack.from(stack);
            ModDataNBT data = tool.getPersistentData();
            if (data.getBoolean(CHARGING)) {
                float chargePercent = getChargePercent(data, getFullChargeTicks(tool));
                clearCharge(data);
                if (chargePercent > 0.0F) {
                    launchKnife(player, stack, tool, chargePercent);
                }
            }
        }
    }

    public static void handleServerLeftClick(ServerPlayer player) {
        String key = LAST_LEFT_CLICK_TICK.toString();
        long gameTime = player.level().getGameTime();
        if (player.getPersistentData().contains(key) && player.getPersistentData().getLong(key) == gameTime) {
            return;
        }
        player.getPersistentData().putLong(key, gameTime);

        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof moms_knife) {
            handleLeftClick(player, stack);
        }
    }

    private static void launchKnife(ServerPlayer player, ItemStack stack, ToolStack tool, float chargePercent) {
        float clampedCharge = Mth.clamp(chargePercent, 0.0F, 1.0F);
        double range = getMaxFlightRange(player) * clampedCharge;
        if (range <= 0.0D) {
            return;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(0.35D));
        long count = MomsKnifeVolley.count(tool.getModifierLevel(TinkerModifiers.multishot.getId()));
        UUID volley = UUID.randomUUID();
        ModDataNBT data = tool.getPersistentData();
        MomsKnifeVolley.begin(data, volley, count);
        data.putBoolean(FLYING, true);
        clearCharge(data);
        for (long i = 0; i < count; i++) {
            Vec3 direction = MomsKnifeVolley.direction(look, player.getYRot(), i, count);
            MomsKnifeEntity entity = new MomsKnifeEntity(MiztinkerEntityRegister.moms_knife.get(), player.level());
            entity.setup(player, stack, start, direction, range, clampedCharge >= POWER_THROW_THRESHOLD, volley);
            if (!player.level().addFreshEntity(entity)) finishKnifeFlight(player, volley);
        }
    }

    private static double getMaxFlightRange(Player player) {
        return Math.max(0.0D, player.getAttributeValue(ForgeMod.ENTITY_REACH.get()));
    }

    public static double getKnifeSpeedPerTick(Player player) {
        double movementSpeed = Math.max(0.0D, player.getAttributeValue(Attributes.MOVEMENT_SPEED));
        double blocksPerSecond = movementSpeed / VANILLA_PLAYER_MOVEMENT_SPEED * VANILLA_PLAYER_WALK_BLOCKS_PER_SECOND;
        return Math.max(MIN_FLIGHT_SPEED_PER_TICK, blocksPerSecond / TICKS_PER_SECOND);
    }

    public static void setFlying(Player player, boolean flying) {
        if (flying) {
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof moms_knife) {
                ToolStack.from(stack).getPersistentData().putBoolean(FLYING, true);
            }
            return;
        }

        for (ItemStack stack : player.getInventory().items) {
            clearFlying(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            clearFlying(stack);
        }
    }

    private static void clearFlying(ItemStack stack) {
        if (stack.getItem() instanceof moms_knife) {
            ToolStack.from(stack).getPersistentData().putBoolean(FLYING, false);
        }
    }

    public static void finishKnifeFlight(Player player, @Nullable UUID volley) {
        if (volley == null) {
            setFlying(player, false);
            return;
        }
        for (ItemStack stack : player.getInventory().items) finishKnifeFlight(stack, volley);
        for (ItemStack stack : player.getInventory().offhand) finishKnifeFlight(stack, volley);
    }

    private static void finishKnifeFlight(ItemStack stack, UUID volley) {
        if (stack.getItem() instanceof moms_knife) {
            ModDataNBT data = ToolStack.from(stack).getPersistentData();
            if (MomsKnifeVolley.finish(data, volley)) data.putBoolean(FLYING, false);
        }
    }

    private static int getFullChargeTicks(IToolStackView tool) {
        float attackSpeed = tool.getStats().get(ToolStats.ATTACK_SPEED);
        return Math.max(0, Math.round((5.0F - attackSpeed) * 20.0F));
    }

    private static float getChargePercent(ModDataNBT data, int fullChargeTicks) {
        if (fullChargeTicks <= 0) {
            return 1.0F;
        }
        return Mth.clamp(data.getInt(CHARGE_TICKS) / (float) fullChargeTicks, 0.0F, 1.0F);
    }

    public static float getChargePercent(ItemStack stack) {
        if (!(stack.getItem() instanceof moms_knife)) {
            return 0.0F;
        }

        ToolStack tool = ToolStack.from(stack);
        ModDataNBT data = tool.getPersistentData();
        if (!data.getBoolean(CHARGING) || tool.isBroken()) {
            return 0.0F;
        }
        return getChargePercent(data, getFullChargeTicks(tool));
    }

    private static void clearCharge(ModDataNBT data) {
        data.putBoolean(CHARGING, false);
        data.putInt(CHARGE_TICKS, 0);
    }

    private static void attackHeldSegment(ItemStack stack, ToolStack tool, Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().normalize().scale(HELD_RANGE));
        attackTargetsAlongSegment(stack, tool, player, start, end, HELD_RADIUS);
    }

    private static void attackTargetsAlongSegment(ItemStack stack, ToolStack tool, Player player, Vec3 start, Vec3 end, double radius) {
        AABB searchBox = new AABB(
                Math.min(start.x, end.x),
                Math.min(start.y, end.y),
                Math.min(start.z, end.z),
                Math.max(start.x, end.x),
                Math.max(start.y, end.y),
                Math.max(start.z, end.z)
        ).inflate(radius);

        List<LivingEntity> targets = player.level().getEntitiesOfClass(
                LivingEntity.class,
                searchBox,
                target -> canKnifeHit(player, target) && intersectsSegment(target, start, end, radius)
        );

        for (LivingEntity target : targets) {
            attackKnifeTarget(stack, tool, player, target, false, 1.0F);
        }
    }

    public static boolean attackKnifeTarget(ItemStack stack, ToolStack tool, Player player, LivingEntity target, boolean notDamageTool) {
        return attackKnifeTarget(stack, tool, player, target, notDamageTool, 1.0F);
    }

    public static boolean attackKnifeTarget(ItemStack stack, ToolStack tool, Player player, LivingEntity target, boolean notDamageTool, float damageMultiplier) {
        boolean didHit = AttackUtil.attackEntity(
                tool,
                player,
                InteractionHand.MAIN_HAND,
                target,
                () -> 1.0D,
                true,
                Util.getSlotType(InteractionHand.MAIN_HAND),
                -1.0F,
                damageMultiplier,
                false,
                notDamageTool,
                false,
                true,
                false
        );

        if (!didHit && target.isAlive() && target.invulnerableTime <= 0) {
            float damage = Math.max(1.0F, tool.getStats().get(ToolStats.ATTACK_DAMAGE) * damageMultiplier);
            didHit = target.hurt(player.damageSources().playerAttack(player), damage);
            if (didHit && !notDamageTool) {
                stack.hurtEnemy(target, player);
            }
        }
        return didHit;
    }

    public static boolean canKnifeHit(Player player, LivingEntity target) {
        if (target == player || !target.isAlive() || !target.isAttackable() || target.isSpectator()) {
            return false;
        }
        return !(target instanceof Player targetPlayer) || (!targetPlayer.isCreative() && !targetPlayer.isSpectator());
    }

    public static boolean intersectsSegment(LivingEntity target, Vec3 start, Vec3 end, double radius) {
        AABB box = target.getBoundingBox().inflate(radius);
        return box.contains(start) || box.contains(end) || box.clip(start, end).isPresent();
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public List<Component> getStatInformation(IToolStackView tool, @Nullable Player player, List<Component> tooltips, TooltipKey key, TooltipFlag tooltipFlag) {
        TooltipBuilder builder = new TooltipBuilder(tool, tooltips);
        if (tool.hasTag(TinkerTags.Items.DURABILITY)) {
            builder.add(ToolStats.DURABILITY);
        }
        if (tool.hasTag(TinkerTags.Items.MELEE)) {
            builder.add(ToolStats.ATTACK_DAMAGE);
            builder.add(ToolStats.ATTACK_SPEED);
        }
        builder.add(Component.translatable("tool_stat.miztinker.moms_knife_count",
                MomsKnifeVolley.count(tool.getModifierLevel(TinkerModifiers.multishot.getId()))));
        builder.addAllFreeSlots();
        for (ModifierEntry entry : tool.getModifierList()) {
            entry.getHook(ModifierHooks.TOOLTIP).addTooltip(tool, entry, player, tooltips, key, tooltipFlag);
        }
        return tooltips;
    }

}

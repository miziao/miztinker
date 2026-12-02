package com.mizi.miztinker.tcon_gun.tool;

import com.kirisamey.tconguns.tools.TicgToolStats;
import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.item.tool.until.ToolDefinitions;
import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.List;

public final class TinkerGunMountItem extends ModifiableItem {
    public TinkerGunMountItem(Properties properties) { super(properties, ToolDefinitions.TINKER_GUN_MOUNT); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null || context.getClickedFace() != Direction.UP || ToolStack.from(stack).isBroken()) {
            return InteractionResult.FAIL;
        }
        Vec3 hit = context.getClickLocation();
        if (!player.mayUseItemAt(context.getClickedPos().above(), context.getClickedFace(), stack)) return InteractionResult.FAIL;
        TinkerGunMountEntity mount = MiztinkerEntityRegister.TINKER_GUN_MOUNT.get().create(context.getLevel());
        if (mount == null) return InteractionResult.FAIL;
        mount.setPos(hit.x, hit.y + 0.001, hit.z);
        mount.setYRot(player.getYRot());
        mount.setAim(player.getYRot(), 0);
        if (!context.getLevel().noCollision(mount, mount.getBoundingBox())
                || !context.getLevel().getEntities(mount, mount.getBoundingBox(), Entity::isPickable).isEmpty()) {
            return InteractionResult.FAIL;
        }
        if (!context.getLevel().isClientSide) {
            mount.setMountStack(stack.copyWithCount(1));
            if (!context.getLevel().addFreshEntity(mount)) return InteractionResult.FAIL;
            // The entity owns the placed tool, including in creative, so recovery cannot duplicate it.
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public List<Component> getStatInformation(IToolStackView tool, @Nullable Player player, List<Component> tooltips,
                                               TooltipKey key, TooltipFlag flag) {
        super.getStatInformation(tool, player, tooltips, key, flag);
        tooltips.add(TicgToolStats.GUN_VELOCITY.formatValue(tool.getStats().get(TicgToolStats.GUN_VELOCITY)));
        tooltips.add(TicgToolStats.GUN_ACCURACY.formatValue(tool.getStats().get(TicgToolStats.GUN_ACCURACY)));
        tooltips.add(TicgToolStats.GUN_RECOIL.formatValue(tool.getStats().get(TicgToolStats.GUN_RECOIL)));
        tooltips.add(TicgToolStats.GUN_RECOIL_RETURN.formatValue(tool.getStats().get(TicgToolStats.GUN_RECOIL_RETURN)));
        return tooltips;
    }
}

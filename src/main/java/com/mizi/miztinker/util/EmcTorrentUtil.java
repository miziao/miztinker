package com.mizi.miztinker.util;

import com.mizi.miztinker.modifier.modifiers.EMC_torrent;
import moze_intel.projecte.api.capabilities.PECapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.math.BigDecimal;
import java.math.BigInteger;

public final class EmcTorrentUtil {
    private static final BigDecimal EMC_RATE = BigDecimal.valueOf(6);

    private EmcTorrentUtil() {}

    public static boolean hasEmcTorrent(ServerPlayer player) {
        return hasEmcTorrent(player.getMainHandItem())
                || hasEmcTorrent(player.getOffhandItem());
    }

    public static boolean hasEmcTorrent(ItemStack stack) {
        return ModifierUtil.getModifierLevel(stack, EMC_torrent.EMC_TORRENT_ID) > 0
                && !stack.getTag().getBoolean(ToolStack.TAG_BROKEN);
    }

    public static BigInteger emcForDamage(float damage) {
        if (!(damage > 0) || !Float.isFinite(damage)) return BigInteger.ZERO;
        return BigDecimal.valueOf((double) damage).multiply(EMC_RATE).toBigInteger();
    }

    public static void addEmc(ServerPlayer player, float damage) {
        BigInteger amount = emcForDamage(damage);
        if (amount.signum() == 0) return;
        player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY).ifPresent(knowledge -> {
            knowledge.setEmc(knowledge.getEmc().add(amount));
            knowledge.syncEmc(player);
        });
    }
}

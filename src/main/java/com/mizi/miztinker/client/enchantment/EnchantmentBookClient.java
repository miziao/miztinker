package com.mizi.miztinker.client.enchantment;

import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.EnchantmentBookPacket;
import com.mizi.miztinker.util.NbtEnchantments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

/** Creative clicks are local; predict only tool NBT while the server creates any returned book. */
public final class EnchantmentBookClient {
    private EnchantmentBookClient() {}

    public static void request(ItemStack stack, ModDataNBT persistent, ItemStack held, Slot slot) {
        Minecraft minecraft = Minecraft.getInstance();
        int inventorySlot = findInventorySlot(minecraft.screen, minecraft.player, slot);
        if (inventorySlot < 0) return;
        // Send first: vanilla then sends this predicted tool tag through its creative-slot synchronization.
        MiztinkerNetwork.sendToServer(new EnchantmentBookPacket(inventorySlot, held.copyWithCount(1)));
        NbtEnchantments.migrate(stack, persistent);
        if (held.is(Items.ENCHANTED_BOOK)) NbtEnchantments.addFromBook(stack, held);
        else NbtEnchantments.extract(stack);
        slot.setChanged();
    }

    /** Category/search tabs also have real hotbar slots; wrappers may expose a menu index instead of an inventory index. */
    public static int findInventorySlot(Screen screen, Player player, Slot slot) {
        if (!(screen instanceof CreativeModeInventoryScreen) || player == null || !player.isCreative()
                || slot == null || slot.container != player.getInventory() || slot.getContainerSlot() < 0) return -1;
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return -1;
        var inventory = player.getInventory();
        int index = slot.getContainerSlot();
        if (index <= 40 && inventory.getItem(index) == stack) return index;
        for (int candidate = 0; candidate <= 40; candidate++) {
            if (inventory.getItem(candidate) == stack) return candidate;
        }
        return -1;
    }
}

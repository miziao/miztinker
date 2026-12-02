package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.modifier.modifiers.Extraterrestrial_Forces_Botania;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.function.Supplier;

/** Only creative cursors need a book snapshot; the tool always comes from the server's own inventory. */
public record EnchantmentBookPacket(int inventorySlot, ItemStack book) {
    public EnchantmentBookPacket(FriendlyByteBuf buffer) { this(buffer.readVarInt(), buffer.readItem()); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeVarInt(inventorySlot); buffer.writeItem(book); }

    public boolean isValidInput() {
        return inventorySlot >= 0 && inventorySlot <= 40 && book.getCount() == 1
                && (book.is(Items.BOOK) || book.is(Items.ENCHANTED_BOOK) && !EnchantedBookItem.getEnchantments(book).isEmpty());
    }

    public static void handle(EnchantmentBookPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            var player = context.get().getSender();
            if (player == null || !player.isCreative() || player.isSpectator() || !player.isAlive()
                    || player.containerMenu != player.inventoryMenu || !packet.isValidInput()) return;
            player.inventoryMenu.slots.stream()
                    .filter(slot -> slot.container == player.getInventory() && slot.getContainerSlot() == packet.inventorySlot)
                    .findFirst().ifPresent(slot -> {
                        ItemStack stack = slot.getItem();
                        if (stack.getCount() != 1 || !slot.allowModification(player) || !(stack.getItem() instanceof IModifiable)) return;
                        ToolStack tool = ToolStack.from(stack);
                        var entry = tool.getModifiers().getEntry(Extraterrestrial_Forces_Botania.ID);
                        if (entry.getLevel() <= 0) return;
                        entry.getHook(ModifierHooks.SLOT_STACK).overrideOtherStackedOnMe(tool, entry, packet.book.copy(), slot, player, SlotAccess.NULL);
                        player.inventoryMenu.broadcastChanges();
                    });
        });
        context.get().setPacketHandled(true);
    }
}

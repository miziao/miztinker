package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.util.WatchTransformation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import slimeknights.tconstruct.library.modifiers.hook.interaction.SlotStackModifierHook;

import java.util.function.Supplier;

/** Creative inventory clicks are local; dispatch the same validated native slot hook on the server. */
public record WatchTransformationPacket(InteractionHand hand) {
    public WatchTransformationPacket(FriendlyByteBuf buffer) { this(buffer.readEnum(InteractionHand.class)); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeEnum(hand); }

    public static void handle(WatchTransformationPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            var player = context.get().getSender();
            if (player == null || !player.isCreative() || player.containerMenu != player.inventoryMenu
                    || !player.inventoryMenu.getCarried().isEmpty()) return;
            ItemStack stack = player.getItemInHand(packet.hand);
            if (!WatchTransformation.isHeldWatch(player, stack)) return;
            player.inventoryMenu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem() == stack)
                    .findFirst().ifPresent(slot -> SlotStackModifierHook.overrideOtherStackedOnMe(stack, ItemStack.EMPTY, slot,
                            ClickAction.SECONDARY, player, new SlotAccess() {
                                @Override public ItemStack get() { return player.inventoryMenu.getCarried(); }
                                @Override public boolean set(ItemStack carried) { player.inventoryMenu.setCarried(carried); return true; }
                            }));
        });
        context.get().setPacketHandled(true);
    }
}

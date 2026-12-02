package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.item.tool.moms_knife;
import com.mizi.miztinker.modifier.hook.LeftClickModifierHook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MizLeftClickEmptyPacket {
    private final boolean release;

    public MizLeftClickEmptyPacket() {
        this(false);
    }

    public MizLeftClickEmptyPacket(boolean release) {
        this.release = release;
    }

    public MizLeftClickEmptyPacket(FriendlyByteBuf buf) {
        this.release = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.release);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                ItemStack stack = player.getMainHandItem();
                if (this.release) {
                    moms_knife.releaseCharge(player);
                } else {
                    moms_knife.handleServerLeftClick(player);
                    LeftClickModifierHook.handleLeftClick(stack, player, EquipmentSlot.MAINHAND);
                }
            }
        });
        return true;
    }
}

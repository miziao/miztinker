package com.mizi.miztinker.network;

import com.mizi.miztinker.modifier.modifiers.ColorModifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.function.Supplier;

public class ColorSyncPacket {
    private final int r, g, b;

    public ColorSyncPacket(int r, int g, int b) {
        this.r = Mth.clamp(r, 0, 255);
        this.g = Mth.clamp(g, 0, 255);
        this.b = Mth.clamp(b, 0, 255);
    }

    public ColorSyncPacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), buffer.readInt(), buffer.readInt());
    }

    public void toBytes(FriendlyByteBuf buffer) {
        buffer.writeInt(r);
        buffer.writeInt(g);
        buffer.writeInt(b);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.isShiftKeyDown()) {
                ItemStack stack = player.getMainHandItem();
                if (ModifierUtil.getModifierLevel(stack, ColorModifier.ID) > 0) {
                    ToolStack tool = ToolStack.from(stack);
                    tool.getPersistentData().putInt(ColorModifier.ENTITY_COLOR_RED, r);
                    tool.getPersistentData().putInt(ColorModifier.ENTITY_COLOR_GREEN, g);
                    tool.getPersistentData().putInt(ColorModifier.ENTITY_COLOR_BLUE, b);
                }
            }
        });
        context.setPacketHandled(true);
    }
}

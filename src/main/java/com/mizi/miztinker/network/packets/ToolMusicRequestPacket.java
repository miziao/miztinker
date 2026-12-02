package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.modifier.modifiers.base.BaseToolMusic;
import com.mizi.miztinker.network.MiztinkerNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.network.NetworkEvent;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.function.Supplier;

/** Resolve the sound from the actual tool, rather than allowing arbitrary client-supplied sounds. */
public record ToolMusicRequestPacket(int container, int slot, ModifierId modifier, boolean playing) {
    public ToolMusicRequestPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), new ModifierId(buffer.readResourceLocation()), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(container);
        buffer.writeVarInt(slot);
        buffer.writeResourceLocation(modifier);
        buffer.writeBoolean(playing);
    }

    public static void handle(ToolMusicRequestPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || player.containerMenu.containerId != packet.container
                    || packet.slot < 0 || packet.slot >= player.containerMenu.slots.size()) return;
            Slot slot = player.containerMenu.getSlot(packet.slot);
            if (!slot.allowModification(player) || !slot.getItem().is(TinkerTags.Items.MODIFIABLE)) return;
            for (ModifierEntry entry : ToolStack.from(slot.getItem()).getModifiers()) {
                if (entry.getId().equals(packet.modifier) && entry.getLevel() > 0
                        && entry.getModifier() instanceof BaseToolMusic music) {
                    SoundEvent sound = music.getSound();
                    if (sound != null) {
                        // One small message per click; distant clients only stop old instances, never start new audio.
                        MiztinkerNetwork.sendToClient(new ToolMusicPlaybackPacket(player.getUUID(),
                                player.level().dimension().location(), sound.getLocation(), player.position(), packet.playing));
                    }
                    break;
                }
            }
        });
        context.get().setPacketHandled(true);
    }
}

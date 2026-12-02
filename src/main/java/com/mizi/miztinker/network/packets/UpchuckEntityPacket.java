package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.upchuck.UpchuckClient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** A detached client model snapshot, not an entity spawn packet. */
public record UpchuckEntityPacket(UUID owner, ResourceLocation dimension, CompoundTag entityData,
                                  ClientboundSetEntityDataPacket syncedData, int ticks) {
    public UpchuckEntityPacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readResourceLocation(), buffer.readNbt(),
                new ClientboundSetEntityDataPacket(buffer), buffer.readVarInt());
    }

    public static UpchuckEntityPacket capture(Player owner, LivingEntity target, int ticks) {
        CompoundTag data = target.saveWithoutId(new CompoundTag());
        data.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
        data.remove("Passengers");
        var synced = target.getEntityData().getNonDefaultValues();
        return new UpchuckEntityPacket(owner.getUUID(), owner.level().dimension().location(), data,
                new ClientboundSetEntityDataPacket(target.getId(), synced == null ? List.of() : synced), ticks);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(owner);
        buffer.writeResourceLocation(dimension);
        buffer.writeNbt(entityData);
        syncedData.write(buffer);
        buffer.writeVarInt(ticks);
    }

    public static void handle(UpchuckEntityPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> UpchuckClient.capture(packet)));
        context.get().setPacketHandled(true);
    }
}

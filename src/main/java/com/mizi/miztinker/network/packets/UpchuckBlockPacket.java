package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.upchuck.UpchuckClient;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record UpchuckBlockPacket(UUID owner, ResourceLocation dimension, BlockPos origin,
                                 BlockState block, CompoundTag blockData, int ticks) {
    public UpchuckBlockPacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readResourceLocation(), buffer.readBlockPos(),
                Block.stateById(buffer.readVarInt()), buffer.readNbt(), buffer.readVarInt());
    }
    public static UpchuckBlockPacket stop(UUID owner, ResourceLocation dimension) {
        return new UpchuckBlockPacket(owner, dimension, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), new CompoundTag(), 0);
    }
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(owner);
        buffer.writeResourceLocation(dimension);
        buffer.writeBlockPos(origin);
        buffer.writeVarInt(Block.getId(block));
        buffer.writeNbt(blockData);
        buffer.writeVarInt(ticks);
    }
    public static void handle(UpchuckBlockPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> UpchuckClient.capture(packet)));
        context.get().setPacketHandled(true);
    }
}

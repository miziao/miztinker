package com.mizi.miztinker.network;

import com.mizi.miztinker.network.packets.*;
import com.mizi.miztinker.network.packets.HudCharge.MurasamaEnergyPointCharge;
import com.mizi.miztinker.network.packets.HudCharge.MurasamaEnergyQuantityCharge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import static com.mizi.miztinker.miztinker.getResource;

public class MiztinkerNetwork {
    private static int packetId = 0; // 统一使用这个计数器

    public static final SimpleChannel INSTANCE =
            NetworkRegistry.newSimpleChannel(
                    getResource("packet"),
                    () -> "1",
                    "1"::equals,
                    "1"::equals
            );

    private static int id() {
        return packetId++;
    }

    public static void init() {
        INSTANCE.messageBuilder(ScabbardPacket.class, id(), NetworkDirection.PLAY_TO_SERVER).decoder(ScabbardPacket::decode).encoder(ScabbardPacket::encode).consumerMainThread(ScabbardPacket::handlePacket).add();
        INSTANCE.messageBuilder(MizitinkerKeyInputPKT.class, id(), NetworkDirection.PLAY_TO_SERVER).decoder(MizitinkerKeyInputPKT::decode).encoder(MizitinkerKeyInputPKT::encode).consumerMainThread(MizitinkerKeyInputPKT::handlePacket).add();

        INSTANCE.messageBuilder(MurasamaEnergyQuantityCharge.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(MurasamaEnergyQuantityCharge::new).encoder(MurasamaEnergyQuantityCharge::encode).consumerMainThread(MurasamaEnergyQuantityCharge::handle).add();
        INSTANCE.messageBuilder(MurasamaEnergyPointCharge.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(MurasamaEnergyPointCharge::new).encoder(MurasamaEnergyPointCharge::encode).consumerMainThread(MurasamaEnergyPointCharge::handle).add();


        INSTANCE.messageBuilder(PlaySoundPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT).decoder(PlaySoundPacket::decode).encoder(PlaySoundPacket::encode).consumerMainThread(PlaySoundPacket::handle).add();
        INSTANCE.messageBuilder(TimeStopPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(TimeStopPacket::decode)
                .encoder(TimeStopPacket::encode)
                .consumerMainThread(TimeStopPacket::handle)
                .add();

        INSTANCE.messageBuilder(HolyProtectionParticlePacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(HolyProtectionParticlePacket::decode)
                .encoder(HolyProtectionParticlePacket::encode)
                .consumerMainThread(HolyProtectionParticlePacket::handle)
                .add();

        INSTANCE.messageBuilder(MizLeftClickEmptyPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(MizLeftClickEmptyPacket::new)
                .encoder(MizLeftClickEmptyPacket::toBytes)
                .consumerMainThread(MizLeftClickEmptyPacket::handle)
                .add();

            INSTANCE.messageBuilder(WeatherChangePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                    .decoder(WeatherChangePacket::decode)
                    .encoder(WeatherChangePacket::encode)
                    .consumerMainThread(WeatherChangePacket::handle)
                    .add();

        INSTANCE.messageBuilder(TimeChangePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(TimeChangePacket::decode)
                .encoder(TimeChangePacket::encode)
                .consumerMainThread(TimeChangePacket::handle)
                .add();

        INSTANCE.messageBuilder(ShieldSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(ShieldSyncPacket::new)
                .encoder(ShieldSyncPacket::encode)
                .consumerMainThread(ShieldSyncPacket::handle)
                .add();

        INSTANCE.messageBuilder(ColorSyncPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ColorSyncPacket::new)
                .encoder(ColorSyncPacket::toBytes)
                .consumerMainThread(ColorSyncPacket::handle)
                .add();

        INSTANCE.messageBuilder(UltramanAnimationPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(UltramanAnimationPacket::new)
                .encoder(UltramanAnimationPacket::encode)
                .consumerMainThread(UltramanAnimationPacket::handle)
                .add();

        INSTANCE.messageBuilder(FutureDiaryDodgePacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(FutureDiaryDodgePacket::new)
                .encoder(FutureDiaryDodgePacket::encode)
                .consumerMainThread(FutureDiaryDodgePacket::handle)
                .add();

        INSTANCE.messageBuilder(GhostfreakStatePacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(GhostfreakStatePacket::new)
                .encoder(GhostfreakStatePacket::encode)
                .consumerMainThread(GhostfreakStatePacket::handle)
                .add();

        INSTANCE.messageBuilder(LaserBeamPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(LaserBeamPacket::new)
                .encoder(LaserBeamPacket::encode)
                .consumerMainThread(LaserBeamPacket::handle)
                .add();

        INSTANCE.messageBuilder(ToolMusicRequestPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ToolMusicRequestPacket::new)
                .encoder(ToolMusicRequestPacket::encode)
                .consumerMainThread(ToolMusicRequestPacket::handle)
                .add();

        INSTANCE.messageBuilder(ToolMusicPlaybackPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(ToolMusicPlaybackPacket::new)
                .encoder(ToolMusicPlaybackPacket::encode)
                .consumerMainThread(ToolMusicPlaybackPacket::handle)
                .add();

        INSTANCE.messageBuilder(UpchuckActionPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(UpchuckActionPacket::new).encoder(UpchuckActionPacket::encode)
                .consumerMainThread(UpchuckActionPacket::handle).add();
        INSTANCE.messageBuilder(UpchuckStatePacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(UpchuckStatePacket::new).encoder(UpchuckStatePacket::encode)
                .consumerMainThread(UpchuckStatePacket::handle).add();
        INSTANCE.messageBuilder(UpchuckBlockPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(UpchuckBlockPacket::new).encoder(UpchuckBlockPacket::encode)
                .consumerMainThread(UpchuckBlockPacket::handle).add();
        INSTANCE.messageBuilder(UpchuckVomitPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(UpchuckVomitPacket::new).encoder(UpchuckVomitPacket::encode)
                .consumerMainThread(UpchuckVomitPacket::handle).add();

        INSTANCE.messageBuilder(WatchTransformationPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(WatchTransformationPacket::new).encoder(WatchTransformationPacket::encode)
                .consumerMainThread(WatchTransformationPacket::handle).add();

        INSTANCE.messageBuilder(WatchTransformationAnimationPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(WatchTransformationAnimationPacket::new).encoder(WatchTransformationAnimationPacket::encode)
                .consumerMainThread(WatchTransformationAnimationPacket::handle).add();

        INSTANCE.messageBuilder(EnchantmentBookPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(EnchantmentBookPacket::new).encoder(EnchantmentBookPacket::encode)
                .consumerMainThread(EnchantmentBookPacket::handle).add();

        INSTANCE.messageBuilder(UpchuckEntityPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(UpchuckEntityPacket::new).encoder(UpchuckEntityPacket::encode)
                .consumerMainThread(UpchuckEntityPacket::handle).add();


    }


    public static <MSG> void sendToServer(MSG msg){
        INSTANCE.sendToServer(msg);
    }

    public static <MSG> void sendToPlayer(MSG msg, ServerPlayer player){
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static <MSG> void sendToNear(MSG msg, net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, double range) {
        INSTANCE.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(pos.x, pos.y, pos.z, range, level.dimension())), msg);
    }

    public static <MSG> void sendToClient(MSG msg){
        INSTANCE.send(PacketDistributor.ALL.noArg(), msg);
    }
}

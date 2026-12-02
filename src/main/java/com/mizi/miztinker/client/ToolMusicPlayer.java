package com.mizi.miztinker.client;

import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.ToolMusicPlaybackPacket;
import com.mizi.miztinker.network.packets.ToolMusicRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.modifiers.ModifierId;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One sound instance per performer, so stopping a song never stops another player's copy. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class ToolMusicPlayer {
    private static final Map<UUID, SoundInstance> PLAYING = new HashMap<>();
    private static ClientLevel world;

    private ToolMusicPlayer() {}

    public static void toggle(SoundEvent sound, int slot, ModifierId modifier) {
        checkWorld();
        Minecraft minecraft = Minecraft.getInstance();
        if (world == null || minecraft.player == null) return;
        UUID owner = minecraft.player.getUUID();
        SoundInstance current = PLAYING.get(owner);
        boolean play = current == null || !current.getLocation().equals(sound.getLocation())
                || !minecraft.getSoundManager().isActive(current);
        // Predict locally: a quick second click stops the first instance even before the server replies.
        setPlaying(owner, play ? sound : null, minecraft.player.position());
        MiztinkerNetwork.sendToServer(new ToolMusicRequestPacket(minecraft.player.containerMenu.containerId,
                slot, modifier, play));
    }

    public static void receive(ToolMusicPlaybackPacket packet) {
        checkWorld();
        Minecraft minecraft = Minecraft.getInstance();
        if (world == null || minecraft.player == null || packet.owner().equals(minecraft.player.getUUID())) return;
        SoundEvent sound = packet.playing() ? ForgeRegistries.SOUND_EVENTS.getValue(packet.sound()) : null;
        // Stops reach previous listeners too, even if the performer has moved or changed dimension.
        if (sound != null && (!world.dimension().location().equals(packet.dimension())
                || minecraft.player.distanceToSqr(packet.origin()) > Math.pow(sound.getRange(1), 2))) sound = null;
        setPlaying(packet.owner(), sound, packet.origin());
    }

    private static void setPlaying(UUID owner, SoundEvent sound, Vec3 origin) {
        var manager = Minecraft.getInstance().getSoundManager();
        SoundInstance previous = PLAYING.remove(owner);
        if (previous != null) manager.stop(previous);
        if (sound == null) return;
        SoundInstance instance = new SimpleSoundInstance(sound, SoundSource.PLAYERS, 1, 1,
                RandomSource.create(), origin.x, origin.y, origin.z);
        PLAYING.put(owner, instance);
        manager.play(instance);
    }

    private static void clear() {
        PLAYING.values().forEach(Minecraft.getInstance().getSoundManager()::stop);
        PLAYING.clear();
    }

    private static void checkWorld() {
        ClientLevel current = Minecraft.getInstance().level;
        if (world != current) {
            clear();
            world = current;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        checkWorld();
        PLAYING.values().removeIf(sound -> !Minecraft.getInstance().getSoundManager().isActive(sound));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        world = null;
    }
}

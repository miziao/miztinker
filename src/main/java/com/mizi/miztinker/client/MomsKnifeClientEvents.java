package com.mizi.miztinker.client;

import com.mizi.miztinker.item.tool.moms_knife;
import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.MizLeftClickEmptyPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.mizi.miztinker.miztinker.MODID;

@Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MomsKnifeClientEvents {
    private static boolean wasAttackDownWithKnife;

    @SubscribeEvent
    public static void onAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isAttack() || event.getHand() != InteractionHand.MAIN_HAND || minecraft.player == null) {
            return;
        }

        if (minecraft.player.getMainHandItem().getItem() instanceof moms_knife) {
            event.setSwingHand(false);
            event.setCanceled(true);
            MiztinkerNetwork.INSTANCE.sendToServer(new MizLeftClickEmptyPacket(false));
            wasAttackDownWithKnife = true;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            wasAttackDownWithKnife = false;
            return;
        }

        boolean holdingKnife = minecraft.player.getMainHandItem().getItem() instanceof moms_knife;
        boolean attackDown = minecraft.options.keyAttack.isDown();
        if (wasAttackDownWithKnife && (!attackDown || !holdingKnife)) {
            MiztinkerNetwork.INSTANCE.sendToServer(new MizLeftClickEmptyPacket(true));
        }
        wasAttackDownWithKnife = attackDown && holdingKnife;
    }
}

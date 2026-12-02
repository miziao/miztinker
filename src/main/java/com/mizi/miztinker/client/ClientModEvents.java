package com.mizi.miztinker.client;

import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.client.laser.LaserBeamRenderer;
import com.mizi.miztinker.client.upchuck.UpchuckBlockRenderer;
import com.mizi.miztinker.client.upchuck.UpchuckHud;
import com.mizi.miztinker.client.hud.ModifierHuds;
import com.mizi.miztinker.client.watch.TinkerWatchLayer;
import com.mizi.miztinker.client.watch.TinkerWatchRenderer;
import com.mizi.miztinker.entity.boss.render.MiziAoRenderer;
import com.mizi.miztinker.entity.boss.render.TitanWardenRenderer;
import com.mizi.miztinker.item.tool.until.MiztinkerTools;
import com.mizi.miztinker.key.MiztinkerKey;
import com.mizi.miztinker.modifier.register.MiztinkerBlocks;
import com.mizi.miztinker.tcon_gun.TconGunCompat;
import com.mizi.miztinker.tcon_gun.client.TinkerGunMountRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import slimeknights.tconstruct.library.client.model.TinkerItemProperties;

import static com.mizi.miztinker.item.tool.until.MiztinkerTools.broom;
import static com.mizi.miztinker.miztinker.MODID;
@SuppressWarnings({"deprecation", "removal"})
@Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    /** Called during client config construction, before Forge loads the config file. */
    public static void registerHudPanels() {
        ModifierHuds.register("upchuck", UpchuckHud.PANEL);
        ModifierHuds.register("equivalent_armor", ShieldGuiHandler.PANEL);
        ModifierHuds.register("search_beacon", SearchBeaconClientHandler.PANEL);
    }

    @SubscribeEvent

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(MiztinkerBlocks.TINKER_LANTERN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(MiztinkerBlocks.DYNAMAX_SAPLING.get(), RenderType.cutout());

            TinkerItemProperties.registerToolProperties(MiztinkerTools.lollipop.get());
            TinkerItemProperties.registerToolProperties(MiztinkerTools.tinker_loli_pickaxe.get());
            TinkerItemProperties.registerToolProperties(MiztinkerTools.old_sword.get());
            TinkerItemProperties.registerToolProperties(broom.get());
            TinkerItemProperties.registerToolProperties(MiztinkerTools.murasama.get());
            TinkerItemProperties.registerToolProperties(MiztinkerTools.moms_knife.get());
            TinkerItemProperties.registerToolProperties(MiztinkerTools.tinker_watch.get());
            if (MiztinkerTools.tinker_gun_mount != null) {
                TinkerItemProperties.registerToolProperties(MiztinkerTools.tinker_gun_mount.get());
                TinkerItemProperties.registerBrokenProperty(MiztinkerTools.tinker_gun_mount.get());
            }

            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.lollipop.get());
            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.tinker_loli_pickaxe.get());
            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.old_sword.get());
            TinkerItemProperties.registerBrokenProperty(broom.get());
            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.murasama.get());
            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.moms_knife.get());
            TinkerItemProperties.registerBrokenProperty(MiztinkerTools.tinker_watch.get());
        });

        com.mizi.miztinker.MusicSlots.init();
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (MiztinkerEntityRegister.TINKER_GUN_MOUNT != null) {
            event.registerEntityRenderer(MiztinkerEntityRegister.TINKER_GUN_MOUNT.get(), TinkerGunMountRenderer::new);
        }
        event.registerEntityRenderer(MiztinkerEntityRegister.UPCHUCK_BLOCK.get(), UpchuckBlockRenderer::new);
        event.registerEntityRenderer(MiztinkerEntityRegister.LASER_BEAM.get(), LaserBeamRenderer::new);
        event.registerEntityRenderer(MiztinkerEntityRegister.SLOT_MACHINE_GOLD.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(MiztinkerEntityRegister.MIZI_AO.get(), MiziAoRenderer::new);
        event.registerEntityRenderer(MiztinkerEntityRegister.TITAN_WARDEN.get(), TitanWardenRenderer::new);

        event.registerBlockEntityRenderer(MiztinkerBlocks.MAIMAI_FULL_BE.get(), context -> new MaimaiFullRenderer());
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skinName : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skinName);

            if (renderer != null) {
                renderer.addLayer(new com.mizi.miztinker.client.OniMikoBowRender(renderer));
                renderer.addLayer(new com.mizi.miztinker.client.TigaShieldLayer(renderer));
                renderer.addLayer(new TinkerWatchLayer(renderer));
            }
        }
        LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> steve = event.getSkin("default");
        LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> alex = event.getSkin("slim");

        if (steve != null) steve.addLayer(new OniMikoBowRender(steve));
        if (alex != null) alex.addLayer(new OniMikoBowRender(alex));
    }

    @SubscribeEvent
    public static void onKeyRegister(RegisterKeyMappingsEvent event) {
        event.register(MiztinkerKey.KeyBinding.KEY);
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(MiztinkerTools.moms_knife.get(), new MomsKnifeChargeDecorator());
    }

    @SubscribeEvent public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> TinkerWatchRenderer.clearCache());
        event.registerReloadListener((ResourceManagerReloadListener) manager -> TinkerGunMountRenderer.clearCache());
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        if (TconGunCompat.isLoaded()) {
            for (int part = 0; part < 3; part++) event.register(TinkerGunMountRenderer.modelId(part));
        }
    }
}

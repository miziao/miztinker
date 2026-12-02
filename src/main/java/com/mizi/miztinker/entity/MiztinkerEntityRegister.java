package com.mizi.miztinker.entity;


import com.mizi.miztinker.entity.ScabbardEntity.ScabbardEntity;
import com.mizi.miztinker.entity.ScabbardEntity.UltimateSlashEntity;
import com.mizi.miztinker.entity.boss.entity.MiziAo;
import com.mizi.miztinker.entity.boss.entity.TitanWarden;
import com.mizi.miztinker.tcon_gun.TconGunCompat;
import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import slimeknights.mantle.registration.deferred.EntityTypeDeferredRegister;

import static com.mizi.miztinker.miztinker.MODID;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, modid = MODID)
public class MiztinkerEntityRegister {

    public static final DeferredRegister<EntityType<?>> ENTITY = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final EntityTypeDeferredRegister ENTITIES = new EntityTypeDeferredRegister(MODID);

    public static final RegistryObject<EntityType<TinkerGunMountEntity>> TINKER_GUN_MOUNT = TconGunCompat.isLoaded()
            ? ENTITY.register("tinker_gun_mount", () -> EntityType.Builder.<TinkerGunMountEntity>of(
                    TinkerGunMountEntity::new, MobCategory.MISC).sized(0.9F, 1.0F)
                    .clientTrackingRange(8).updateInterval(1).build("miztinker:tinker_gun_mount"))
            : null;

    public static final RegistryObject<EntityType<UpchuckBlockEntity>> UPCHUCK_BLOCK = ENTITY.register("upchuck_block",
            () -> EntityType.Builder.<UpchuckBlockEntity>of(UpchuckBlockEntity::create, MobCategory.MISC)
                    .sized(1, 1).noSave().noSummon().fireImmune().clientTrackingRange(0)
                    .updateInterval(Integer.MAX_VALUE).build("miztinker:upchuck_block"));

    public static final RegistryObject<EntityType<LaserBeamEntity>> LASER_BEAM = ENTITY.register("laser_beam",
            () -> EntityType.Builder.<LaserBeamEntity>of(LaserBeamEntity::create, MobCategory.MISC)
                    .sized(0.01F, 0.01F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(0).updateInterval(Integer.MAX_VALUE).build("miztinker:laser_beam"));

    public static final RegistryObject<EntityType<SlotMachineGoldEntity>> SLOT_MACHINE_GOLD = ENTITY.register("slot_machine_gold",
            () -> EntityType.Builder.<SlotMachineGoldEntity>of(SlotMachineGoldEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(20).build("miztinker:slot_machine_gold"));



    public static final RegistryObject<EntityType<MiziAo>> MIZI_AO =
            ENTITY.register("mizi_ao",
                    () -> EntityType.Builder.of(
                                    MiziAo::new, MobCategory.MONSTER)
                            .sized(1.2f, 2.55f)
                            .clientTrackingRange(14)
                            .build("miztinker:mizi_ao"));

    public static final RegistryObject<EntityType<TitanWarden>> TITAN_WARDEN =
            ENTITY.register("titan_warden",
                    () -> EntityType.Builder.of(
                                    TitanWarden::new, MobCategory.MONSTER)
                            //.sized(0.9F, 2.9F)
                            .sized(5.4F, 87F)
                            .clientTrackingRange(120)
                            .build("miztinker:titan_warden"));

    public static final RegistryObject<EntityType<ScabbardEntity>> scabbard_entity = registerScabbardEntity("scabbard_entity", MiztinkerEntityRegister.scabbard_entity);
    public static final RegistryObject<EntityType<UltimateSlashEntity>> ultimate_slash = ENTITIES.register("ultimate_slash", () -> EntityType.Builder.<UltimateSlashEntity>of(UltimateSlashEntity::new, MobCategory.MISC).sized(1F, 1F).setTrackingRange(4).setUpdateInterval(1).setCustomClientFactory((spawnEntity, world) -> new UltimateSlashEntity(MiztinkerEntityRegister.ultimate_slash.get(), world)).setShouldReceiveVelocityUpdates(true));
    public static final RegistryObject<EntityType<MomsKnifeEntity>> moms_knife = ENTITIES.register("moms_knife", () -> EntityType.Builder.<MomsKnifeEntity>of(MomsKnifeEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).setTrackingRange(64).setUpdateInterval(1).setCustomClientFactory((spawnEntity, world) -> new MomsKnifeEntity(MiztinkerEntityRegister.moms_knife.get(), world)).setShouldReceiveVelocityUpdates(true));
    public static final RegistryObject<EntityType<SwordRidingEntity>> sword_riding = ENTITIES.register("sword_riding", () -> EntityType.Builder.<SwordRidingEntity>of(SwordRidingEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).setTrackingRange(64).setUpdateInterval(1).setCustomClientFactory((spawnEntity, world) -> new SwordRidingEntity(MiztinkerEntityRegister.sword_riding.get(), world)).setShouldReceiveVelocityUpdates(true));
    public static RegistryObject<EntityType<ScabbardEntity>> registerScabbardEntity(String name, RegistryObject<EntityType<ScabbardEntity>> Type){
        return ENTITIES.register(name, () -> EntityType.Builder.<ScabbardEntity>of(ScabbardEntity::new, MobCategory.MISC).sized(1.25F, 1.25F).setTrackingRange(40).setUpdateInterval(1).setCustomClientFactory((spawnEntity, world) -> new ScabbardEntity(Type.get(), world)).setShouldReceiveVelocityUpdates(true));
    }
    public MiztinkerEntityRegister(IEventBus modBus) {
        ENTITY.register(modBus);
    }
}

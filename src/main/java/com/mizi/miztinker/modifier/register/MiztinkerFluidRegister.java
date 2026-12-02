package com.mizi.miztinker.modifier.register;

import com.mizi.miztinker.miztinker;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;
import slimeknights.mantle.registration.object.FluidObject;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import static slimeknights.tconstruct.fluids.block.BurningLiquidBlock.createBurning;

public class MiztinkerFluidRegister {

    public static final FluidDeferredRegister FLUIDS = new FluidDeferredRegister(miztinker.MODID);
    protected static Map<FluidObject<ForgeFlowingFluid>,Boolean> FLUID_MAP = new HashMap<>();
    public static Set<FluidObject<ForgeFlowingFluid>> getFluids(){
        return FLUID_MAP.keySet();
    }
    public static Map<FluidObject<ForgeFlowingFluid>,Boolean> getFluidMap(){
        return FLUID_MAP;
    }

    /// register FLUIDS<br/>
    /// name 名字<br/>
    /// temp 温度<br/>
    /// lightLevel 光照等级<br/>
    /// burnTime 燃烧时间<br/>
    /// damage 接触伤害<br/>
    /// gas 如果是ture则变成倒过来的桶
    private static FluidObject<ForgeFlowingFluid> registerHotBurning(FluidDeferredRegister register,String name,int temp,int lightLevel,int burnTime,float damage,boolean gas){
        FluidObject<ForgeFlowingFluid> object = register.register(name).type(hot(name,temp,gas)).bucket().block(createBurning(MapColor.COLOR_GRAY,lightLevel,burnTime,damage)).commonTag().flowing();
        FLUID_MAP.put(object,gas);
        return object;
    }
    private static FluidObject<ForgeFlowingFluid> registerFluid(FluidDeferredRegister register, String name, int temp, Function<Supplier<? extends FlowingFluid>, LiquidBlock> blockFunction, boolean gas){
        FluidObject<ForgeFlowingFluid> object = register.register(name).type(hot(name,temp,gas)).bucket().block(blockFunction).commonTag().flowing();
        FLUID_MAP.put(object,gas);
        return object;
    }

    private static FluidObject<ForgeFlowingFluid> registerDrink(String name, MapColor color) {
        FluidType.Properties properties = FluidType.Properties.create()
                .descriptionId("fluid." + miztinker.MODID + "." + name)
                .density(1000).viscosity(1000).temperature(300)
                .motionScale(0.014D).fallDistanceModifier(0F)
                .canSwim(true).canDrown(true).canExtinguish(true)
                .canHydrate(true).supportsBoating(true)
                .pathType(BlockPathTypes.WATER).adjacentPathType(BlockPathTypes.WATER_BORDER)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH);
        FluidObject<ForgeFlowingFluid> object = FLUIDS.register(name).type(properties).bucket()
                .block(color, 0).slopeFindDistance(4).levelDecreasePerBlock(1)
                .tickRate(5).explosionResistance(100).commonTag().flowing();
        FLUID_MAP.put(object, false);
        return object;
    }

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_ABYSS_SILVER = registerHotBurning(FLUIDS,"molten_abyss_silver",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_QIVIUM_NEW = registerHotBurning(FLUIDS,"molten_qivium_new",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_LAVIUM_NEW = registerHotBurning(FLUIDS,"molten_lavium_new",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_BLACK = registerDrink("molten_black", MapColor.COLOR_BLACK);
    public static final FluidObject<ForgeFlowingFluid> MOLTEN_PINK = registerDrink("molten_pink", MapColor.COLOR_PINK);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_RAVENOUS = registerHotBurning(FLUIDS,"molten_ravenous",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_TERRESTRIAL_ARTIFACT = registerHotBurning(FLUIDS,"molten_terrestrial_artifact",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_ULTIMATE = registerHotBurning(FLUIDS,"molten_ultimate",3500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_AETERNALIS_FUEL = registerHotBurning(FLUIDS,"molten_aeternalis_fuel",3500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> RAINBOW_MATERIAL = registerHotBurning(FLUIDS,"molten_rainbow_material",6666,14,32,777f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_PARADOX_MANYULLYN = registerHotBurning(FLUIDS,"molten_paradox_manyullyn",1500,4,18,4f,false);

    public static final FluidObject<ForgeFlowingFluid> MOLTEN_SAKURA_GOLD = registerHotBurning(FLUIDS,"molten_sakura_gold",1500,4,18,4f,false);



    private static FluidType.Properties hot(String name,int Temp,boolean gas) {
        return FluidType.Properties.create().density(gas?-2000:2000).viscosity(10000).temperature(Temp)
                .descriptionId("fluid."+ miztinker.MODID+"."+name)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .motionScale(0.0023333333333333335D)
                .canSwim(false).canDrown(false)
                .pathType(BlockPathTypes.LAVA).adjacentPathType(null);
    }
}

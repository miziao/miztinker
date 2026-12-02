package com.mizi.miztinker.mixins;

import com.mizi.miztinker.recipes.RainbowSmelteryConversion;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.tank.SmelteryTank;

import java.util.HashSet;
import java.util.Set;

@Mixin(value = HeatingStructureBlockEntity.class, remap = false)
public abstract class SmelteryRainbowMixin {

    @Inject(method = "notifyFluidsChanged", at = @At("TAIL"))
    private void mizi$onFluidsUpdated(CallbackInfo ci) {
        HeatingStructureBlockEntity structure =
                (HeatingStructureBlockEntity) (Object) this;

        if (!(structure instanceof SmelteryBlockEntity)) {
            return;
        }

        if (structure.getLevel() == null || structure.getLevel().isClientSide) {
            return;
        }

        SmelteryTank<?> tank = structure.getTank();
        int tankCount = tank.getTanks();

        if (tankCount < RainbowSmelteryConversion.REQUIRED_FLUID_TYPES) {
            return;
        }

        Set<Fluid> uniqueFluids = new HashSet<>();

        for (int i = 0; i < tankCount; i++) {
            FluidStack stack = tank.getFluidInTank(i);

            if (!stack.isEmpty()) {
                uniqueFluids.add(stack.getFluid());
            }
        }

        if (uniqueFluids.size() >= RainbowSmelteryConversion.REQUIRED_FLUID_TYPES) {
            mizi$executeConversion(structure, tank);
        }
    }

    @Unique
    private void mizi$executeConversion(
            HeatingStructureBlockEntity structure,
            SmelteryTank<?> tank
    ) {
        for (int i = tank.getTanks() - 1; i >= 0; i--) {
            FluidStack current = tank.getFluidInTank(i);

            if (!current.isEmpty()) {
                tank.drain(
                        current.copy(),
                        IFluidHandler.FluidAction.EXECUTE
                );
            }
        }

        FluidStack rainbow = RainbowSmelteryConversion.INSTANCE.getOutput();

        tank.fill(rainbow, IFluidHandler.FluidAction.EXECUTE);
        structure.setChanged();
    }
}

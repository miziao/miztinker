package com.mizi.miztinker.recipes;

import com.mizi.miztinker.modifier.register.MiztinkerFluidRegister;
import net.minecraftforge.fluids.FluidStack;


public final class RainbowSmelteryConversion {
    public static final int REQUIRED_FLUID_TYPES = 20;
    public static final int OUTPUT_AMOUNT = 900;
    public static final RainbowSmelteryConversion INSTANCE = new RainbowSmelteryConversion();

    private RainbowSmelteryConversion() {
    }

    public FluidStack getOutput() {
        return new FluidStack(MiztinkerFluidRegister.RAINBOW_MATERIAL.get(), OUTPUT_AMOUNT);
    }
}

package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.modifier.hook.FlightModifierHook;
import com.mizi.miztinker.modifier.hook.MiztinkerHooks;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;

public class Fly extends NoLevelsModifier {
    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(FlightModifierHook.ARMOR, MiztinkerHooks.FLIGHT);
    }
}

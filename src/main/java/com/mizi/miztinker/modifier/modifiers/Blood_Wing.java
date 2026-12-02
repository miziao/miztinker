package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.modifier.hook.FlightModifierHook;
import com.mizi.miztinker.modifier.hook.MiztinkerHooks;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;

public class Blood_Wing extends NoLevelsModifier {
    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(FlightModifierHook.armorWhen(player ->
                VampirePlayer.getOpt(player).map(vampire -> vampire.getLevel() >= 4).orElse(false)),
                MiztinkerHooks.FLIGHT);
    }
}

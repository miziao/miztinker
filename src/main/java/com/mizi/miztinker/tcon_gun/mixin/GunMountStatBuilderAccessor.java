package com.mizi.miztinker.tcon_gun.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import java.util.Map;

@Mixin(value = ModifierStatsBuilder.class, remap = false)
public interface GunMountStatBuilderAccessor {
    @Accessor("map") Map<IToolStat<?>, Object> gunMount$getBuilders();
}

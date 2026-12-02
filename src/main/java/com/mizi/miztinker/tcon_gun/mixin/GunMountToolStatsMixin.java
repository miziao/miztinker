package com.mizi.miztinker.tcon_gun.mixin;

import com.mizi.miztinker.tcon_gun.GunMountStats;
import com.mizi.miztinker.tcon_gun.tool.TinkerGunMountItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import slimeknights.tconstruct.library.tools.nbt.StatsNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

@Mixin(value = ToolStack.class, remap = false)
public abstract class GunMountToolStatsMixin {
    @Redirect(method = "rebuildStats", at = @At(value = "INVOKE", target =
        "Lslimeknights/tconstruct/library/tools/stat/ModifierStatsBuilder;build()Lslimeknights/tconstruct/library/tools/nbt/StatsNBT;", remap = false), remap = false)
    private StatsNBT gunMount$fullSignedPartValues(ModifierStatsBuilder builder) {
        if (((ToolStack)(Object)this).getItem() instanceof TinkerGunMountItem) {
            return GunMountStats.buildSupportStats(builder, ((GunMountStatBuilderAccessor)builder).gunMount$getBuilders());
        }
        return builder.build();
    }
}

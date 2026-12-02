package com.mizi.miztinker.item.tool.until;

import net.minecraft.sounds.SoundEvents;
import slimeknights.tconstruct.library.tools.definition.ModifiableArmorMaterial;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;

import static com.mizi.miztinker.miztinker.getResource;

public class ToolDefinitions {
    public static final ToolDefinition LOLLIPOP_TD = ToolDefinition.create(MiztinkerTools.lollipop);
    public static final ToolDefinition TINKER_LOLI_PICKAXE_TD = ToolDefinition.create(MiztinkerTools.tinker_loli_pickaxe);
    public static final ToolDefinition OLD_SWORD_TD = ToolDefinition.create(MiztinkerTools.old_sword);
    public static final ToolDefinition MOMS_KNIFE_TD = ToolDefinition.create(MiztinkerTools.moms_knife);
    public static final ToolDefinition TINKER_WATCH = ToolDefinition.create(MiztinkerTools.tinker_watch);
    public static final ToolDefinition TINKER_GUN_MOUNT = MiztinkerTools.tinker_gun_mount != null
            ? ToolDefinition.create(MiztinkerTools.tinker_gun_mount) : null;

    public static final ToolDefinition BROOM_TD = ToolDefinition.create(MiztinkerTools.broom);

    public static final ToolDefinition MIRASAMA = ToolDefinition.create(MiztinkerTools.murasama);



}

package com.mizi.miztinker.modifier.modifiers.base;

import com.mizi.miztinker.client.ToolMusicPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.interaction.SlotStackModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.function.Supplier;

public class BaseToolMusic extends NoLevelsModifier implements SlotStackModifierHook {
    private final Supplier<SoundEvent> sound;

    public BaseToolMusic(Supplier<SoundEvent> sound) {
        this.sound = sound;
    }

    public SoundEvent getSound() {
        return sound.get();
    }

    @Override
    public boolean overrideOtherStackedOnMe(IToolStackView tool, ModifierEntry entry, ItemStack held, Slot slot, Player player, SlotAccess access) {
        if (player.level().isClientSide) {
            for (ModifierEntry installed : tool.getModifiers()) {
                if (installed.getModifier() instanceof BaseToolMusic) {
                    if (!installed.getId().equals(entry.getId())) return false;
                    break;
                }
            }
            SoundEvent music = getSound();
            if (music != null) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ToolMusicPlayer.toggle(music, slot.index, entry.getId()));
            }
        }
        return false;
    }

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.SLOT_STACK);
    }
}

package com.mizi.miztinker.modifier.modifiers;

import com.mizi.miztinker.client.enchantment.EnchantmentBookClient;
import com.mizi.miztinker.util.NbtEnchantments;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.SlotStackModifierHook;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** Books only change real vanilla enchantments; normal gameplay invokes the enchantments themselves. */
public class Extraterrestrial_Forces_Botania extends NoLevelsModifier implements InventoryTickModifierHook, SlotStackModifierHook {
    public static final ModifierId ID = new ModifierId("miztinker", "extraterrestrial_forces_botania");
    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.INVENTORY_TICK, ModifierHooks.SLOT_STACK);
    }

    @Override
    public boolean overrideOtherStackedOnMe(IToolStackView tool, ModifierEntry entry, ItemStack held,
                                           Slot slot, Player player, SlotAccess access) {
        if (!(tool instanceof ToolStack) || !held.is(Items.ENCHANTED_BOOK) && !held.is(Items.BOOK)) return false;
        ItemStack stack = slot.getItem();
        if (player.level().isClientSide) {
            boolean handled = held.is(Items.ENCHANTED_BOOK) ? !EnchantedBookItem.getEnchantments(held).isEmpty()
                    : !NbtEnchantments.preview(stack, tool.getPersistentData()).isEmpty();
            if (handled) DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> EnchantmentBookClient.request(stack, tool.getPersistentData(), held, slot));
            return handled;
        }
        NbtEnchantments.migrate(stack, tool.getPersistentData());
        if (held.is(Items.ENCHANTED_BOOK)) {
            if (!NbtEnchantments.addFromBook(stack, held)) return false;
            for (var enchantment : EnchantmentHelper.getEnchantments(held).keySet()) {
                player.displayClientMessage(Component.translatable("message.miztinker.enchant_injected",
                        enchantment.getFullname(EnchantmentHelper.getTagEnchantmentLevel(enchantment, stack))), true);
            }
            if (!player.getAbilities().instabuild) replaceOne(player, held, access, new ItemStack(Items.BOOK));
        } else {
            ItemStack book = NbtEnchantments.extract(stack);
            if (book.isEmpty()) return false;
            if (player.getAbilities().instabuild) give(player, book);
            else replaceOne(player, held, access, book);
            player.displayClientMessage(Component.translatable("message.miztinker.enchant_extracted"), true);
        }
        slot.setChanged();
        return true;
    }

    private static void replaceOne(Player player, ItemStack held, SlotAccess access, ItemStack result) {
        held.shrink(1);
        if (held.isEmpty()) access.set(result);
        else give(player, result);
    }

    private static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry entry, Level world, LivingEntity holder,
                                int itemSlot, boolean selected, boolean correctSlot, ItemStack stack) {
        if (!world.isClientSide) NbtEnchantments.migrate(stack, tool.getPersistentData());
    }
}

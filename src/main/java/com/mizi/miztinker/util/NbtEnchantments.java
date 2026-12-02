package com.mizi.miztinker.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

/** Real enchantments live only in vanilla NBT; TConstruct's virtual modifier enchantments stay separate. */
public final class NbtEnchantments {
    public static final ResourceLocation LEGACY_STORAGE = ResourceLocation.fromNamespaceAndPath("miztinker", "extra_enchant_data");
    private static final String ENCHANTMENTS = "Enchantments";
    private NbtEnchantments() {}

    /** A read-only view also works before the first server inventory tick migrates an old tool. */
    public static ListTag preview(ItemStack stack, ModDataNBT persistent) {
        ListTag result = stack.getEnchantmentTags().copy();
        if (persistent.contains(LEGACY_STORAGE, Tag.TAG_COMPOUND)) {
            CompoundTag legacy = persistent.getCompound(LEGACY_STORAGE);
            ListTag entries = new ListTag();
            for (String key : legacy.getAllKeys()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", key);
                entry.putInt("lvl", legacy.getInt(key));
                entries.add(entry);
            }
            result = merge(result, entries, false);
        }
        return result;
    }

    /** The old private map was a mirror, so migration takes the greater level instead of adding it twice. */
    public static boolean migrate(ItemStack stack, ModDataNBT persistent) {
        if (stack.isEmpty() || !persistent.contains(LEGACY_STORAGE, Tag.TAG_COMPOUND)) return false;
        write(stack, preview(stack, persistent));
        persistent.remove(LEGACY_STORAGE);
        return true;
    }

    public static boolean addFromBook(ItemStack stack, ItemStack book) {
        ListTag source = EnchantedBookItem.getEnchantments(book);
        boolean valid = false;
        for (int i = 0; i < source.size(); i++) {
            CompoundTag entry = source.getCompound(i);
            if (ResourceLocation.tryParse(entry.getString("id")) != null && entry.getInt("lvl") > 0) {
                valid = true;
                break;
            }
        }
        if (!valid || stack.isEmpty()) return false;
        write(stack, merge(stack.getEnchantmentTags(), source, true));
        return true;
    }

    /** Copy raw entries, including currently unloaded mod IDs and their extra data, into a normal enchanted book. */
    public static ItemStack extract(ItemStack stack) {
        ListTag entries = stack.getEnchantmentTags().copy();
        if (entries.isEmpty()) return ItemStack.EMPTY;
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.getOrCreateTag().put("StoredEnchantments", entries);
        stack.getOrCreateTag().remove(ENCHANTMENTS);
        return book;
    }

    private static ListTag merge(ListTag existing, ListTag incoming, boolean add) {
        ListTag result = existing.copy();
        for (int i = 0; i < incoming.size(); i++) {
            CompoundTag addition = incoming.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(addition.getString("id"));
            int amount = Math.min(255, Math.max(0, addition.getInt("lvl")));
            if (id == null || amount == 0) continue;
            CompoundTag target = null;
            for (int j = 0; j < result.size(); j++) {
                CompoundTag entry = result.getCompound(j);
                if (id.equals(ResourceLocation.tryParse(entry.getString("id")))) {
                    target = entry;
                    break;
                }
            }
            if (target == null) {
                target = addition.copy();
                target.putString("id", id.toString());
                target.putShort("lvl", (short) amount);
                result.add(target);
            } else {
                int previous = Math.max(0, target.getInt("lvl"));
                // Do not lower externally supplied over-level enchantments when importing a book.
                int level = add ? (int) Math.max(previous, Math.min(255L, (long) previous + amount)) : Math.max(previous, amount);
                if (level > previous) target.putShort("lvl", (short) level);
            }
        }
        return result;
    }

    private static void write(ItemStack stack, ListTag entries) {
        if (entries.isEmpty()) stack.getOrCreateTag().remove(ENCHANTMENTS);
        else stack.getOrCreateTag().put(ENCHANTMENTS, entries);
    }
}

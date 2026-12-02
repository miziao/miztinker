package com.mizi.miztinker.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Keeps the item type in vanilla metadata, and its full count in an integer. */
public class SlotMachineGoldEntity extends ItemEntity {
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(SlotMachineGoldEntity.class, EntityDataSerializers.INT);
    private ItemStack stack = ItemStack.EMPTY;

    public SlotMachineGoldEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COUNT, 0);
    }

    @Override
    public ItemStack getItem() { return stack == null ? super.getItem() : stack; }

    @Override
    public void setItem(ItemStack item) {
        int count = item.getCount();
        super.setItem(item.isEmpty() ? ItemStack.EMPTY : item.copyWithCount(1));
        entityData.set(COUNT, count);
        stack = item;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        stack = super.getItem().copyWithCount(entityData.get(COUNT));
        stack.setEntityRepresentation(this);
    }

    @Override
    public void playerTouch(Player player) {
        ItemStack offered = getItem();
        super.playerTouch(player);
        if (!isRemoved()) setItem(offered);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved() && entityData.get(COUNT) != getItem().getCount()) setItem(getItem());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GoldCount", getItem().getCount());
        // ItemStack's vanilla Count tag is only a byte.
        if (!super.getItem().isEmpty()) tag.put("Item", super.getItem().save(new CompoundTag()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GoldCount", Tag.TAG_INT)) setItem(getItem().copyWithCount(Math.max(0, tag.getInt("GoldCount"))));
    }
}

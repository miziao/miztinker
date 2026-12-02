package com.mizi.miztinker.util;

import com.mizi.miztinker.entity.MiztinkerEntityRegister;
import com.mizi.miztinker.entity.SlotMachineGoldEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayDeque;

/** Large gold rewards are persisted and emitted in bounded batches instead of freezing a tick. */
@Mod.EventBusSubscriber(modid = "miztinker")
public final class SlotMachineGoldDrops extends SavedData {
    private static final String DATA_NAME = "miztinker_slot_machine_gold";
    private static final int DROPS_PER_TICK = 64;
    private static final BigInteger STACK_SIZE = BigInteger.valueOf(Integer.MAX_VALUE);
    private final ArrayDeque<Pending> pending = new ArrayDeque<>();

    public record Reward(BigInteger blocks, int ingots) { }
    private record Pending(Vec3 position, boolean block, BigInteger amount) { }

    public static Reward reward(float maximumHealth) {
        if (!(maximumHealth > 0) || !Float.isFinite(maximumHealth)) return new Reward(BigInteger.ZERO, 0);
        BigInteger[] parts = new BigDecimal((double) maximumHealth).toBigInteger().divideAndRemainder(BigInteger.TEN);
        return new Reward(parts[0], parts[1].intValue());
    }

    static ItemStack stack(boolean block, BigInteger amount) {
        return new ItemStack(block ? Items.GOLD_BLOCK : Items.GOLD_INGOT, amount.min(STACK_SIZE).intValue());
    }

    private static SlotMachineGoldDrops get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SlotMachineGoldDrops::load, SlotMachineGoldDrops::new, DATA_NAME);
    }

    public static void enqueue(ServerLevel level, Vec3 position, float maximumHealth) {
        SlotMachineGoldDrops data = get(level);
        Reward reward = reward(maximumHealth);
        data.add(position, true, reward.blocks());
        data.add(position, false, BigInteger.valueOf(reward.ingots()));
    }

    void add(Vec3 position, boolean block, BigInteger amount) {
        if (amount.signum() > 0) {
            pending.add(new Pending(position, block, amount));
            setDirty();
        }
    }

    public static SlotMachineGoldDrops load(CompoundTag tag) {
        SlotMachineGoldDrops data = new SlotMachineGoldDrops();
        ListTag entries = tag.getList("Rewards", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            try {
                Vec3 position = new Vec3(entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z"));
                if (Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z)) {
                    data.add(position, entry.getBoolean("Block"), new BigInteger(entry.getString("Amount")));
                }
            } catch (NumberFormatException ignored) { }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        for (Pending reward : pending) {
            CompoundTag entry = new CompoundTag();
            entry.putDouble("X", reward.position().x);
            entry.putDouble("Y", reward.position().y);
            entry.putDouble("Z", reward.position().z);
            entry.putBoolean("Block", reward.block());
            entry.putString("Amount", reward.amount().toString());
            entries.add(entry);
        }
        tag.put("Rewards", entries);
        return tag;
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        SlotMachineGoldDrops data = get(level);
        for (int remaining = Math.min(DROPS_PER_TICK, data.pending.size()); remaining > 0; remaining--) {
            Pending reward = data.pending.removeFirst();
            if (!level.hasChunkAt(BlockPos.containing(reward.position()))) {
                data.pending.addLast(reward);
                continue;
            }
            SlotMachineGoldEntity item = new SlotMachineGoldEntity(MiztinkerEntityRegister.SLOT_MACHINE_GOLD.get(), level);
            Vec3 pos = reward.position();
            item.setPos(pos.x, pos.y + 0.5, pos.z);
            ItemStack stack = stack(reward.block(), reward.amount());
            int count = stack.getCount();
            item.setItem(stack);
            item.setDefaultPickUpDelay();
            BigInteger amount = reward.amount();
            if (level.addFreshEntity(item)) {
                amount = amount.subtract(BigInteger.valueOf(count));
                data.setDirty();
            }
            if (amount.signum() > 0) data.pending.addLast(new Pending(reward.position(), reward.block(), amount));
        }
    }
}

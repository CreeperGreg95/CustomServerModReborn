package com.creepergreg.mmcustomservermod.logic;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EmeraldRefundData extends WorldSavedData {
    private static final String DATA_NAME = "minecraftmodde_emerald_refunds";
    private final Map<UUID, Integer> pendingRefunds = new HashMap<>();

    public EmeraldRefundData() {
        super(DATA_NAME);
    }

    public static EmeraldRefundData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(EmeraldRefundData::new, DATA_NAME);
    }

    public synchronized void addPendingRefund(UUID playerId, int amount) {
        if (playerId == null || amount <= 0) return;
        pendingRefunds.merge(playerId, amount, Integer::sum);
        setDirty();
    }

    public synchronized int takePendingRefund(UUID playerId) {
        if (playerId == null) return 0;
        Integer amount = pendingRefunds.remove(playerId);
        if (amount != null && amount > 0) {
            setDirty();
            return amount;
        }
        return 0;
    }

    @Override
    public synchronized void load(CompoundNBT nbt) {
        pendingRefunds.clear();
        ListNBT list = nbt.getList("refunds", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            try {
                UUID id = UUID.fromString(entry.getString("uuid"));
                int amount = entry.getInt("amount");
                if (amount > 0) {
                    pendingRefunds.put(id, amount);
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public synchronized CompoundNBT save(CompoundNBT compound) {
        ListNBT list = new ListNBT();
        for (Map.Entry<UUID, Integer> e : pendingRefunds.entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) continue;
            CompoundNBT entry = new CompoundNBT();
            entry.putString("uuid", e.getKey().toString());
            entry.putInt("amount", e.getValue());
            list.add(entry);
        }
        compound.put("refunds", list);
        return compound;
    }
}
package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.OpenBankScreenPacket;
import com.google.gson.JsonObject;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class EmeraldWalletManager {
    public static final int MAX_DEPOSIT = 64 * 37;
    private static final Set<UUID> IN_FLIGHT_OPS = ConcurrentHashMap.newKeySet();

    private EmeraldWalletManager() {}

    private static boolean rejectSingleplayerBankUse(ServerPlayerEntity player) {
        if (player == null) return true;
        MinecraftServer server = player.getServer();
        if (server != null && server.isSingleplayer()) {
            player.sendMessage(new StringTextComponent(
                    "§c[MMS] La banque est désactivée en solo pour éviter la duplication d'émeraudes."),
                    player.getUUID());
            return true;
        }
        return false;
    }

    public static void refundOfflineIfAny(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        int refund = EmeraldRefundData.get(server).takePendingRefund(player.getUUID());
        if (refund > 0) {
            giveEmeraldsOrDrop(player, refund);
            player.sendMessage(new StringTextComponent(
                    "§e[MMS] Restitution automatique de §a" + refund + " §eémeraude(s) suite à une opération interrompue."
            ), player.getUUID());
        }
    }

    public static void openOrRefreshBank(ServerPlayerEntity player, String feedbackMessage, boolean feedbackSuccess) {
        if (rejectSingleplayerBankUse(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID playerUuid = player.getUUID();
        String playerName = player.getGameProfile().getName();

        CompletableFuture.supplyAsync(() -> MmsHttpClient.get("bank_status", Collections.singletonMap("player", playerName)))
                .whenComplete((res, throwable) -> server.execute(() -> {
                    ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
                    if (online == null) return;

                    int mcEmeralds = countEmeralds(online);
                    int mcFreeSpace = countFreeEmeraldSpace(online);

                    if (throwable == null && res != null && res.isSuccess()) {
                        long webEmeralds = res.getLong("emeralds", 0L);
                        long pending = res.getLong("pending_emeralds", 0L);
                        boolean autoClaim = res.getBoolean("auto_claim_emeralds", true);
                        long deposited = res.getLong("emeralds_deposited", 0L);
                        long withdrawn = res.getLong("emeralds_withdrawn", 0L);

                        ModNetwork.CHANNEL.send(
                                PacketDistributor.PLAYER.with(() -> online),
                                new OpenBankScreenPacket(
                                        webEmeralds, pending, mcEmeralds, mcFreeSpace,
                                        autoClaim, deposited, withdrawn,
                                        feedbackMessage, feedbackSuccess
                                )
                        );
                    } else {
                        String reason = (res != null && !res.getErrorMessage().isEmpty())
                                ? res.getErrorMessage()
                                : "Impossible de joindre la banque web.";
                        online.sendMessage(new StringTextComponent("§c[MMS] " + reason), playerUuid);
                    }
                }));
    }

    public static void depositEmeralds(ServerPlayerEntity player, int amount) {
        depositEmeralds(player, amount, false);
    }

    public static void depositEmeralds(ServerPlayerEntity player, int requestedAmount, boolean notifyBankGui) {
        if (rejectSingleplayerBankUse(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        int available = countEmeralds(player);
        int amount = (requestedAmount == -1) ? Math.min(available, MAX_DEPOSIT) : requestedAmount;

        if (amount < 1 || amount > MAX_DEPOSIT) {
            String msg = "Quantité invalide : doit être comprise entre 1 et " + MAX_DEPOSIT + " émeraudes.";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), player.getUUID());
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        UUID playerUuid = player.getUUID();
        if (!IN_FLIGHT_OPS.add(playerUuid)) {
            String msg = "Une transaction d'émeraudes est déjà en cours, patientez un instant.";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        if (available < amount) {
            IN_FLIGHT_OPS.remove(playerUuid);
            String msg = "Émeraudes insuffisantes : vous en avez " + available + " dans votre inventaire (demandé : " + amount + ").";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        List<ItemStack> removedStacks = removeEmeralds(player, amount);
        if (removedStacks == null) {
            IN_FLIGHT_OPS.remove(playerUuid);
            String msg = "Impossible de retirer les émeraudes de l'inventaire.";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        String playerName = player.getGameProfile().getName();
        String requestId = UUID.randomUUID().toString().replace("-", "");

        JsonObject body = new JsonObject();
        body.addProperty("player", playerName);
        body.addProperty("amount", amount);
        body.addProperty("request_id", requestId);

        CompletableFuture.supplyAsync(() -> MmsHttpClient.post("deposit_emeralds", body))
                .whenComplete((res, throwable) -> server.execute(() -> {
                    try {
                        ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
                        if (throwable == null && res != null && res.isSuccess()) {
                            long newBalance = res.getLong("new_emeralds_balance", -1L);
                            if (online != null) {
                                online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.9f, 1.15f);
                                String balancePart = newBalance >= 0
                                        ? " (Nouveau solde : " + newBalance + " ◈)"
                                        : "";
                                String chatBalancePart = newBalance >= 0
                                        ? " (Nouveau solde : §e" + newBalance + " ◈§a)"
                                        : "";
                                online.sendMessage(new StringTextComponent(
                                        "§a✔ +" + amount + " émeraudes déposées sur votre portefeuille web" + chatBalancePart
                                ), playerUuid);
                                if (notifyBankGui) {
                                    openOrRefreshBank(online, "✔ +" + amount + " émeraudes déposées" + balancePart, true);
                                }
                            }
                        } else {
                            String reason = (res != null && !res.getErrorMessage().isEmpty())
                                    ? res.getErrorMessage()
                                    : (throwable != null ? throwable.getMessage() : "Erreur réseau");
                            if (online != null) {
                                giveStacksOrDrop(online, removedStacks);
                                online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                        SoundEvents.VILLAGER_NO, SoundCategory.PLAYERS, 1.0f, 1.0f);
                                online.sendMessage(new StringTextComponent(
                                        "§c✖ Dépôt refusé (" + reason + "). Vos §e" + amount + " §cémeraudes ont été rendues."
                                ), playerUuid);
                                if (notifyBankGui) {
                                    openOrRefreshBank(online, "✖ Dépôt refusé : " + reason, false);
                                }
                            } else {
                                EmeraldRefundData.get(server).addPendingRefund(playerUuid, amount);
                            }
                        }
                    } finally {
                        IN_FLIGHT_OPS.remove(playerUuid);
                    }
                }));
    }

    public static void withdrawEmeralds(ServerPlayerEntity player, int amount) {
        withdrawEmeralds(player, amount, false);
    }

    public static void withdrawEmeralds(ServerPlayerEntity player, int amount, boolean notifyBankGui) {
        if (rejectSingleplayerBankUse(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        if (amount < 1 || amount > MAX_DEPOSIT) {
            String msg = "Quantité invalide : doit être comprise entre 1 et " + MAX_DEPOSIT + " émeraudes.";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), player.getUUID());
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        UUID playerUuid = player.getUUID();
        if (!IN_FLIGHT_OPS.add(playerUuid)) {
            String msg = "Une transaction d'émeraudes est déjà en cours, patientez un instant.";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        int freeSpace = countFreeEmeraldSpace(player);
        if (freeSpace < amount) {
            IN_FLIGHT_OPS.remove(playerUuid);
            String msg = "Inventaire trop plein : place libre pour " + freeSpace + " émeraude(s) (demandé : " + amount + ").";
            player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
            if (notifyBankGui) openOrRefreshBank(player, msg, false);
            return;
        }

        String playerName = player.getGameProfile().getName();
        String requestId = UUID.randomUUID().toString().replace("-", "");

        JsonObject body = new JsonObject();
        body.addProperty("player", playerName);
        body.addProperty("amount", amount);
        body.addProperty("request_id", requestId);

        CompletableFuture.supplyAsync(() -> MmsHttpClient.post("withdraw_emeralds", body))
                .whenComplete((res, throwable) -> server.execute(() -> {
                    try {
                        ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
                        if (throwable == null && res != null && res.isSuccess()) {
                            int withdrawn = res.getInt("withdrawn", amount);
                            long newBalance = res.getLong("new_emeralds_balance", -1L);
                            if (online != null) {
                                giveEmeraldsOrDrop(online, withdrawn);
                                online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                        SoundEvents.PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8f, 1.15f);
                                String balMsg = newBalance >= 0 ? " (Solde web : " + newBalance + " ◈)" : "";
                                String chatBalMsg = newBalance >= 0 ? " (Solde web : §e" + newBalance + " ◈§a)" : "";
                                online.sendMessage(new StringTextComponent(
                                        "§a✔ +" + withdrawn + " émeraudes récupérées dans votre inventaire" + chatBalMsg
                                ), playerUuid);
                                if (notifyBankGui) {
                                    openOrRefreshBank(online, "✔ +" + withdrawn + " émeraudes récupérées" + balMsg, true);
                                }
                            } else {
                                EmeraldRefundData.get(server).addPendingRefund(playerUuid, withdrawn);
                            }
                        } else {
                            String reason = (res != null && !res.getErrorMessage().isEmpty())
                                    ? res.getErrorMessage()
                                    : (throwable != null ? throwable.getMessage() : "Erreur réseau");
                            if (online != null) {
                                online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                        SoundEvents.VILLAGER_NO, SoundCategory.PLAYERS, 1.0f, 1.0f);
                                online.sendMessage(new StringTextComponent("§c✖ Retrait refusé : " + reason), playerUuid);
                                if (notifyBankGui) {
                                    openOrRefreshBank(online, "✖ Retrait refusé : " + reason, false);
                                }
                            }
                        }
                    } finally {
                        IN_FLIGHT_OPS.remove(playerUuid);
                    }
                }));
    }

    public static void checkPendingEmeralds(ServerPlayerEntity player, boolean manual) {
        checkPendingEmeralds(player, manual, false);
    }

    public static void checkPendingEmeralds(ServerPlayerEntity player, boolean manual, boolean notifyBankGui) {
        if (manual && rejectSingleplayerBankUse(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID playerUuid = player.getUUID();
        if (!IN_FLIGHT_OPS.add(playerUuid)) {
            if (manual) {
                String msg = "Une transaction d'émeraudes est déjà en cours, patientez un instant.";
                player.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
                if (notifyBankGui) openOrRefreshBank(player, msg, false);
            }
            return;
        }

        String playerName = player.getGameProfile().getName();
        String requestId = UUID.randomUUID().toString().replace("-", "");

        JsonObject body = new JsonObject();
        body.addProperty("player", playerName);
        body.addProperty("request_id", requestId);
        body.addProperty("manual", manual ? "1" : "0");

        CompletableFuture.supplyAsync(() -> MmsHttpClient.post("claim_emeralds", body))
                .whenComplete((res, throwable) -> server.execute(() -> {
                    try {
                        ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
                        if (throwable != null || res == null || !res.isSuccess()) {
                            if (online != null && manual) {
                                String reason = (res != null && !res.getErrorMessage().isEmpty())
                                        ? res.getErrorMessage()
                                        : "Erreur de connexion au site.";
                                online.sendMessage(new StringTextComponent("§c[MMS] " + reason), playerUuid);
                                if (notifyBankGui) openOrRefreshBank(online, reason, false);
                            }
                            return;
                        }

                        int emeraldsToGive = res.getInt("emeralds_to_give", 0);
                        boolean skippedAuto = res.getBoolean("skipped_auto_claim", false);

                        if (emeraldsToGive > 0) {
                            if (online != null) {
                                giveEmeraldsOrDrop(online, emeraldsToGive);
                                online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                        SoundEvents.PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                                online.sendMessage(new StringTextComponent(
                                        "§a§l[MMS] §e+" + emeraldsToGive + " Émeraude(s) §arécupérées depuis votre portefeuille web !"
                                ), playerUuid);
                                if (notifyBankGui) {
                                    openOrRefreshBank(online, "✔ +" + emeraldsToGive + " émeraude(s) en attente récupérées !", true);
                                }
                            } else {
                                EmeraldRefundData.get(server).addPendingRefund(playerUuid, emeraldsToGive);
                            }
                        } else if (online != null && manual) {
                            String msg = skippedAuto
                                    ? "Retrait automatique désactivé sur le site."
                                    : "Aucune émeraude en attente de livraison.";
                            online.sendMessage(new StringTextComponent("§e[MMS] " + msg), playerUuid);
                            if (notifyBankGui) openOrRefreshBank(online, msg, false);
                        }
                    } finally {
                        IN_FLIGHT_OPS.remove(playerUuid);
                    }
                }));
    }

    private static int countEmeralds(ServerPlayerEntity player) {
        PlayerInventory inv = player.inventory;
        int total = 0;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (!s.isEmpty() && s.getItem() == Items.EMERALD) {
                total += s.getCount();
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            ItemStack s = inv.offhand.get(i);
            if (!s.isEmpty() && s.getItem() == Items.EMERALD) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static int countFreeEmeraldSpace(ServerPlayerEntity player) {
        PlayerInventory inv = player.inventory;
        int space = 0;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (s.isEmpty()) {
                space += 64;
            } else if (s.getItem() == Items.EMERALD && s.getCount() < s.getMaxStackSize()) {
                space += (s.getMaxStackSize() - s.getCount());
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            ItemStack s = inv.offhand.get(i);
            if (!s.isEmpty() && s.getItem() == Items.EMERALD && s.getCount() < s.getMaxStackSize()) {
                space += (s.getMaxStackSize() - s.getCount());
            }
        }
        return space;
    }

    private static List<ItemStack> removeEmeralds(ServerPlayerEntity player, int amount) {
        PlayerInventory inv = player.inventory;
        int remaining = amount;
        List<ItemStack> removed = new ArrayList<>();

        for (int i = 0; i < inv.items.size() && remaining > 0; i++) {
            ItemStack s = inv.items.get(i);
            if (!s.isEmpty() && s.getItem() == Items.EMERALD) {
                int take = Math.min(remaining, s.getCount());
                ItemStack copy = s.copy();
                copy.setCount(take);
                removed.add(copy);
                s.shrink(take);
                remaining -= take;
            }
        }
        for (int i = 0; i < inv.offhand.size() && remaining > 0; i++) {
            ItemStack s = inv.offhand.get(i);
            if (!s.isEmpty() && s.getItem() == Items.EMERALD) {
                int take = Math.min(remaining, s.getCount());
                ItemStack copy = s.copy();
                copy.setCount(take);
                removed.add(copy);
                s.shrink(take);
                remaining -= take;
            }
        }

        if (remaining > 0) {
            giveStacksOrDrop(player, removed);
            return null;
        }

        inv.setChanged();
        player.containerMenu.broadcastChanges();
        return removed;
    }

    private static void giveStacksOrDrop(ServerPlayerEntity player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) continue;
            ItemStack toGive = stack.copy();
            if (!player.inventory.add(toGive) && !toGive.isEmpty()) {
                player.drop(toGive, false);
            }
        }
        player.inventory.setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static void giveEmeraldsOrDrop(ServerPlayerEntity player, int totalAmount) {
        int remaining = totalAmount;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            ItemStack stack = new ItemStack(Items.EMERALD, stackSize);
            if (!player.inventory.add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
            remaining -= stackSize;
        }
        player.inventory.setChanged();
        player.containerMenu.broadcastChanges();
    }
}
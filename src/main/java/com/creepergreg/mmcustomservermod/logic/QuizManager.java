package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.OpenQuizScreenPacket;
import com.google.gson.JsonObject;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class QuizManager {

    public static void requestQuiz(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID playerUuid = player.getUUID();
        String playerName = player.getGameProfile().getName();

        CompletableFuture.supplyAsync(() -> {
            Map<String, String> params = new HashMap<>();
            params.put("player", playerName);
            return MmsHttpClient.get("quiz_get", params);
        }).whenComplete((res, throwable) -> server.execute(() -> {
            ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
            if (online == null) return;

            if (throwable != null || res == null || !res.isSuccess()) {
                String msg = (res != null && !res.getErrorMessage().isEmpty())
                        ? res.getErrorMessage()
                        : "Impossible de contacter le serveur de quiz.";
                online.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
                return;
            }

            String status = res.getString("status", "");
            if ("already_played".equals(status)) {
                int balance = res.getInt("emeralds_balance", 0);
                online.sendMessage(new StringTextComponent(
                        "§6[MMS] Tu as déjà fait le quiz aujourd'hui ! Solde web : §a" + balance + " ◈"
                ), playerUuid);
                return;
            }

            if ("ok".equals(status)) {
                int secondsLeft = res.getInt("seconds_left", 10);
                if (secondsLeft <= 0) {
                    online.sendMessage(new StringTextComponent(
                            "§c[MMS] Le chrono de 10 secondes de la question du jour est déjà écoulé."
                    ), playerUuid);
                    return;
                }

                JsonObject json = res.getJson();
                if (json == null || !json.has("options") || !json.get("options").isJsonObject()) {
                    online.sendMessage(new StringTextComponent("§c[MMS] Format de question invalide."), playerUuid);
                    return;
                }

                int qId = res.getInt("question_id", 0);
                String question = res.getString("question", "");
                int reward = res.getInt("reward", 0);
                JsonObject opts = json.getAsJsonObject("options");
                String[] options = new String[]{
                        opts.has("1") ? opts.get("1").getAsString() : "",
                        opts.has("2") ? opts.get("2").getAsString() : "",
                        opts.has("3") ? opts.get("3").getAsString() : "",
                        opts.has("4") ? opts.get("4").getAsString() : ""
                };

                ModNetwork.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> online),
                        new OpenQuizScreenPacket(qId, question, options, reward)
                );
            }
        }));
    }

    public static void submitAnswer(ServerPlayerEntity player, int choice, float duration) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID playerUuid = player.getUUID();
        String playerName = player.getGameProfile().getName();

        JsonObject body = new JsonObject();
        body.addProperty("player", playerName);
        body.addProperty("choice", choice);
        body.addProperty("duration", duration);

        CompletableFuture.supplyAsync(() -> MmsHttpClient.post("quiz_submit", body))
                .whenComplete((res, throwable) -> server.execute(() -> {
                    ServerPlayerEntity online = server.getPlayerList().getPlayer(playerUuid);
                    if (online == null) return;

                    if (throwable != null || res == null || !res.isSuccess()) {
                        String msg = (res != null && !res.getErrorMessage().isEmpty())
                                ? res.getErrorMessage()
                                : "Erreur lors de l'envoi de votre réponse.";
                        online.sendMessage(new StringTextComponent("§c[MMS] " + msg), playerUuid);
                        return;
                    }

                    boolean correct = res.getBoolean("correct", false);
                    if (correct) {
                        int reward = res.getInt("reward", 0);
                        int xp = res.getInt("xp_earned", res.getInt("xp", 0));

                        online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                SoundEvents.PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);

                        String xpPart = xp > 0 ? " & §b+" + xp + " XP" : "";
                        online.sendMessage(new StringTextComponent(
                                "§a§l[MMS] Bonne réponse ! §e+" + reward + " ◈" + xpPart + " §acréditées sur votre portefeuille web !"
                        ), playerUuid);

                        EmeraldWalletManager.checkPendingEmeralds(online, false);
                    } else {
                        boolean timeout = res.getBoolean("timeout", false);
                        String rightAnswer = res.getString("correct_answer", "");

                        online.level.playSound(null, online.getX(), online.getY(), online.getZ(),
                                SoundEvents.VILLAGER_NO, SoundCategory.PLAYERS, 1.0f, 1.0f);

                        String suffix = rightAnswer.isEmpty() ? "" : " §7La bonne réponse était : §f" + rightAnswer;
                        if (timeout) {
                            online.sendMessage(new StringTextComponent("§c§l[MMS] Temps écoulé (10s) !" + suffix), playerUuid);
                        } else {
                            online.sendMessage(new StringTextComponent("§c§l[MMS] Mauvaise réponse !" + suffix), playerUuid);
                        }
                    }
                }));
    }

    public static void checkPendingEmeralds(ServerPlayerEntity player) {
        EmeraldWalletManager.checkPendingEmeralds(player, false);
    }
}
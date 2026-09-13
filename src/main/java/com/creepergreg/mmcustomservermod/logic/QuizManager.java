package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.OpenQuizScreenPacket;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public class QuizManager {

    private static final String API_URL = "https://minecraftmodde.creepergreg951.eu/api.php";

    // Votre clé API réelle copiée depuis votre tableau de bord admin :
    private static final String API_KEY = "675ca511307bf1ecd6df4142308cd3fa7132e6a6";

    public static void requestQuiz(ServerPlayerEntity player) {
        CompletableFuture.runAsync(() -> {
            try {
                String playerName = player.getGameProfile().getName();
                String endpoint = API_URL + "?key=" + API_KEY + "&action=quiz_get&player=" + playerName;

                HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "Minecraft-Forge-Mod/1.16.5");

                int responseCode = conn.getResponseCode();

                // Lire la réponse (qu'elle soit en succès ou en erreur HTTP)
                InputStream stream = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();
                if (stream == null) {
                    player.sendMessage(new StringTextComponent("§c[MMS Erreur] Aucune réponse du serveur (Code " + responseCode + ")"), player.getUUID());
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JsonObject json = new JsonParser().parse(response.toString()).getAsJsonObject();

                // Gestion des erreurs renvoyées par api.php
                if (responseCode != 200 || (json.has("success") && !json.get("success").getAsBoolean())) {
                    String errorMsg = json.has("message") ? json.get("message").getAsString() : "Erreur inconnue";
                    player.sendMessage(new StringTextComponent("§c[MMS] " + errorMsg), player.getUUID());
                    return;
                }

                String status = json.get("status").getAsString();

                if ("already_played".equals(status)) {
                    player.sendMessage(new StringTextComponent("§6[MMS] Tu as déjà fait le quiz aujourd'hui ! Solde : §a" + json.get("emeralds_balance").getAsInt() + " 💎"), player.getUUID());
                } else if ("ok".equals(status)) {
                    int qId = json.get("question_id").getAsInt();
                    String question = json.get("question").getAsString();
                    int reward = json.get("reward").getAsInt();

                    JsonObject opts = json.getAsJsonObject("options");
                    String[] options = new String[]{
                            opts.get("1").getAsString(),
                            opts.get("2").getAsString(),
                            opts.get("3").getAsString(),
                            opts.get("4").getAsString()
                    };

                    // Envoi du paquet vers le client pour ouvrir le GUI
                    ModNetwork.CHANNEL.send(
                            PacketDistributor.PLAYER.with(() -> player),
                            new OpenQuizScreenPacket(qId, question, options, reward)
                    );
                }

            } catch (Exception e) {
                player.sendMessage(new StringTextComponent("§c[MMS Erreur] Impossible de contacter le site : " + e.getMessage()), player.getUUID());
                e.printStackTrace();
            }
        });
    }

    public static void submitAnswer(ServerPlayerEntity player, int choice, float duration) {
        CompletableFuture.runAsync(() -> {
            try {
                String playerName = player.getGameProfile().getName();
                String endpoint = API_URL + "?key=" + API_KEY + "&action=quiz_submit&player="
                        + playerName + "&choice=" + choice + "&duration=" + duration;

                HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "Minecraft-Forge-Mod/1.16.5");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();

                JsonObject json = new JsonParser().parse(response.toString()).getAsJsonObject();
                boolean correct = json.has("correct") && json.get("correct").getAsBoolean();

                player.getServer().execute(() -> {
                    if (correct) {
                        int reward = json.get("reward").getAsInt();

                        // Émeraudes physiques données au joueur
                        ItemStack emeraldStack = new ItemStack(Items.EMERALD, reward);
                        boolean added = player.inventory.add(emeraldStack);

                        if (!added || !emeraldStack.isEmpty()) {
                            ItemEntity drop = new ItemEntity(player.level, player.getX(), player.getY() + 0.5, player.getZ(), emeraldStack);
                            player.level.addFreshEntity(drop);
                        }

                        player.level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);

                        player.sendMessage(new StringTextComponent("§a§l[MMS] Bonne réponse ! §e+" + reward + " Émeraudes ajoutées 💎"), player.getUUID());
                    } else {
                        boolean timeout = json.has("timeout") && json.get("timeout").getAsBoolean();
                        String rightAnswer = json.has("correct_answer") ? json.get("correct_answer").getAsString() : "";

                        player.level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.VILLAGER_NO, SoundCategory.PLAYERS, 1.0f, 1.0f);

                        if (timeout) {
                            player.sendMessage(new StringTextComponent("§c§l[MMS] Temps écoulé (10s) ! §7La réponse était : §f" + rightAnswer), player.getUUID());
                        } else {
                            player.sendMessage(new StringTextComponent("§c§l[MMS] Mauvaise réponse ! §7La bonne réponse était : §f" + rightAnswer), player.getUUID());
                        }
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * Vérifie et donne les émeraudes en attente lors de la connexion du joueur
     */
    public static void checkPendingEmeralds(ServerPlayerEntity player) {
        CompletableFuture.runAsync(() -> {
            try {
                String endpoint = API_URL + "?key=" + API_KEY + "&action=claim_emeralds&player=" + player.getGameProfile().getName();
                HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);

                if (conn.getResponseCode() == 200) {
                    JsonObject json = new JsonParser().parse(new InputStreamReader(conn.getInputStream())).getAsJsonObject();
                    int emeraldsToGive = json.get("emeralds_to_give").getAsInt();

                    if (emeraldsToGive > 0) {
                        player.getServer().execute(() -> {
                            // 1. Déposer les émeraudes dans l'inventaire
                            ItemStack stack = new ItemStack(Items.EMERALD, emeraldsToGive);
                            boolean added = player.inventory.add(stack);

                            if (!added || !stack.isEmpty()) {
                                ItemEntity drop = new ItemEntity(player.level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
                                player.level.addFreshEntity(drop);
                            }

                            // 2. Jouer le son de niveau
                            player.level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                    SoundEvents.PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);

                            // 3. Message de livraison dans le chat
                            player.sendMessage(new StringTextComponent("§a§l[MMS] §e+" + emeraldsToGive + " Émeraudes §arécupérées de votre quiz web ! Bon jeu 💎"), player.getUUID());
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

}
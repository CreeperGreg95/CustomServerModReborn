package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.network.PacketOpenMotoGPPlanning;
import com.creepergreg.mmcustomservermod.motogp.network.PacketOpenMotoGPSettings;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.ISuggestionProvider;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.network.PacketDistributor;

public class MotoGPCommand {

    private static final String[] CATEGORY_SUGGESTIONS = new String[]{"MotoGP", "Moto2", "Moto3"};
    private static final String[] SESSION_SUGGESTIONS  = new String[]{
            "FP1", "PR", "PRACTICE", "FP2", "Q1", "Q2", "WARM_UP", "SPRINT", "RACE", "GRAND_PRIX", "NONE"
    };

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        // ════════════════════════════════════════════════════════════════════
        // ── COMMANDE /motogp ────────────────────────────────────────────────
        // ════════════════════════════════════════════════════════════════════
        dispatcher.register(
                Commands.literal("motogp")
                        .then(Commands.literal("settings").executes(context -> {
                            if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) context.getSource().getEntity()), new PacketOpenMotoGPSettings());
                            }
                            return 1;
                        }))
                        .then(Commands.literal("planning").executes(context -> {
                            if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) context.getSource().getEntity()), new PacketOpenMotoGPPlanning());
                            }
                            return 1;
                        }))
                        .then(Commands.literal("show")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    boolean success = GPManager.showHud(context.getSource().getLevel());
                                    if (!success) {
                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Impossible d'afficher le HUD : aucun Grand Prix créé ! Utilisez §e/gp create <nom>§c d'abord."));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] HUD affiché pour : §f" + GPManager.getCurrentHashtag()), true);
                                    return 1;
                                })
                        )
                        .then(Commands.literal("hide")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    GPManager.hideHud(context.getSource().getLevel());
                                    context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] HUD masqué."), true);
                                    return 1;
                                })
                        )
                        // ── COMMANDE /motogp results ────────────────────────────────────────
                        .then(Commands.literal("results")
                                .then(Commands.literal("show")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            SessionResultsHud.show();
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Écran des résultats affiché pour le test !"), true);
                                            return 1;
                                        })
                                )
                                .then(Commands.literal("hide")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            SessionResultsHud.hide();
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Écran des résultats masqué."), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("create")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            GPManager.createGP(name, context.getSource().getLevel());
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] GP créé : §e" + name), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("select")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(GPManager.getCreatedGPs(), builder))
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            GPManager.selectGP(name);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Grand Prix sélectionné : §f" + GPManager.getCurrentHashtag()), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("join")
                                .executes(context -> {
                                    if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                        GPManager.handleResponse((ServerPlayerEntity) context.getSource().getEntity(), true);
                                    }
                                    return 1;
                                })
                        )
        );

        // ════════════════════════════════════════════════════════════════════
        // ── COMMANDE /gp ────────────────────────────────────────────────────
        // ════════════════════════════════════════════════════════════════════
        dispatcher.register(
                Commands.literal("gp")
                        .then(Commands.literal("show")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    boolean success = GPManager.showHud(context.getSource().getLevel());
                                    if (!success) {
                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Impossible d'afficher le HUD : aucun Grand Prix créé ! Utilisez §e/gp create <nom>§c d'abord."));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] HUD affiché pour : §f" + GPManager.getCurrentHashtag()), true);
                                    return 1;
                                })
                        )
                        .then(Commands.literal("hide")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    GPManager.hideHud(context.getSource().getLevel());
                                    context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] HUD masqué."), true);
                                    return 1;
                                })
                        )
                        .then(Commands.literal("tower")
                                .then(Commands.literal("show")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud.showTower(0);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Timing Tower affichée."), true);
                                            return 1;
                                        })
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 300))
                                                .executes(context -> {
                                                    int sec = IntegerArgumentType.getInteger(context, "seconds");
                                                    com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud.showTower(sec * 1000L);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Timing Tower affichée pour " + sec + "s."), true);
                                                    return 1;
                                                })
                                        )
                                )
                                .then(Commands.literal("hide")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud.hideTower();
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Timing Tower masquée."), true);
                                            return 1;
                                        })
                                )
                        )
                        // ── COMMANDE /gp results (POUR TESTER L'ÉCRAN DE FIN) ────────────────
                        .then(Commands.literal("results")
                                .then(Commands.literal("show")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            SessionResultsHud.show();
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Écran des résultats affiché pour le test !"), true);
                                            return 1;
                                        })
                                )
                                .then(Commands.literal("hide")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            SessionResultsHud.hide();
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Écran des résultats masqué."), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("join")
                                .executes(context -> {
                                    if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                        ServerPlayerEntity p = (ServerPlayerEntity) context.getSource().getEntity();
                                        GPManager.registerPilot(p);
                                        context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Vous êtes inscrit à la Timing Tower !"), false);
                                    }
                                    return 1;
                                })
                                .then(Commands.literal("all")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            GPManager.registerAllOnlinePlayers(context.getSource().getServer());
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Tous les joueurs en ligne ont été inscrits dans la Timing Tower !"), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("race")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    RaceStateManager.INSTANCE.startDirectRace(20);
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course démarrée directement en phase RACE (20 tours) !"), true);
                                    return 1;
                                })
                                .then(Commands.argument("laps", IntegerArgumentType.integer(1, 100))
                                        .executes(context -> {
                                            int laps = IntegerArgumentType.getInteger(context, "laps");
                                            RaceStateManager.INSTANCE.startDirectRace(laps);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course démarrée directement en phase RACE (" + laps + " tours) !"), true);
                                            return 1;
                                        })
                                )
                        )
                        // ── COMMANDE /gp number ─────────────────────────────────────────────
                        .then(Commands.literal("number")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(ctx.getSource().getOnlinePlayerNames(), builder))
                                        .then(Commands.argument("num", IntegerArgumentType.integer(1, 99))
                                                .executes(context -> {
                                                    String player = StringArgumentType.getString(context, "player");
                                                    int num = IntegerArgumentType.getInteger(context, "num");
                                                    GPManager.setCustomPilotNumber(player, num, context.getSource().getLevel());
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Numéro " + num + " attribué à §f" + player), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("phase")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(new String[]{
                                                "WAITING_SIGHTING", "SIGHTING_LAP", "WAITING_GRID", "WARMUP_LAP", "START_SEQUENCE", "RACE", "FINISH", "IDLE"
                                        }, builder))
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            try {
                                                RacePhase ph = RacePhase.valueOf(name.toUpperCase());
                                                RaceStateManager.INSTANCE.setPhase(ph);
                                                context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Phase forcée sur : §e" + ph.name()), true);
                                            } catch (IllegalArgumentException e) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Phase invalide."));
                                            }
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("create")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            GPManager.createGP(name, context.getSource().getLevel());
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] GP créé : §e" + name), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("select")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(GPManager.getCreatedGPs(), builder))
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            GPManager.selectGP(name);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Grand Prix sélectionné : §f" + GPManager.getCurrentHashtag()), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("countdown")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("startsIn", IntegerArgumentType.integer(1, 300))
                                        .then(Commands.argument("duration", IntegerArgumentType.integer(10, 7200))
                                                .executes(context -> {
                                                    int startsIn = IntegerArgumentType.getInteger(context, "startsIn");
                                                    int duration = IntegerArgumentType.getInteger(context, "duration");
                                                    RaceStateManager.INSTANCE.startTimedSession(startsIn, duration);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Compte à rebours lancé : " + startsIn + "s avant ouverture."), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("session")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(SESSION_SUGGESTIONS, builder))
                                        .executes(context -> {
                                            String session = StringArgumentType.getString(context, "name");
                                            GPManager.setSession(session);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session définie sur : §f" + session.toUpperCase()), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("category")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(CATEGORY_SUGGESTIONS, builder))
                                        .executes(context -> {
                                            String cat = StringArgumentType.getString(context, "name");
                                            GPManager.setCategory(cat);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Catégorie définie sur : §f" + cat), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("hashtag")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> {
                                            String tag = StringArgumentType.getString(context, "name");
                                            GPManager.setHashtag(tag);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Hashtag défini sur : §f" + tag), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("set")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("category", StringArgumentType.word())
                                        .suggests((ctx, builder) -> ISuggestionProvider.suggest(CATEGORY_SUGGESTIONS, builder))
                                        .then(Commands.argument("session", StringArgumentType.word())
                                                .suggests((ctx, builder) -> ISuggestionProvider.suggest(SESSION_SUGGESTIONS, builder))
                                                .then(Commands.argument("hashtag", StringArgumentType.word())
                                                        .executes(context -> {
                                                            String cat  = StringArgumentType.getString(context, "category");
                                                            String sess = StringArgumentType.getString(context, "session");
                                                            String tag  = StringArgumentType.getString(context, "hashtag");
                                                            GPManager.setAll(cat, sess, tag);
                                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Configuration appliquée : §e" + cat + " §f| §e" + sess + " §f| §e" + tag), true);
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("start")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    RaceStateManager.INSTANCE.startPlanning(GPManager.getCurrentCategory(), GPManager.getCurrentHashtag(), 20, 60, 120);
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Protocole démarré !"), true);
                                    return 1;
                                })
                                .then(Commands.argument("delay", IntegerArgumentType.integer(5, 90))
                                        .executes(context -> {
                                            int delay = IntegerArgumentType.getInteger(context, "delay");
                                            RaceStateManager.INSTANCE.startPlanning(GPManager.getCurrentCategory(), GPManager.getCurrentHashtag(), 20, delay, 120);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session automatique (" + delay + "s) !"), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("flag")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("circuit", StringArgumentType.word())
                                        .suggests((context, builder) -> ISuggestionProvider.suggest(GPManager.getCreatedGPs(), builder))
                                        .then(Commands.argument("state", StringArgumentType.word())
                                                .suggests((context, builder) -> ISuggestionProvider.suggest(new String[]{"GREEN_FLASHING", "YELLOW_FLASHING", "RED_FLASHING", "WHITE_FLASHING", "BLUE_FLASHING", "OFF"}, builder))
                                                .executes(context -> {
                                                    String circuit = StringArgumentType.getString(context, "circuit");
                                                    String state = StringArgumentType.getString(context, "state");
                                                    GPManager.setCircuitFlagCommand(context.getSource().getLevel(), circuit, state);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Drapeau " + state + " envoyé sur " + circuit), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("restart")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    RaceStateManager.INSTANCE.triggerRestartProcedure(180);
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Procédure de redémarrage lancée (180s) !"), true);
                                    return 1;
                                })
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 300))
                                        .executes(context -> {
                                            int sec = IntegerArgumentType.getInteger(context, "seconds");
                                            RaceStateManager.INSTANCE.triggerRestartProcedure(sec);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Procédure de redémarrage lancée (" + sec + "s) !"), true);
                                            return 1;
                                        })
                                )
                        )
        );
    }
}
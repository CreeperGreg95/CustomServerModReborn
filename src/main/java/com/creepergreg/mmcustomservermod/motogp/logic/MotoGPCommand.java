package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.motogp.network.PacketOpenMotoGPPlanning;
import com.creepergreg.mmcustomservermod.motogp.network.PacketOpenMotoGPSettings;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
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
        // Enregistrement Brigadier : rend /motogphud visible dans les suggestions.
        // L'ouverture du menu est interceptee localement par ClientChatEvent.
        dispatcher.register(Commands.literal("motogphud").executes(context -> {
            context.getSource().sendSuccess(new StringTextComponent(
                    "§e[MotoGP] Ouvrez le menu HUD via /motogphud ou F8 (sur le client)."), false);
            return 1;
        }));

        // ════════════════════════════════════════════════════════════════════
        // /motogp est un alias de /gp (enregistre apres cet arbre).
        // ════════════════════════════════════════════════════════════════════
        // ════════════════════════════════════════════════════════════════════
        // ── COMMANDE /gp ────────────────────────────────────────────────────
        // ════════════════════════════════════════════════════════════════════
        dispatcher.register(
                Commands.literal("gp")
                        .then(Commands.literal("stop")
                                .requires(source -> source.hasPermission(2)
                                        || (source.getServer().isSingleplayer()
                                        && source.getEntity() instanceof ServerPlayerEntity
                                        && source.getServer().getSingleplayerName() != null
                                        && source.getServer().getSingleplayerName().equals(
                                        source.getEntity().getName().getString())))
                                .executes(context -> {
                                    net.minecraft.world.server.ServerWorld world = context.getSource().getLevel();
                                    RaceStateManager.INSTANCE.reset();
                                    RaceSafetyManager.clearAll();
                                    CircuitFlagManager.stopAllFlags(world);
                                    GPManager.hideHud(world);
                                    BroadcastPresentation.endBroadcast();
                                    context.getSource().sendSuccess(new StringTextComponent(
                                            "§c[MotoGP] Session arrêtée : drapeaux et HUD masqués."), true);
                                    return 1;
                                })
                        )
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
                                            BroadcastPresentation.tower(0);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Timing Tower affichée."), true);
                                            return 1;
                                        })
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 300))
                                                .executes(context -> {
                                                    int sec = IntegerArgumentType.getInteger(context, "seconds");
                                                    BroadcastPresentation.tower(sec * 1000L);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Timing Tower affichée pour " + sec + "s."), true);
                                                    return 1;
                                                })
                                        )
                                )
                                .then(Commands.literal("hide")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> {
                                            BroadcastPresentation.tower(-1);
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Timing Tower masquée."), true);
                                            return 1;
                                        })
                                )
                        )
                        // ── COMMANDE /gp results ────────────────────────────────────────────
                        .then(Commands.literal("results").requires(source -> source.hasPermission(2))
                            .then(Commands.literal("show").executes(c -> {
                                    BroadcastPresentation.results(true);
                                    c.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Page des résultats affichée pour tous."), true);
                                    return 1;
                                })
                                .then(Commands.literal("all").executes(c -> {
                                    BroadcastPresentation.results(true);
                                    c.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Page des résultats affichée pour tous."), true);
                                    return 1;
                                })))
                            .then(Commands.literal("hide").executes(c -> {
                                    BroadcastPresentation.results(false);
                                    c.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Page des résultats masquée pour tous."), true);
                                    return 1;
                                })
                                .then(Commands.literal("all").executes(c -> {
                                    BroadcastPresentation.results(false);
                                    c.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Page des résultats masquée pour tous."), true);
                                    return 1;
                                }))))
                        // ── COMMANDE /gp test (SIMULATION JOUEUR ET RIVAUX) ─────────────────
                        .then(Commands.literal("test")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.literal("me")
                                        .then(Commands.argument("laps", IntegerArgumentType.integer(0, 100))
                                                .then(Commands.argument("sector", IntegerArgumentType.integer(0, 4))
                                                        .executes(context -> {
                                                            if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                                                ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
                                                                int laps = IntegerArgumentType.getInteger(context, "laps");
                                                                int sector = IntegerArgumentType.getInteger(context, "sector");
                                                                RaceStateManager.INSTANCE.simulatePlayerProgress(player, laps, sector);
                                                                context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP Test] Votre position : Tour " + laps + ", Secteur " + sector), true);
                                                            }
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                                .then(Commands.literal("rival")
                                        .then(Commands.argument("name", StringArgumentType.word())
                                                .then(Commands.argument("laps", IntegerArgumentType.integer(0, 100))
                                                        .then(Commands.argument("sector", IntegerArgumentType.integer(0, 4))
                                                                .executes(context -> {
                                                                    String name = StringArgumentType.getString(context, "name");
                                                                    int laps = IntegerArgumentType.getInteger(context, "laps");
                                                                    int sector = IntegerArgumentType.getInteger(context, "sector");
                                                                    RaceStateManager.INSTANCE.simulateRivalProgress(name, laps, sector);
                                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP Test] Rival §e" + name + " §asitué au Tour " + laps + ", Secteur " + sector), true);
                                                                    return 1;
                                                                })
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("lap")
                                        .then(Commands.argument("name", StringArgumentType.word())
                                                .then(Commands.argument("seconds", DoubleArgumentType.doubleArg(1.0, 600.0))
                                                        .executes(context -> {
                                                            String name = StringArgumentType.getString(context, "name");
                                                            double sec = DoubleArgumentType.getDouble(context, "seconds");
                                                            long ms = (long) (sec * 1000.0);
                                                            RaceStateManager.INSTANCE.simulateRivalLap(name, ms);
                                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP Test] Chrono simulé pour §e" + name + " §a: §f" + SectorManager.formatTime(ms)), true);
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                                .then(Commands.literal("clear")
                                        .executes(context -> {
                                            RaceStateManager.INSTANCE.clearSimulatedRivals();
                                            GPManager.clearSimulatedPilotNames();
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP Test] Rivaux simulés réinitialisés."), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("invite").requires(source -> source.hasPermission(2))
                            .executes(c -> { GPManager.inviteAll(c.getSource().getServer()); return 1; })
                            .then(Commands.argument("players", net.minecraft.command.arguments.EntityArgument.players())
                                .executes(c -> { for (ServerPlayerEntity player : net.minecraft.command.arguments.EntityArgument.getPlayers(c, "players")) GPManager.invitePlayerToGP(player); return 1; })))
                        .then(Commands.literal("join")
                            .executes(c -> { GPManager.handleResponse(c.getSource().getPlayerOrException(), true); return 1; })
                            .then(Commands.literal("accept").executes(c -> { GPManager.handleResponse(c.getSource().getPlayerOrException(), true); return 1; }))
                            .then(Commands.literal("deny").executes(c -> { GPManager.handleResponse(c.getSource().getPlayerOrException(), false); return 1; })))
                        .then(Commands.literal("leave").executes(c -> { GPManager.handleResponse(c.getSource().getPlayerOrException(), false); return 1; }))
                        .then(Commands.literal("planning").requires(source -> source.hasPermission(2)).executes(c -> {
                            ServerPlayerEntity player = c.getSource().getPlayerOrException();
                            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PacketOpenMotoGPPlanning()); return 1;
                        }))
                        .then(Commands.literal("settings").requires(source -> source.hasPermission(2)).executes(c -> {
                            ServerPlayerEntity player = c.getSource().getPlayerOrException();
                            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PacketOpenMotoGPSettings()); return 1;
                        }))
                        .then(Commands.literal("colour").requires(source -> source.hasPermission(2))
                            .then(Commands.argument("number", IntegerArgumentType.integer(1,999))
                                .then(Commands.argument("hex", StringArgumentType.word()).executes(c -> {
                                    String hex = StringArgumentType.getString(c,"hex").replace("#", "");
                                    if (!hex.matches("[0-9a-fA-F]{6}")) { c.getSource().sendFailure(new StringTextComponent("Couleur attendue : RRGGBB")); return 0; }
                                    BroadcastPresentation.colour(IntegerArgumentType.getInteger(c,"number"), Integer.parseInt(hex,16));
                                    GPData.markDirty(c.getSource().getLevel()); return 1;
                                }))))
                        // Race Direction: operators decide when a suspended race restarts.
                        .then(Commands.literal("direction")
                                .requires(source -> source.hasPermission(2))
                                // Le RED FLAG est declenche exclusivement par /gp flag <GP> RED_FLASHING.
                                // /gp direction ne propose que les decisions apres interruption.
                                // La grille est optionnelle: ORIGINAL par defaut.
                                .then(Commands.literal("restart")
                                        .then(Commands.argument("laps", IntegerArgumentType.integer(1, 100))
                                                .executes(context -> executeDirectionRestart(
                                                        context.getSource(),
                                                        IntegerArgumentType.getInteger(context, "laps"),
                                                        RaceDirectionManager.Grid.ORIGINAL))
                                                .then(Commands.argument("grid", StringArgumentType.word())
                                                        .suggests((ctx, b) -> ISuggestionProvider.suggest(
                                                                new String[]{"ORIGINAL", "PREVIOUS"}, b))
                                                        .executes(context -> {
                                                            String grid = StringArgumentType.getString(context, "grid");
                                                            if (!grid.equalsIgnoreCase("ORIGINAL") && !grid.equalsIgnoreCase("PREVIOUS")) {
                                                                context.getSource().sendFailure(new StringTextComponent(
                                                                        "§c[MotoGP] Grille invalide : ORIGINAL ou PREVIOUS."));
                                                                return 0;
                                                            }
                                                            return executeDirectionRestart(context.getSource(),
                                                                    IntegerArgumentType.getInteger(context, "laps"),
                                                                    grid.equalsIgnoreCase("ORIGINAL")
                                                                            ? RaceDirectionManager.Grid.ORIGINAL
                                                                            : RaceDirectionManager.Grid.PREVIOUS);
                                                        })
                                                )
                                        )
                                )
                                // Custom Race Direction bulletin - same operator permission as /gp direction.
                                // greedyString accepts an entire sentence with spaces (no quotes needed).
                                .then(Commands.literal("message")
                                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                                .executes(context -> {
                                                    String message = StringArgumentType.getString(context, "message").trim();
                                                    if (message.isEmpty()) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[Race Direction] Le message ne peut pas etre vide."));
                                                        return 0;
                                                    }
                                                    if (message.length() > 240) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[Race Direction] Message trop long (240 caracteres maximum)."));
                                                        return 0;
                                                    }
                                                    RaceDirectionAnnouncements.customMessage(message);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[Race Direction] Message diffuse dans le bandeau pour tous les joueurs."), false);
                                                    return 1;
                                                })
                                        )
                                )
                                .then(Commands.literal("status")
                                        .executes(context -> showDirectionStatus(context.getSource())))
                                .then(Commands.literal("cancel")
                                        .executes(context -> {
                                            RaceStateManager race = RaceStateManager.INSTANCE;
                                            String session = GPManager.getCurrentSession();
                                            if (RaceStateManager.isTimedSession(session)
                                                    && race.getCurrentPhase() != RacePhase.IDLE
                                                    && race.getCurrentPhase() != RacePhase.FINISH) {
                                                RaceDirectionAnnouncements.timedSessionCancelled(session);
                                                race.setPhase(RacePhase.FINISH);
                                                context.getSource().sendSuccess(new StringTextComponent(
                                                        "§c[Race Direction] Session chronométrée annulée. Fin de session."), true);
                                                return 1;
                                            }
                                            RaceDirectionManager m = RaceDirectionManager.get();
                                            if (!m.matchesRace(race)
                                                    || !CircuitFlagManager.isRedFlagActive()
                                                    || !m.cancel(context.getSource().getLevel())) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Annulation autorisee uniquement entre 2/3 et 3/4, sous RED FLAG."));
                                                return 0;
                                            }
                                            RaceStateManager.INSTANCE.setPhase(RacePhase.IDLE);
                                            context.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Course cloturee par Race Direction : 50% des points (demi-points conserves)."), true);
                                            return 1;
                                        }))
                                .then(Commands.literal("finish")
                                        .executes(context -> {
                                            RaceDirectionManager m = RaceDirectionManager.get();
                                            if (!m.matchesRace(RaceStateManager.INSTANCE)
                                                    || !CircuitFlagManager.isRedFlagActive()
                                                    || !m.finish(context.getSource().getLevel())) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Fin definitive possible uniquement a partir des 3/4 sous RED FLAG."));
                                                return 0;
                                            }
                                            RaceStateManager.INSTANCE.setPhase(RacePhase.FINISH);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course terminee : 100% des points, resultat final a homologuer."), true);
                                            return 1;
                                        }))
                        )
                        .then(Commands.literal("penalties")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.literal("reset")
                                        .then(Commands.argument("player", StringArgumentType.word())
                                                .suggests((ctx, builder) -> ISuggestionProvider.suggest(
                                                        ctx.getSource().getOnlinePlayerNames(), builder))
                                                .executes(context -> {
                                                    String name = StringArgumentType.getString(context, "player");
                                                    ServerPlayerEntity target = context.getSource().getServer()
                                                            .getPlayerList().getPlayerByName(name);
                                                    if (target == null) {
                                                        context.getSource().sendFailure(new StringTextComponent(
                                                                "§c[MotoGP] Joueur introuvable ou hors ligne : " + name));
                                                        return 0;
                                                    }
                                                    PenaltyManager.clearPenalties(target.getUUID());
                                                    context.getSource().sendSuccess(new StringTextComponent(
                                                            "§a[MotoGP] Warnings et LLP réinitialisés pour §e" + name + "§a."), true);
                                                    target.sendMessage(new StringTextComponent(
                                                            "§a[MotoGP] Vos warnings et LLP ont été réinitialisés."), target.getUUID());
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("stewards")
                                .requires(source -> source.hasPermission(2))
                                // Custom Stewards bulletin: same queue, HUD and network packet as Race Direction.
                                .then(Commands.literal("message")
                                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                                .executes(context -> {
                                                    String message = StringArgumentType.getString(context, "message").trim();
                                                    if (message.isEmpty()) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP Stewards] Le message ne peut pas etre vide."));
                                                        return 0;
                                                    }
                                                    if (message.length() > 240) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP Stewards] Message trop long (240 caracteres maximum)."));
                                                        return 0;
                                                    }
                                                    RaceDirectionAnnouncements.stewardsMessage(message);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP Stewards] Message diffuse dans le bandeau pour tous les joueurs."), false);
                                                    return 1;
                                                })
                                        )
                                )
                                .then(Commands.literal("jumpstart")
                                        .then(Commands.argument("player", StringArgumentType.word())
                                                .suggests((ctx,b) -> ISuggestionProvider.suggest(ctx.getSource().getOnlinePlayerNames(), b))
                                                .executes(context -> {
                                                    String name = StringArgumentType.getString(context, "player");
                                                    ServerPlayerEntity target = context.getSource().getServer().getPlayerList().getPlayerByName(name);
                                                    if (target == null) { context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Joueur introuvable.")); return 0; }
                                                    PenaltyManager.applyJumpStart(target);
                                                    context.getSource().sendSuccess(new StringTextComponent("§e[MotoGP] Double LLP attribuée à " + name), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        // ── COMMANDE /gp race <laps> [type] ────────────────────────────────
                        .then(Commands.literal("race")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.literal("admin").then(Commands.literal("cancel").executes(c -> {
                                    RaceStateManager.INSTANCE.reset();
                                    CircuitFlagManager.setCircuitFlag(c.getSource().getLevel(), GPManager.getCurrentHashtag(), com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity.FlagState.OFF);
                                    BroadcastPresentation.results(false);
                                    c.getSource().sendSuccess(new StringTextComponent("§c[MotoGP] Course annulée par un administrateur."), true); return 1;
                                })))
                                .executes(context -> {
                                    if (CircuitFlagManager.isRedFlagActive()) {
                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau avant de lancer une nouvelle course."));
                                        return 0;
                                    }
                                    int laps = RaceStateManager.INSTANCE.getConfiguredLapsForSession(GPManager.getCurrentSession());
                                    RaceStateManager.INSTANCE.startDirectRace(laps);
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course lancée (" + laps + " tours) !"), true);
                                    return 1;
                                })
                                .then(Commands.argument("laps", IntegerArgumentType.integer(1, 100))
                                        .executes(context -> {
                                            int laps = IntegerArgumentType.getInteger(context, "laps");
                                            if (CircuitFlagManager.isRedFlagActive()) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau avant de lancer une nouvelle course."));
                                                return 0;
                                            }
                                            RaceStateManager.INSTANCE.startDirectRace(laps);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course lancée (" + laps + " tours) !"), true);
                                            return 1;
                                        })
                                        .then(Commands.argument("session", StringArgumentType.word())
                                                .suggests((ctx, b) -> ISuggestionProvider.suggest(new String[]{"SPRINT", "RACE", "GRAND_PRIX"}, b))
                                                .executes(context -> {
                                                    int laps = IntegerArgumentType.getInteger(context, "laps");
                                                    String sess = StringArgumentType.getString(context, "session");
                                                    if (CircuitFlagManager.isRedFlagActive()) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau avant de lancer une nouvelle course."));
                                                        return 0;
                                                    }
                                                    RaceStateManager.INSTANCE.startDirectRace(laps, sess);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Course " + sess.toUpperCase() + " lancée (" + laps + " tours) !"), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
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
                                                if (RaceStateManager.INSTANCE.getCurrentPhase() != ph) {
                                                    context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] Phase refusee : course absente ou deja terminee."));
                                                    return 0;
                                                }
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
                                                    if (!requireTimedSession(context.getSource(), GPManager.getCurrentSession())) return 0;
                                                    RaceStateManager.INSTANCE.startTimedSession(startsIn, duration);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Compte à rebours lancé : " + startsIn + "s avant ouverture."), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        // ── COMMANDE /gp session <nom> [durée] [délai] ──────────────────────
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
                                        .then(Commands.argument("duration", IntegerArgumentType.integer(10, 7200))
                                                .executes(context -> {
                                                    String session = StringArgumentType.getString(context, "name");
                                                    int duration = IntegerArgumentType.getInteger(context, "duration");
                                                    if (!requireTimedSession(context.getSource(), session)) return 0;
                                                    GPManager.setSession(session);
                                                    RaceStateManager.INSTANCE.startTimedSession(10, duration);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session §e" + session.toUpperCase() + " §alancée pour §f" + duration + "s §a(Départ dans 10s) !"), true);
                                                    return 1;
                                                })
                                                .then(Commands.argument("startsIn", IntegerArgumentType.integer(0, 300))
                                                        .executes(context -> {
                                                            String session = StringArgumentType.getString(context, "name");
                                                            int duration = IntegerArgumentType.getInteger(context, "duration");
                                                            int startsIn = IntegerArgumentType.getInteger(context, "startsIn");
                                                            if (!requireTimedSession(context.getSource(), session)) return 0;
                                                            GPManager.setSession(session);
                                                            RaceStateManager.INSTANCE.startTimedSession(startsIn, duration);
                                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session §e" + session.toUpperCase() + " §alancée pour §f" + duration + "s §a(Départ dans " + startsIn + "s) !"), true);
                                                            return 1;
                                                        })
                                                )
                                        )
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
                        // /gp lap <laps> configure les PROCHAINES courses de ce type.
                        // SPRINT et RACE/GRAND_PRIX disposent de valeurs distinctes,
                        // persistantes en NBT; ne modifie jamais une course en cours.
                        .then(Commands.literal("pit").requires(source -> source.hasPermission(2))
                            .then(Commands.literal("in").then(Commands.argument("players",net.minecraft.command.arguments.EntityArgument.players()).executes(c -> {
                                for(ServerPlayerEntity player:net.minecraft.command.arguments.EntityArgument.getPlayers(c,"players")) RaceSafetyManager.pit(player,true);return 1;
                            })))
                            .then(Commands.literal("out").then(Commands.argument("players",net.minecraft.command.arguments.EntityArgument.players()).executes(c -> {
                                for(ServerPlayerEntity player:net.minecraft.command.arguments.EntityArgument.getPlayers(c,"players")) RaceSafetyManager.pit(player,false);return 1;
                            }))))
                        .then(Commands.literal("skip").requires(source -> source.hasPermission(2)).executes(c -> {
                            if(!RaceStateManager.INSTANCE.skipProtocol()) { c.getSource().sendFailure(new StringTextComponent("§cAucune étape de protocole à passer, ou drapeau rouge actif.")); return 0; }
                            c.getSource().sendSuccess(new StringTextComponent("§aÉtape passée : " + RaceStateManager.INSTANCE.getCurrentPhase()),true); return 1;
                        }))
                        .then(Commands.literal("lap").requires(source -> source.hasPermission(2))
                            .executes(c -> { c.getSource().sendSuccess(new StringTextComponent("§eDistance de préparation : " + RaceStateManager.INSTANCE.getTotalLaps() + " tours."),false); return 1; })
                            .then(Commands.argument("laps",IntegerArgumentType.integer(1,100)).executes(c -> {
                                int laps=IntegerArgumentType.getInteger(c,"laps");
                                if(!RaceStateManager.INSTANCE.configureLapsForSession(GPManager.getCurrentSession(),laps,c.getSource().getLevel())) {
                                    c.getSource().sendFailure(new StringTextComponent("§c/gp lap : choisir une session de course ; modification autorisée uniquement avant le départ réel.")); return 0;
                                }
                                c.getSource().sendSuccess(new StringTextComponent("§aDistance appliquée au départ en préparation : " + laps + " tours."),true); return 1;
                            })))
                        .then(Commands.literal("start")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    if (!requireRaceSession(context.getSource())) return 0;
                                    if (CircuitFlagManager.isRedFlagActive()) {
                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau rouge avec /gp flag <GP> OFF avant /gp start."));
                                        return 0;
                                    }
                                    RaceStateManager.INSTANCE.startPlanning(GPManager.getCurrentCategory(), GPManager.getCurrentHashtag(),
                                            RaceStateManager.INSTANCE.getConfiguredLapsForSession(GPManager.getCurrentSession()), 60, 120);
                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Protocole démarré !"), true);
                                    return 1;
                                })
                                .then(Commands.literal("confirm")
                                        .executes(context -> {
                                            if (!requireRaceSession(context.getSource())) return 0;
                                            RaceStateManager race = RaceStateManager.INSTANCE;
                                            if (race.getCurrentPhase() != RacePhase.WARMUP_LAP) {
                                                context.getSource().sendFailure(new StringTextComponent(
                                                        "§c[MotoGP] /gp start confirm disponible uniquement en WARMUP_LAP (phase : " + race.getCurrentPhase() + ")."));
                                                return 0;
                                            }
                                            if (race.isStartConfirmed()) {
                                                context.getSource().sendFailure(new StringTextComponent(
                                                        "§e[MotoGP] Départ déjà confirmé, lancement des feux imminent."));
                                                return 0;
                                            }
                                            if (!race.confirmWarmupStart()) {
                                                context.getSource().sendFailure(new StringTextComponent(
                                                        "§c[MotoGP] Impossible de confirmer le départ."));
                                                return 0;
                                            }
                                            context.getSource().sendSuccess(new StringTextComponent(
                                                    "§a[MotoGP] Grille confirmée : lancement des feux dans 2s !"), true);
                                            return 1;
                                        })
                                )
                                // /gp start <wait>: delai historique, distance fixee par /gp lap.
                                // /gp start <laps> <wait>: custom lap count without ambiguity.
                                .then(Commands.argument("delayOrLaps", IntegerArgumentType.integer(1, 100))
                                        .executes(context -> {
                                            if (!requireRaceSession(context.getSource())) return 0;
                                            int delay = IntegerArgumentType.getInteger(context, "delayOrLaps");
                                            if (delay < 5 || delay > 90) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] /gp start <delai 5..90> ou /gp start <tours 1..100> <delai 5..90>."));
                                                return 0;
                                            }
                                            if (CircuitFlagManager.isRedFlagActive()) {
                                                context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau rouge avec /gp flag <GP> OFF avant /gp start."));
                                                return 0;
                                            }
                                            RaceStateManager.INSTANCE.startPlanning(GPManager.getCurrentCategory(), GPManager.getCurrentHashtag(),
                                                    RaceStateManager.INSTANCE.getConfiguredLapsForSession(GPManager.getCurrentSession()), delay, 120);
                                            context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session automatique ("
                                                    + RaceStateManager.INSTANCE.getTotalLaps() + " tours, attente " + delay + "s) !"), true);
                                            return 1;
                                        })
                                        .then(Commands.argument("delay", IntegerArgumentType.integer(5, 90))
                                                .executes(context -> {
                                                    if (!requireRaceSession(context.getSource())) return 0;
                                                    int laps = IntegerArgumentType.getInteger(context, "delayOrLaps");
                                                    int delay = IntegerArgumentType.getInteger(context, "delay");
                                                    if (CircuitFlagManager.isRedFlagActive()) {
                                                        context.getSource().sendFailure(new StringTextComponent("§c[MotoGP] RED FLAG actif : retirez le drapeau rouge avec /gp flag <GP> OFF avant /gp start."));
                                                        return 0;
                                                    }
                                                    RaceStateManager.INSTANCE.startPlanning(GPManager.getCurrentCategory(), GPManager.getCurrentHashtag(), laps, delay, 120);
                                                    context.getSource().sendSuccess(new StringTextComponent("§a[MotoGP] Session automatique (" + laps + " tours, attente " + delay + "s) !"), true);
                                                    return 1;
                                                })
                                        )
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
                                .executes(context -> executeRestart(context.getSource(), 180))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                        .executes(context -> executeRestart(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "seconds")))
                                )
                        )
        );
        dispatcher.register(Commands.literal("motogp").redirect(dispatcher.getRoot().getChild("gp")));
    }

    /** Statut Race Direction : manche et distance originale explicitement separees. */
    private static int showDirectionStatus(CommandSource source) {
        GPData.get(source.getLevel());
        RaceStateManager race = RaceStateManager.INSTANCE;
        RaceDirectionManager manager = RaceDirectionManager.get();

        if (race.getActiveRaceId() == null || !manager.matchesRace(race)) {
            source.sendFailure(new StringTextComponent(
                    "§c[Race Direction] Aucune course active coherente. Demarrez /gp race ou /gp start."));
            return 0;
        }

        boolean red = CircuitFlagManager.isRedFlagActive();
        manager.observe(race, red, source.getLevel());
        int segmentLaps = Math.max(1, race.getTotalLaps());
        int segmentDone = Math.max(0, Math.min(segmentLaps,
                segmentLaps - race.getLapsRemaining()));
        int segmentPercent = (int) ((100L * segmentDone) / segmentLaps);
        int threeQuartersLaps = (int) (((long) segmentLaps * 3 + 3) / 4);

        boolean canRestart = red && manager.canRestart();
        boolean canHalf = red && manager.canCancel();
        boolean canFinish = red && manager.mustFinish();
        String advice;
        if (manager.hasOfficialPointsDecision()) {
            advice = "Decision definitive : " + manager.getDecision()
                    + " (points x" + manager.getPointsMultiplier() + ").";
        } else if (!red) {
            advice = "Pas de RED FLAG actif.";
        } else if (canFinish) {
            advice = "Seuil des 3/4 de la manche actuelle atteint : /gp direction finish (100%).";
        } else if (canHalf) {
            advice = "Restart possible ou /gp direction cancel (demi-points).";
        } else if (canRestart) {
            advice = "Restart possible : /gp restart <secondes> ou /gp direction restart <tours> PREVIOUS.";
        } else if (manager.getDecision() == RaceDirectionManager.Decision.RESTART_PREPARED) {
            advice = "Preparation en cours ; attendre les feux ou un nouveau drapeau rouge.";
        } else {
            advice = "Aucune action possible dans cet etat.";
        }

        String countsQualifier = manager.hasEstimatedEventCounters() ? "§e>=§f" : "§f";
        source.sendSuccess(new StringTextComponent(
                "§6[Race Direction] §f" + GPManager.getCurrentHashtag()
                        + " §7| " + race.getCurrentPhase()
                        + " | " + manager.getDecision() + " | " + (red ? "§cRED FLAG" : "§aTRACK CLEAR")), false);
        source.sendSuccess(new StringTextComponent("§eManche actuelle : §f" + segmentDone + "/" + segmentLaps
                + " tours (" + segmentPercent + "%) §7| seuil 3/4 : §f" + threeQuartersLaps + "/" + segmentLaps), false);
        source.sendSuccess(new StringTextComponent(
                "§7Lights Out : " + countsQualifier + manager.getLightsOutCount()
                        + " §7| RED FLAG : " + countsQualifier + manager.getRedFlagCount()
                        + (manager.hasEstimatedEventCounters()
                        ? " §8(hist. incomplet, valeurs minimum)" : "")), false);
        source.sendSuccess(new StringTextComponent(
                "§7Actions : restart " + permitted(canRestart)
                        + " §7| demi-points " + permitted(canHalf)
                        + " §7| fin 100% " + permitted(canFinish)), false);
        source.sendSuccess(new StringTextComponent("§bConseil : §f" + advice), false);
        return 1;
    }

    private static String permitted(boolean permitted) {
        return permitted ? "§aOUI" : "§cNON";
    }

    /** Diagnostique le blocage avant de tenter une mutation de la course. */
    private static String restartRefusal(CommandSource source) {
        GPData.get(source.getLevel());
        RaceStateManager race = RaceStateManager.INSTANCE;
        RaceDirectionManager manager = RaceDirectionManager.get();
        if (race.getActiveRaceId() == null || !manager.matchesRace(race)) {
            return "Aucune course liee a Race Direction. Demarrez /gp start ou /gp race.";
        }
        if (manager.hasOfficialPointsDecision()) {
            return "Course definitivement cloturee (" + manager.getDecision()
                    + "). Creez une nouvelle course.";
        }
        if (!CircuitFlagManager.isRedFlagActive()) {
            return "Drapeau rouge absent. Utilisez /gp flag <GP> RED_FLASHING pendant la course.";
        }
        if (!RaceStateManager.isRaceSession(GPManager.getCurrentSession())) {
            return "Cette commande est reservee aux courses et SPRINT.";
        }
        if (race.getCurrentPhase() != RacePhase.RACE && !race.isRestartPreparationPhase()) {
            return "Phase " + race.getCurrentPhase()
                    + " incompatible : un RED FLAG doit interrompre la manche ou un pre-depart.";
        }

        // Ne pas confondre le refus reglementaire avec l'absence de drapeau rouge.
        manager.observe(race, true, source.getLevel());
        if (manager.mustFinish()) {
            return "Restart interdit : " + manager.getSegmentCompleted() + "/"
                    + manager.getSegmentDistance()
                    + " tours de la manche (au moins 3/4). Utilisez /gp direction finish (100%).";
        }
        if (!manager.canRestart()) {
            return "Restart impossible dans l'etat " + manager.getDecision()
                    + ". Consultez /gp direction status.";
        }
        return null;
    }

    /** Restart direction : le nombre de tours est celui de la prochaine manche. */
    private static int executeDirectionRestart(CommandSource source, int laps,
                                               RaceDirectionManager.Grid grid) {
        String reason = restartRefusal(source);
        if (reason != null) {
            source.sendFailure(new StringTextComponent("§c[MotoGP] " + reason));
            return 0;
        }
        RaceDirectionManager manager = RaceDirectionManager.get();
        int remaining = manager.getSegmentDistance() - manager.getSegmentCompleted();
        if (laps > remaining) {
            source.sendFailure(new StringTextComponent("§c[MotoGP] Manche de " + laps
                    + " tours impossible : seulement " + remaining
                    + " tours restent sur la manche actuelle."));
            return 0;
        }
        if (!RaceStateManager.INSTANCE.beginConfirmedRedFlagRestart(laps, 60, grid)) {
            source.sendFailure(new StringTextComponent(
                    "§c[MotoGP] Impossible de preparer le restart. Reessayez /gp direction status."));
            return 0;
        }
        source.sendSuccess(new StringTextComponent("§a[MotoGP] Restart valide : " + laps
                + " tours, grille " + grid + ", puis procedure complete de pre-depart."), true);
        return 1;
    }

    private static int executeRestart(CommandSource source, int seconds) {
        if (RaceStateManager.isTimedSession(GPManager.getCurrentSession())) {
            return executeTimedRestart(source, seconds);
        }
        return executeFullRestart(source, seconds);
    }

    private static int executeTimedRestart(CommandSource source, int seconds) {
        GPData.get(source.getLevel());
        RaceStateManager race = RaceStateManager.INSTANCE;

        if (race.getCurrentPhase() != RacePhase.RACE) {
            source.sendFailure(new StringTextComponent(
                    "§c[MotoGP] Aucune seance chronometree en cours (phase : " + race.getCurrentPhase() + ")."));
            return 0;
        }
        if (!CircuitFlagManager.isRedFlagActive()) {
            source.sendFailure(new StringTextComponent(
                    "§c[MotoGP] Drapeau rouge absent. Utilisez /gp flag <GP> RED_FLASHING pendant la seance."));
            return 0;
        }
        if (!race.triggerTimedRestart(seconds)) {
            source.sendFailure(new StringTextComponent(
                    "§c[MotoGP] Impossible de lancer le decompte de reprise."));
            return 0;
        }

        source.sendSuccess(new StringTextComponent("§a[MotoGP] Reprise de §e"
                + GPManager.getCurrentSession().toUpperCase()
                + " §adans §f" + seconds + "s §a(Pit Lane opens in " + seconds + "s)."), true);
        return 1;
    }

    /** /gp restart <seconds> : attente avant la procedure, PAS un nombre de tours. */
    private static int executeFullRestart(CommandSource source, int seconds) {
        String reason = restartRefusal(source);
        if (reason != null) {
            source.sendFailure(new StringTextComponent("§c[MotoGP] " + reason));
            return 0;
        }
        if (!RaceStateManager.INSTANCE.triggerRestartProcedure(seconds)) {
            source.sendFailure(new StringTextComponent(
                    "§c[MotoGP] Le restart n'a pas pu etre initialise. Voir /gp direction status."));
            return 0;
        }
        source.sendSuccess(new StringTextComponent("§a[MotoGP] Procedure COMPLETE lancee : "
                + RaceStateManager.INSTANCE.getTotalLaps() + " tours pour ce segment, " + seconds
                + "s avant ouverture -> SIGHTING_LAP (pitlane ouverte 60s) -> grille -> warm-up -> feux -> RACE."), true);
        return 1;
    }

    private static boolean requireRaceSession(CommandSource source) {
        String session = GPManager.getCurrentSession();
        if (session != null && !session.trim().isEmpty() && RaceStateManager.isRaceSession(session)) return true;
        source.sendFailure(new StringTextComponent(
                "§c[MotoGP] /gp start est réservé aux courses SPR et GPRAC. Séance actuelle : "
                        + session + ". Pour FP1/FP2/PR/Q1/Q2/WUP, utilisez /gp countdown après /gp session <séance>."));
        return false;
    }

    private static boolean requireTimedSession(CommandSource source, String session) {
        if (RaceStateManager.isTimedSession(session)) return true;
        source.sendFailure(new StringTextComponent(
                "§c[MotoGP] /gp countdown est réservé aux séances chronométrées FP1/FP2/PR/Q1/Q2/WUP. "
                        + "Pour SPR/GPRAC, utilisez /gp start."));
        return false;
    }
}

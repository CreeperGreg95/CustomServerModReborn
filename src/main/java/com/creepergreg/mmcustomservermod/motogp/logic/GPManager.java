package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

import java.util.*;

public class GPManager {
    private static final Set<UUID> registeredPilots = new HashSet<>();
    private static final Set<UUID> invitedPilots = new HashSet<>();
    public static Set<UUID> participants() { return new HashSet<>(registeredPilots); }
    public static void restoreParticipants(Set<UUID> ids) { registeredPilots.clear(); registeredPilots.addAll(ids); activePilotsList.clear(); }
    public static void clearAfterServerStop() {
        clearParticipation(); createdGPs.clear(); customPilotNumbers.clear(); simulatedRivalPilots.clear();
        currentCategory="MotoGP"; currentSession="FP1"; currentHashtag=""; hudVisible=false; hudAnimationId=1; towerRequested=false;
    }
    public static boolean isParticipant(UUID id) { return registeredPilots.contains(id); }
    public static void clearParticipation() { registeredPilots.clear(); invitedPilots.clear(); activePilotsList.clear(); }
    private static final List<ServerPlayerEntity> activePilotsList = new ArrayList<>();
    private static final List<String> simulatedRivalPilots = new ArrayList<>();
    private static final List<String> createdGPs = new ArrayList<>();

    private static final Map<String, Integer> customPilotNumbers = new HashMap<>();

    private static String currentCategory = "MotoGP";
    private static String currentSession  = "FP1";
    private static String currentHashtag  = "";

    private static boolean hudVisible   = false;
    private static int hudAnimationId  = 1;
    private static boolean towerRequested = false;

    public static String getCurrentCategory() { return currentCategory; }
    public static String getCurrentSession()  { return currentSession; }
    public static String getCurrentHashtag()  { return currentHashtag; }
    public static boolean isHudVisible()      { return hudVisible; }
    public static int getHudAnimationId()     { return hudAnimationId; }
    public static boolean isTowerRequested()  { return towerRequested; }

    public static Integer getCustomPilotNumber(String playerName) {
        if (playerName == null) return null;
        return customPilotNumbers.get(playerName.toUpperCase());
    }

    public static void setCustomPilotNumber(String playerName, int number, ServerWorld world) {
        if (playerName != null) {
            customPilotNumbers.put(playerName.toUpperCase(), number);
            syncToAllClients();
            if (world != null) {
                GPData.markDirty(world);
            }
        }
    }

    public static Map<String, Integer> getAllCustomPilotNumbers() {
        return customPilotNumbers;
    }

    public static String normalizeSession(String session) { return RaceSessionRules.normalize(session); }

    public static void setCategorySilent(String cat) { currentCategory = cat; }
    public static void setSessionSilent(String sess) { currentSession = normalizeSession(sess); }
    public static void setHashtagSilent(String tag)  { currentHashtag = tag; }
    public static void setHudVisibleSilent(boolean v){ hudVisible = v; }

    /** Ne jamais modifier les singletons avant le chargement NBT du monde. */
    private static void loadBeforeConfiguration() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) GPData.get(server.overworld());
    }

    public static void setCategory(String category) {
        loadBeforeConfiguration();
        if (!java.util.Objects.equals(currentCategory, category)) PenaltyManager.resetAll();
        currentCategory = category;
        SectorManager.resetAllTimings();
        RaceStateManager.INSTANCE.reset();
        syncToAllClients();
    }

    public static void setSession(String session) {
        loadBeforeConfiguration();
        if (session.equalsIgnoreCase("none") || session.equalsIgnoreCase("clear")) {
            currentSession = "";
        } else {
            currentSession = normalizeSession(session);
        }
        SectorManager.resetAllTimings();
        RaceStateManager.INSTANCE.reset();
        syncToAllClients();
    }

    public static void setHashtag(String hashtag) {
        loadBeforeConfiguration();
        if (!hashtag.startsWith("#")) hashtag = "#" + hashtag;
        boolean changed = !hashtag.equalsIgnoreCase(currentHashtag);
        currentHashtag = hashtag;
        if (changed) {
            PenaltyManager.resetAll();
            // Changer de circuit configure une autre course, pas le meme resultat FINISHED.
            RaceStateManager.INSTANCE.reset();
        }
        syncToAllClients();
    }

    public static void setAll(String category, String session, String hashtag) {
        loadBeforeConfiguration();
        String normalizedHashtag = hashtag == null || hashtag.isEmpty() ? currentHashtag
                : (hashtag.startsWith("#") ? hashtag : "#" + hashtag);
        boolean eventChanged = (category != null && !category.isEmpty() && !category.equals(currentCategory))
                || !normalizedHashtag.equalsIgnoreCase(currentHashtag);
        if (eventChanged) PenaltyManager.resetAll();
        if (category != null && !category.isEmpty()) currentCategory = category;
        if (session != null) currentSession = (session.equalsIgnoreCase("none") || session.equalsIgnoreCase("clear")) ? "" : normalizeSession(session);
        if (hashtag != null && !hashtag.isEmpty()) currentHashtag = hashtag.startsWith("#") ? hashtag : "#" + hashtag;

        SectorManager.resetAllTimings();
        RaceStateManager.INSTANCE.reset();
        syncToAllClients();
    }

    public static void selectGP(String gpName, ServerWorld world) {
        loadBeforeConfiguration();
        PenaltyManager.resetAll();
        if (!gpName.startsWith("#")) gpName = "#" + gpName;
        currentHashtag = gpName;
        SectorManager.resetAllTimings();
        RaceStateManager.INSTANCE.reset();
        syncToAllClients();
        if (world != null) {
            GPData.markDirty(world);
        }
    }

    public static void selectGP(String gpName) {
        selectGP(gpName, null);
    }

    public static boolean showHud(ServerWorld world) {
        if (createdGPs.isEmpty()) return false;

        boolean validSelection = false;
        for (String gp : createdGPs) {
            String formatted = gp.startsWith("#") ? gp : "#" + gp;
            if (formatted.equalsIgnoreCase(currentHashtag)) {
                validSelection = true;
                break;
            }
        }

        if (!validSelection) {
            String firstGp = createdGPs.get(0);
            currentHashtag = firstGp.startsWith("#") ? firstGp : "#" + firstGp;
        }

        hudVisible = true;
        hudAnimationId++;
        syncToAllClients();
        if (world != null) {
            GPData.markDirty(world);
        }
        return true;
    }

    /**
     * The session HUD is a server-side broadcast state, not a client-only command.
     * Called when a real race starts or resumes; the next race packet carries it
     * to everyone, including players already connected.
     * /gp hide during an ongoing race is still respected until the next start.
     */
    public static void enableHudForRace(ServerWorld world) {
        if (hudVisible) return;
        hudVisible = true;
        // V24 : auto-affichage silencieux de la course/restart.
        // hudAnimationId est reserve aux commandes MANUELLES /gp show et /gp hide.
        // Le HUD client detecte le changement de visibilite meme sans cet increment.
        if (world != null) GPData.markDirty(world);
    }

    public static void hideHud(ServerWorld world) {
        hudVisible = false;
        hudAnimationId++;
        syncToAllClients();
        if (world != null) {
            GPData.markDirty(world);
        }
    }

    public static void triggerTowerDisplay() {
        towerRequested = true;
        syncToAllClients();
        towerRequested = false;
    }

    public static void syncToAllClients() {
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static void createGP(String gpName, ServerWorld world) {
        if (!createdGPs.contains(gpName)) {
            createdGPs.add(gpName);
            if (currentHashtag.isEmpty() || currentHashtag.equals("#MotoGP")) {
                currentHashtag = gpName.startsWith("#") ? gpName : "#" + gpName;
            }
            if (world != null) {
                GPData.markDirty(world);
            }
            syncToAllClients();
        }
    }

    public static List<String> getCreatedGPs() { return createdGPs; }

    public static void invitePlayerToGP(ServerPlayerEntity player) {
        if (registeredPilots.contains(player.getUUID())) return;
        invitedPilots.add(player.getUUID());
        ITextComponent message = new StringTextComponent("§6[MotoGP] §e Voulez-vous participer au Grand Prix ? ");
        ITextComponent yesBtn = new StringTextComponent("§a§l[OUI] ").setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gp join accept")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new StringTextComponent("Rejoindre"))));
        ITextComponent noBtn = new StringTextComponent("§c§l[NON]").setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/gp join deny")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new StringTextComponent("Refuser"))));
        player.sendMessage(message.copy().append(yesBtn).append(noBtn), player.getUUID());
    }

    public static void handleResponse(ServerPlayerEntity player, boolean accepted) {
        if (accepted && !invitedPilots.remove(player.getUUID())) {
            player.sendMessage(new StringTextComponent("§e[MotoGP] Aucune invitation en attente."), player.getUUID());
            return;
        }
        if (accepted) {
            registeredPilots.add(player.getUUID());
            if (!activePilotsList.contains(player)) activePilotsList.add(player);
            player.sendMessage(new StringTextComponent("§a[MotoGP] Inscription validée !"), player.getUUID());
        } else {
            invitedPilots.remove(player.getUUID());
            registeredPilots.remove(player.getUUID());
            activePilotsList.remove(player);
            player.sendMessage(new StringTextComponent("§c[MotoGP] Inscription refusée."), player.getUUID());
        }
        GPData.markDirty(player.getLevel());
        syncToAllClients();
        BroadcastPresentation.syncTo(player);
    }

    public static void inviteAll(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerList().getPlayers()) invitePlayerToGP(player);
    }

    public static List<String> getRegisteredPilotNames() {
        activePilotsList.clear();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) for (ServerPlayerEntity p : server.getPlayerList().getPlayers())
            if (registeredPilots.contains(p.getUUID())) activePilotsList.add(p);

        activePilotsList.sort((p1, p2) -> {
            int laps1 = RaceStateManager.INSTANCE.getLapsCompleted(p1.getUUID());
            int laps2 = RaceStateManager.INSTANCE.getLapsCompleted(p2.getUUID());
            if (laps1 != laps2) {
                return Integer.compare(laps2, laps1);
            }
            long t1 = SectorManager.getPersonalBestTime(p1.getUUID());
            long t2 = SectorManager.getPersonalBestTime(p2.getUUID());
            return Long.compare(t1, t2);
        });

        List<String> names = new ArrayList<>();
        int pos = 1;
        for (ServerPlayerEntity p : activePilotsList) {
            String badge = SectorManager.getPilotBadge(p.getUUID());
            names.add((pos++) + "  " + p.getName().getString().toUpperCase() + "|" + badge);
        }

        // Ajoute les rivaux de simulation si présents (sans doublon de nom)
        for (String rival : simulatedRivalPilots) {
            boolean alreadyIn = names.stream().anyMatch(n -> {
                String clean = n.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
                return clean.equalsIgnoreCase(rival);
            });
            if (!alreadyIn) {
                names.add((pos++) + "  " + rival.toUpperCase() + "|");
            }
        }

        return names;
    }

    public static void registerPilot(ServerPlayerEntity player) {
        if (player != null && isParticipant(player.getUUID())) {
            registeredPilots.add(player.getUUID());
            if (!activePilotsList.contains(player)) {
                activePilotsList.add(player);
                syncToAllClients();
            }
        }
    }

    // ── GESTION DES PILOTES SIMULÉS (POUR TESTS SOLO) ────────────────────────
    public static void registerPilotNameSilent(String name) {
        if (name == null || name.trim().isEmpty()) return;
        String clean = name.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
        boolean exists = simulatedRivalPilots.stream().anyMatch(s -> s.equalsIgnoreCase(clean));
        if (!exists) {
            simulatedRivalPilots.add(clean);
        }
    }

    public static void clearSimulatedPilotNames() {
        simulatedRivalPilots.clear();
    }

    public static void registerAllOnlinePlayers(net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
            invitePlayerToGP(p);
        }
        syncToAllClients();
    }

    public static void setCircuitFlagCommand(net.minecraft.world.World world, String circuitId, String stateName) {
        try {
            com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity.FlagState state =
                    com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity.FlagState.valueOf(stateName.toUpperCase());

            // /gp flag is an explicit Race Direction override and must be able
            // to display the requested flag even when a higher-priority flag
            // is currently active. Automatic flag changes still use the
            // priority-aware CircuitFlagManager.setCircuitFlag path.
            CircuitFlagManager.forceCircuitFlag(world, circuitId, state);
            syncToAllClients();
        } catch (IllegalArgumentException ignored) {}
    }

    public static void setCustomPilotNumberSilent(String playerName, int number) {
        if (playerName != null) {
            customPilotNumbers.put(playerName.toUpperCase(), number);
        }
    }
}

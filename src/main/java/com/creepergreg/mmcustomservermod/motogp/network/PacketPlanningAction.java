package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketPlanningAction {

    public enum Action {
        START,
        NEXT_PHASE,
        PREV_PHASE,
        TOGGLE_PAUSE,
        ADD_LAP,
        REMOVE_LAP,
        RESET
    }

    private final Action action;
    private final String category;
    private final String gpName;
    private final int laps;
    private final int waitSighting;
    private final int waitGrid;

    private int adminLapOffset = 0; // tours retirés manuellement par un admin

    // Constructeur pour les actions simples (NEXT, PAUSE, RESET...)
    public PacketPlanningAction(Action action) {
        this(action, "MotoGP", "#SanMarinoGP", 20, 60, 120);
    }

    // Constructeur pour START (avec configuration)
    public PacketPlanningAction(Action action, String category, String gpName, int laps, int waitSighting, int waitGrid) {
        this.action = action;
        this.category = category;
        this.gpName = gpName;
        this.laps = laps;
        this.waitSighting = waitSighting;
        this.waitGrid = waitGrid;
    }

    public static void encode(PacketPlanningAction msg, PacketBuffer buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.category);
        buf.writeUtf(msg.gpName);
        buf.writeInt(msg.laps);
        buf.writeInt(msg.waitSighting);
        buf.writeInt(msg.waitGrid);
    }

    public static PacketPlanningAction decode(PacketBuffer buf) {
        return new PacketPlanningAction(
                buf.readEnum(Action.class),
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readInt(),
                buf.readInt(),
                buf.readInt()
        );
    }

    public static void handle(PacketPlanningAction msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraft.entity.player.ServerPlayerEntity sender = ctx.get().getSender();
            if (sender == null || !sender.hasPermissions(2)) return;
            RaceStateManager manager = RaceStateManager.INSTANCE;

            switch (msg.action) {
                case START:
                    if (!com.creepergreg.mmcustomservermod.motogp.logic.RaceSessionRules.validPlanning(msg.category,msg.gpName,msg.laps,msg.waitSighting,msg.waitGrid)) return;
                    String selectedSession = com.creepergreg.mmcustomservermod.motogp.logic.GPManager.getCurrentSession();
                    if (selectedSession == null || selectedSession.trim().isEmpty()
                            || !com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager.isRaceSession(selectedSession)) {
                        sender.displayClientMessage(new net.minecraft.util.text.StringTextComponent(
                                "§c[MotoGP] Le protocole de départ est réservé aux courses SPR/GPRAC. Utilisez /gp countdown pour une séance chronométrée."), false);
                        return;
                    }
                    manager.startPlanning(msg.category, msg.gpName, msg.laps, msg.waitSighting, msg.waitGrid);
                    break;
                case NEXT_PHASE:
                    manager.nextPhase();
                    break;
                case PREV_PHASE:
                    manager.previousPhase();
                    break;
                case TOGGLE_PAUSE:
                    manager.togglePause();
                    break;
                case ADD_LAP:
                    // Ajoute un tour manuellement en cas d'erreur
                    if (manager.getLapsRemaining() < manager.getTotalLaps()) {
                        manager.restoreOneLap();
                    }
                    break;
                case REMOVE_LAP:
                    manager.onLapCrossed();
                    break;
                case RESET:
                    manager.reset();
                    break;
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.PacketSyncRaceState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.network.PacketDistributor;

public class RaceStateManager {

    public static final RaceStateManager INSTANCE = new RaceStateManager();

    private String category = "MotoGP";
    private String gpName = "#SanMarinoGP";
    private RacePhase currentPhase = RacePhase.IDLE;

    private int totalLaps = 20;
    private int lapsRemaining = 20;

    // --- DURÉES PAR DÉFAUT (EN SECONDES) POUR LE MODE AUTOMATIQUE ---
    private int broadcastDurationSec = 8;
    private int waitingSightingSec = 60;
    private int sightingLapDurationSec = 90;
    private int waitingGridSec = 120;
    private int warmUpLapDurationSec = 90;
    private int finishDurationSec = 15;

    private int phaseTimeRemaining = 0;
    private boolean isPaused = false;
    private int tickCounter = 0;

    public void startPlanning(String category, String gpName, int totalLaps, int waitSighting, int waitGrid) {
        this.category = category;
        this.gpName = gpName;
        this.totalLaps = totalLaps;
        this.lapsRemaining = totalLaps;
        this.waitingSightingSec = waitSighting;
        this.waitingGridSec = waitGrid;
        this.isPaused = false;

        setPhase(RacePhase.BROADCAST_START);
    }

    public void nextPhase() {
        switch (currentPhase) {
            case IDLE:
                setPhase(RacePhase.BROADCAST_START);
                break;
            case BROADCAST_START:
                setPhase(RacePhase.WAITING_SIGHTING);
                break;
            case WAITING_SIGHTING:
                setPhase(RacePhase.SIGHTING_LAP);
                break;
            case SIGHTING_LAP:
                setPhase(RacePhase.WAITING_GRID);
                break;
            case WAITING_GRID:
                setPhase(RacePhase.WARMUP_LAP);
                break;
            case WARMUP_LAP:
                this.lapsRemaining = this.totalLaps;
                setPhase(RacePhase.RACE);
                break;
            case RACE:
                setPhase(RacePhase.FINISH);
                break;
            case FINISH:
                setPhase(RacePhase.IDLE);
                break;
        }
    }

    public void previousPhase() {
        RacePhase[] phases = RacePhase.values();
        int prevIndex = Math.max(0, currentPhase.ordinal() - 1);
        setPhase(phases[prevIndex]);
    }

    public void setPhase(RacePhase newPhase) {
        this.currentPhase = newPhase;

        // Attribue le temps automatique correspondant à la phase
        switch (newPhase) {
            case BROADCAST_START:
                this.phaseTimeRemaining = this.broadcastDurationSec;
                break;
            case WAITING_SIGHTING:
                this.phaseTimeRemaining = this.waitingSightingSec;
                break;
            case SIGHTING_LAP:
                this.phaseTimeRemaining = this.sightingLapDurationSec;
                break;
            case WAITING_GRID:
                this.phaseTimeRemaining = this.waitingGridSec;
                break;
            case WARMUP_LAP:
                this.phaseTimeRemaining = this.warmUpLapDurationSec;
                break;
            case RACE:
                this.phaseTimeRemaining = 0; // La course se termine au nombre de tours
                this.lapsRemaining = this.totalLaps;
                break;
            case FINISH:
                this.phaseTimeRemaining = this.finishDurationSec;
                break;
            case IDLE:
                this.phaseTimeRemaining = 0;
                break;
        }

        syncToAll();
    }

    public void onLapCrossed() {
        if (currentPhase != RacePhase.RACE) return;

        if (lapsRemaining > 1) {
            lapsRemaining--;
            syncToAll();
        } else if (lapsRemaining == 1) {
            lapsRemaining = 0;
            setPhase(RacePhase.FINISH);
        }
    }

    public void togglePause() {
        this.isPaused = !this.isPaused;
        syncToAll();
    }

    public void reset() {
        this.currentPhase = RacePhase.IDLE;
        this.lapsRemaining = this.totalLaps;
        this.phaseTimeRemaining = 0;
        this.isPaused = false;
        syncToAll();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || isPaused) return;

        tickCounter++;
        if (tickCounter >= 20) {
            tickCounter = 0;

            // Décompte automatique si la phase a un temps alloué
            if (currentPhase != RacePhase.IDLE && currentPhase != RacePhase.RACE && phaseTimeRemaining > 0) {
                phaseTimeRemaining--;
                syncToAll();

                // Passage automatique fluide à l'étape suivante à 0
                if (phaseTimeRemaining <= 0) {
                    nextPhase();
                }
            }
        }
    }

    public void syncToAll() {
        ModNetwork.CHANNEL.send(
                PacketDistributor.ALL.noArg(),
                new PacketSyncRaceState(category, gpName, currentPhase, totalLaps, lapsRemaining, phaseTimeRemaining, isPaused)
        );
    }

    public RacePhase getCurrentPhase() { return currentPhase; }
    public int getLapsRemaining() { return lapsRemaining; }
    public int getTotalLaps() { return totalLaps; }
    public int getPhaseTimeRemaining() { return phaseTimeRemaining; }
    public boolean isPaused() { return isPaused; }
}
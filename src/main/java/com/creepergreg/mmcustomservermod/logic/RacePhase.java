package com.creepergreg.mmcustomservermod.logic;

public enum RacePhase {
    IDLE("En attente", false),
    BROADCAST_START("Lancement Diffusion", false),
    WAITING_SIGHTING("Attente Sighting Lap", true),
    SIGHTING_LAP("Sighting Lap", false),
    WAITING_GRID("Mise en Grille", true),
    WARMUP_LAP("Warm Up Lap", false),
    RACE("Course en cours", false),
    FINISH("Drapeau à Damier", false);

    private final String displayName;
    private final boolean isTimed; // Vrai si la phase utilise un compte à rebours

    RacePhase(String displayName, boolean isTimed) {
        this.displayName = displayName;
        this.isTimed = isTimed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTimed() {
        return isTimed;
    }
}
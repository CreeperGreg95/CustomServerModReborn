package com.creepergreg.mmcustomservermod.world;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GrandPrixData {
    private String category;       // MotoGP, Moto2, Moto3
    private String shortName;      // ex: #BritishGP
    private String circuitName;    // ex: Silverstone
    private String fullName;       // ex: Red Bull Grand Prix...
    private boolean isAutomatic;   // true = Auto, false = Manuel
    private List<UUID> registeredPilots = new ArrayList<>();

    public GrandPrixData(String category, String shortName, String circuitName, String fullName, boolean isAutomatic) {
        this.category = category;
        this.shortName = shortName;
        this.circuitName = circuitName;
        this.fullName = fullName;
        this.isAutomatic = isAutomatic;
    }

    public String getCategory() { return category; }
    public String getShortName() { return shortName; }
    public String getCircuitName() { return circuitName; }
    public String getFullName() { return fullName; }
    public boolean isAutomatic() { return isAutomatic; }
    public List<UUID> getRegisteredPilots() { return registeredPilots; }
}
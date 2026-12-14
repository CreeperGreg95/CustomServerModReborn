package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.motogp.network.PacketRaceDirectionBanner;
import net.minecraftforge.fml.network.PacketDistributor;

/** Server-side broadcast API for sporting decisions and authorized director bulletins. */
public final class RaceDirectionAnnouncements {
    private RaceDirectionAnnouncements() {}

    private static void send(String authority, String message, int seconds) {
        // No television bulletins while /gp hide is active.
        if (!GPManager.isHudVisible()) return;
        ModNetworkMotoGP.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new PacketRaceDirectionBanner(authority, message, seconds * 20));
    }

    /** Manual 8-second bulletin from an authorized /gp direction message command. */
    public static void customMessage(String message) {
        if (message == null || message.trim().isEmpty() || message.length() > 240) {
            throw new IllegalArgumentException("Invalid Race Direction message");
        }
        send("RACE DIRECTION", message, 8);
    }

    /** Manual 8-second bulletin sent by an authorized /gp stewards message command. */
    public static void stewardsMessage(String message) {
        if (message == null || message.trim().isEmpty() || message.length() > 240) {
            throw new IllegalArgumentException("Invalid Stewards message");
        }
        send("MotoGP STEWARDS", message, 8);
    }

    public static void timedSessionCancelled(String session) {
        String message = "Timed session " + (session == null || session.trim().isEmpty() ? "" : session.trim())
                + " cancelled by Race Direction.";
        ModNetworkMotoGP.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new PacketRaceDirectionBanner("RACE DIRECTION", message, 10 * 20));
    }

    public static void speedLimit(int number, String riderName, int speedBps) {
        send("MotoGP STEWARDS", rider(number, riderName)
                + " : Speed Limit exceeded (" + speedBps + " B/s, limit "
                + RaceSpeedometer.PIT_LIMIT_BPS + " B/s) — 1 LONG LAP PENALTY", 9);
    }

    public static void blackFlag(String riderName, String reason) {
        send("BLACK FLAG", (riderName == null ? "Rider" : riderName)
                + " disqualified — " + (reason == null ? "Wrong direction" : reason), 10);
    }
    public static void llpTrackLimitAttempt(int number, String riderName, int lapsRemaining) {
        send("MotoGP STEWARDS", rider(number, riderName)
                + " : Track limits during LLP — attempt cancelled. " + lapsRemaining
                + " lap(s) remaining to serve the LLP.", 10);
    }
    public static void irregularPitLane(int number, String riderName) {
        send("MotoGP STEWARDS", rider(number, riderName)
                + " : irregular entry/exit in pit lane — 1 LONG LAP PENALTY", 10);
    }

    public static void redFlag() {
        send("RACE DIRECTION", "Race Red-flagged due to an incident on track. More infos soon.", 10);
    }

    public static void restart(int laps, boolean originalStartingGrid, String localTime) {
        if (laps <= 0) throw new IllegalArgumentException("laps must be positive");
        String grid = originalStartingGrid ? "Original starting grid" : "Based on the previous completed lap";
        send("RACE DIRECTION", "Race will be restarted for " + laps + " laps. " + grid
                + ". Restart for " + localTime + " LT", 12);
    }

    public static void warning(int number, String riderName, int warningCount) {
        send("MotoGP STEWARDS", rider(number, riderName) + " : Warning " + warningCount + "/5 - Track Limits", 9);
    }

    public static void longLapAssigned(int number, String riderName, int count) {
        send("MotoGP STEWARDS", rider(number, riderName) + " : " + count + " LONG LAP PENALTY", 9);
    }

    public static void longLapNotServed(int number, String riderName, int count) {
        if (count < 1) throw new IllegalArgumentException("count must be positive");
        send("MotoGP STEWARDS", rider(number, riderName) + " did not comply with LLP : "
                + (count * 3) + " seconds penalty on the finish lap time", 12);
    }

    public static void jumpStart(int number, String riderName) {
        send("MotoGP STEWARDS", rider(number, riderName) + "\nJUMP START - DOUBLE LONG LAP PENALTY", 11);
    }

    private static String rider(int number, String riderName) {
        return "Rider " + (number > 0 ? "#" + number + " " : "") + (riderName == null ? "" : riderName.trim());
    }
}

package com.creepergreg.mmcustomservermod.logic;

import com.google.gson.JsonObject;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.CompletableFuture;

public final class ServiceStatusReporter {
    private static final Logger LOGGER = LogManager.getLogger("MMS-Status");

    private ServiceStatusReporter() {}

    public static void reportAsync(String status, String message) {
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER || !Boolean.parseBoolean(System.getProperty("csm.status.enabled", "true"))) return;
        CompletableFuture.runAsync(() -> sendSync(status, message));
    }

    public static void reportBlocking(String status, String message) {
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER || !Boolean.parseBoolean(System.getProperty("csm.status.enabled", "true"))) return;
        sendSync(status, message);
    }

    private static void sendSync(String status, String message) {
        JsonObject body = new JsonObject();
        body.addProperty("service", "minecraft");
        body.addProperty("status", status);
        body.addProperty("message", message != null ? message : "");

        MmsHttpClient.ApiResult res = MmsHttpClient.post("service_report", body);
        if (!res.isSuccess()) {
            LOGGER.warn("[MMS] Échec service_report ({}) : {}", status, res.getErrorMessage());
        } else {
            LOGGER.info("[MMS] Statut service 'minecraft' mis à jour : {}", status);
        }
    }
}
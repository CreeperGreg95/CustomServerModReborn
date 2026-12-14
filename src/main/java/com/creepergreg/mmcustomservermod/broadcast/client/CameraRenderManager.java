package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.creepergreg.mmcustomservermod.motogp.hud.session.SessionBadgeHud;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.GraphicsFanciness;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

import java.util.*;
import java.lang.reflect.Field;

@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT)
public class CameraRenderManager {

    // ==========================================
    // SWITCH DÉVELOPPEUR : Activer ou non la Timing Tower (false = 100% Direct Live sur le joueur)
    // ==========================================
    public static boolean enableTimingTowerCycle = false;

    public static boolean isRenderingCamera = false;
    // Compatibility with the old, unregistered MixinMainWindow in overlay installs.
    public static Framebuffer activeFbo = null;
    public static BlockPos activeCameraPos = null;
    public static String activeTargetName = "";

    public static final Map<String, List<ClientCameraData>> CIRCUIT_CAMERAS = new HashMap<>();
    private static final Map<String, Framebuffer> CIRCUIT_FBOS = new HashMap<>();
    private static final Map<String, ResourceLocation> CIRCUIT_TEXTURES = new HashMap<>();
    private static final Set<String> VISIBLE_CIRCUITS = new LinkedHashSet<>();
    private static final Set<String> READY_TEXTURES = new HashSet<>();
    private static final Map<String, String> LAST_RENDERED_CAM_ID = new HashMap<>();

    private static ArmorStandEntity dummyCameraEntity = null;
    private static final Logger LOGGER = LogManager.getLogger("CSM Broadcast");
    private static final Field MAIN_RENDER_TARGET_FIELD =
            ObfuscationReflectionHelper.findField(Minecraft.class, "mainRenderTarget");
    private static final long MIN_CAPTURE_INTERVAL = 100_000_000L;
    private static long nextCaptureNanos;
    private static long nextErrorLogNanos;
    private static String lastScheduledCircuit;
    private static Object currentWorld;

    public static class ClientCameraData {
        public final String cameraId;
        public final double x, y, z;
        public final boolean isLiveRegie;
        public final int targetEntityId;
        public final int interestScore;
        public float currentYaw;
        public float currentPitch;

        public ClientCameraData(String cameraId, double x, double y, double z, boolean isLiveRegie, int targetEntityId, int interestScore, float defaultYaw, float defaultPitch) {
            this.cameraId = cameraId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.isLiveRegie = isLiveRegie;
            this.targetEntityId = targetEntityId;
            this.interestScore = interestScore;
            this.currentYaw = defaultYaw;
            this.currentPitch = defaultPitch;
        }
    }

    public static boolean hasActiveCameras(String circuitId) {
        List<ClientCameraData> cams = CIRCUIT_CAMERAS.get(circuitId);
        return cams != null && !cams.isEmpty();
    }

    public static void markCircuitVisible(String circuitId) {
        if (circuitId != null && !circuitId.isEmpty()) {
            VISIBLE_CIRCUITS.add(circuitId);
        }
    }

    /** Read only: a world render may bind and sample this texture, never allocate it. */
    public static ResourceLocation getBroadcastTexture(String circuitId) {
        return READY_TEXTURES.contains(circuitId) ? CIRCUIT_TEXTURES.get(circuitId) : null;
    }

    private static Framebuffer getOrCreateFramebuffer(Minecraft mc, String circuitId) {
        Framebuffer existing = CIRCUIT_FBOS.get(circuitId);
        if (existing != null) return existing;

        // Keep the same aspect ratio as the world projection without changing the main window.
        int width = Math.max(1, mc.getWindow().getWidth());
        int height = Math.max(1, mc.getWindow().getHeight());
        double scale = Math.min(320.0 / width, 240.0 / height);
        Framebuffer fbo = new Framebuffer(Math.max(1, (int) (width * scale)),
                Math.max(1, (int) (height * scale)), true, Minecraft.ON_OSX);
        CIRCUIT_FBOS.put(circuitId, fbo);
        String safeId = circuitId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        ResourceLocation texture = new ResourceLocation("minecraftmodde",
                "broadcast_fbo_" + CIRCUIT_FBOS.size() + "_" + safeId);
        mc.getTextureManager().register(texture, new FboTexture(fbo));
        CIRCUIT_TEXTURES.put(circuitId, texture);
        return fbo;
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!BroadcastRegistries.LIVE_SCREENS_ENABLED) return;
        if (event.phase != TickEvent.Phase.START || isRenderingCamera) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getConnection() == null) return;
        if (currentWorld != mc.level) {
            READY_TEXTURES.clear();
            LAST_RENDERED_CAM_ID.clear();
            lastScheduledCircuit = null;
            currentWorld = mc.level;
        }
        if (VISIBLE_CIRCUITS.isEmpty()) return;

        long now = Util.getNanos();
        if (now < nextCaptureNanos) {
            VISIBLE_CIRCUITS.clear();
            return;
        }

        List<String> visible = new ArrayList<>(VISIBLE_CIRCUITS);
        VISIBLE_CIRCUITS.clear();
        int first = (visible.indexOf(lastScheduledCircuit) + 1) % visible.size();
        int maxDistance = Math.max(16, Math.min(128, (mc.options.renderDistance - 2) * 16));
        nextCaptureNanos = now + MIN_CAPTURE_INTERVAL;

        for (int offset = 0; offset < visible.size(); offset++) {
            String circuitId = visible.get((first + offset) % visible.size());
            ClientCameraData cam = selectBestCameraForPlayer(mc, circuitId, maxDistance * maxDistance);
            if (cam == null) {
                // Keep the last complete frame if the camera chunk is briefly
                // unavailable; dropping it here made connected screens go blank.
                continue;
            }
            lastScheduledCircuit = circuitId;

            boolean isCameraCut = !cam.cameraId.equals(LAST_RENDERED_CAM_ID.get(circuitId));
            LAST_RENDERED_CAM_ID.put(circuitId, cam.cameraId);

            float fov = 55.0f;
            String targetLabel = "";

            if (cam.targetEntityId != -1) {
                Entity target = mc.level.getEntity(cam.targetEntityId);
                if (target != null) {
                    targetLabel = target.getDisplayName().getString();
                    if (target instanceof PlayerEntity) {
                        targetLabel = target.getName().getString();
                    }

                    double tx = MathHelper.lerp(event.renderTickTime, target.xo, target.getX());
                    double ty = MathHelper.lerp(event.renderTickTime, target.yo, target.getY()) + target.getBbHeight() * 0.65D;
                    double tz = MathHelper.lerp(event.renderTickTime, target.zo, target.getZ());

                    Vector3d vel = target.getDeltaMovement();
                    double speedSqr = vel.lengthSqr();
                    if (speedSqr > 0.05D) {
                        double lead = Math.min(2.5D, Math.sqrt(speedSqr) * 3.0D);
                        tx += vel.x * lead;
                        tz += vel.z * lead;
                    }

                    double dx = tx - cam.x;
                    double dy = ty - cam.y;
                    double dz = tz - cam.z;
                    double horizDist = Math.sqrt(dx * dx + dz * dz);

                    float targetYaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
                    float targetPitch = (float) (-(MathHelper.atan2(dy, horizDist) * (180.0 / Math.PI)));

                    if (isCameraCut) {
                        cam.currentYaw = targetYaw;
                        cam.currentPitch = targetPitch;
                    } else {
                        cam.currentYaw = rotLerp(cam.currentYaw, targetYaw, 0.40f);
                        cam.currentPitch = MathHelper.lerp(0.40f, cam.currentPitch, targetPitch);
                    }

                    double dist3D = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    fov = (float) MathHelper.clamp(68.0 - (dist3D * 0.55), 25.0, 68.0);
                }
            }

            activeTargetName = targetLabel;
            long start = Util.getNanos();
            try {
                renderCameraToFbo(circuitId, cam.x, cam.y, cam.z, cam.currentYaw, cam.currentPitch, fov, event.renderTickTime);
                READY_TEXTURES.add(circuitId);
            } catch (RuntimeException exception) {
                READY_TEXTURES.remove(circuitId);
                nextCaptureNanos = Util.getNanos() + 2_000_000_000L;
                if (start >= nextErrorLogNanos) {
                    LOGGER.warn("Camera capture failed for circuit {}", circuitId, exception);
                    nextErrorLogNanos = start + 30_000_000_000L;
                }
            } finally {
                long end = Util.getNanos();
                // Share one budget across all screens and back off when a capture is expensive.
                nextCaptureNanos = Math.max(nextCaptureNanos,
                        Math.max(start + MIN_CAPTURE_INTERVAL, end + 5 * (end - start)));
            }
            break;
        }
    }

    private static ClientCameraData selectBestCameraForPlayer(Minecraft mc, String circuitId, double maxDistSqr) {
        List<ClientCameraData> cams = CIRCUIT_CAMERAS.get(circuitId);
        if (cams == null || cams.isEmpty()) return null;

        ClientCameraData fallbackBest = null;
        int bestScore = Integer.MIN_VALUE;

        for (ClientCameraData cam : cams) {
            if (mc.player.distanceToSqr(cam.x, cam.y, cam.z) > maxDistSqr) continue;
            // The server may advertise cameras beyond the terrain it sent to this client.
            BlockPos cameraBlock = new BlockPos(cam.x, cam.y - 0.5D, cam.z);
            if (!mc.level.hasChunkAt(cameraBlock)) continue;
            if (!(mc.level.getBlockEntity(cameraBlock) instanceof CameraTileEntity)) continue;
            if (cam.isLiveRegie && cam.targetEntityId != -1) return cam;

            int score = cam.interestScore + (cam.targetEntityId != -1 ? 50 : 0);
            if (score > bestScore) {
                bestScore = score;
                fallbackBest = cam;
            }
        }
        return fallbackBest;
    }

    private static void renderCameraToFbo(String circuitId, double x, double y, double z,
                                          float yaw, float pitch, float fov, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        Framebuffer fbo;
        try {
            fbo = getOrCreateFramebuffer(mc, circuitId);
        } finally {
            mc.getMainRenderTarget().bindWrite(true);
        }

        if (dummyCameraEntity == null || dummyCameraEntity.level != mc.level) {
            dummyCameraEntity = new ArmorStandEntity(mc.level, x, y, z);
        }

        float realEyeHeight = dummyCameraEntity.getEyeHeight();
        double radYaw = Math.toRadians(yaw);
        double lensX = x - Math.sin(radYaw) * 0.42D;
        double lensZ = z + Math.cos(radYaw) * 0.42D;
        double entityY = y - realEyeHeight;

        dummyCameraEntity.setPos(lensX, entityY, lensZ);
        dummyCameraEntity.xo = lensX;
        dummyCameraEntity.yo = entityY;
        dummyCameraEntity.zo = lensZ;
        dummyCameraEntity.xOld = lensX;
        dummyCameraEntity.yOld = entityY;
        dummyCameraEntity.zOld = lensZ;

        dummyCameraEntity.yRot = yaw;
        dummyCameraEntity.yRotO = yaw;
        dummyCameraEntity.yHeadRot = yaw;
        dummyCameraEntity.yHeadRotO = yaw;
        dummyCameraEntity.yBodyRot = yaw;
        dummyCameraEntity.yBodyRotO = yaw;
        dummyCameraEntity.xRot = pitch;
        dummyCameraEntity.xRotO = pitch;

        Entity originalCam = mc.getCameraEntity();
        Framebuffer originalMainTarget = mc.getMainRenderTarget();
        boolean originalBobView = mc.options.bobView;
        PointOfView originalPov = mc.options.getCameraType();
        GraphicsFanciness originalGraphics = mc.options.graphicsMode;

        isRenderingCamera = true;
        activeCameraPos = new BlockPos(Math.floor(x), Math.floor(y - 0.5D), Math.floor(z));

        boolean projectionPushed = false;
        boolean modelViewPushed = false;
        try {
            // Put every GL setup call under the cleanup block. A failed camera
            // capture must never leave the normal player HUD/hand disabled.
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.pushMatrix();
            projectionPushed = true;
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.pushMatrix();
            modelViewPushed = true;
            RenderSystem.loadIdentity();
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableTexture();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.enableAlphaTest();
            RenderSystem.alphaFunc(GL11.GL_GREATER, 0.1F);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();

            mc.options.bobView = false;
            mc.options.setCameraType(PointOfView.FIRST_PERSON);
            // Fabulous composites into targets owned by the main view.
            if (originalGraphics == GraphicsFanciness.FABULOUS) {
                mc.options.graphicsMode = GraphicsFanciness.FANCY;
            }
            // cameraEntity is public in 1.16.5. Set the field directly so the
            // capture does not invoke vanilla post-effect/shader resets.
            mc.cameraEntity = dummyCameraEntity;
            // Some vanilla world-render passes rebind Minecraft's main target
            // mid-frame. Make that target the camera FBO for this capture so
            // the terrain, sky and entities all land in the broadcast texture.
            setMainRenderTarget(mc, fbo);

            fbo.clear(Minecraft.ON_OSX);
            fbo.bindWrite(true);

            long cycleTimeMs = 25_000L;
            long towerDurationMs = 20_000L;
            long elapsedInCycle = System.currentTimeMillis() % cycleTimeMs;

            // Si le switch est activé ET qu'on est dans la tranche horaire, on affiche la Timing Tower. Sinon, 100% Direct Live 3D !
            if (enableTimingTowerCycle && elapsedInCycle >= towerDurationMs) {
                RenderSystem.matrixMode(GL11.GL_PROJECTION);
                RenderSystem.pushMatrix();
                RenderSystem.loadIdentity();
                RenderSystem.ortho(0.0D, 426.0D, 240.0D, 0.0D, 1000.0D, 3000.0D);

                RenderSystem.matrixMode(GL11.GL_MODELVIEW);
                RenderSystem.pushMatrix();
                RenderSystem.loadIdentity();
                RenderSystem.translatef(0.0F, 0.0F, -2000.0F);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableDepthTest();

                MatrixStack ms = new MatrixStack();
                new SessionBadgeHud().render(ms, mc, mc.font, partialTicks);

                RenderSystem.enableDepthTest();
                RenderSystem.disableBlend();
                RenderSystem.matrixMode(GL11.GL_PROJECTION);
                RenderSystem.popMatrix();
                RenderSystem.matrixMode(GL11.GL_MODELVIEW);
                RenderSystem.popMatrix();
            } else {
                // Rendu 3D pur de la piste + Badge LIVE discret en haut
                renderBroadcastWorld(mc, fbo, fov, partialTicks, y);
                fbo.bindWrite(true);
                render2DBroadcastHud(mc, fbo);
            }

            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);

            fbo.unbindWrite();
        } finally {
            try {
                if (modelViewPushed) {
                    RenderSystem.matrixMode(GL11.GL_MODELVIEW);
                    RenderSystem.popMatrix();
                }
                if (projectionPushed) {
                    RenderSystem.matrixMode(GL11.GL_PROJECTION);
                    RenderSystem.popMatrix();
                }
                RenderSystem.matrixMode(GL11.GL_MODELVIEW);
                RenderSystem.colorMask(true, true, true, true);
                setMainRenderTarget(mc, originalMainTarget);
                mc.cameraEntity = originalCam;
                mc.options.bobView = originalBobView;
                mc.options.setCameraType(originalPov);
                mc.options.graphicsMode = originalGraphics;
            } finally {
                activeCameraPos = null;
                isRenderingCamera = false;
                originalMainTarget.bindWrite(true);
            }
        }
    }

    private static void renderBroadcastWorld(Minecraft mc, Framebuffer fbo, float fov,
                                             float partialTicks, double lensY) {
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        camera.setup(mc.level, dummyCameraEntity, false, false, partialTicks);
        // ActiveRenderInfo retains the main view's smoothed eye height.
        Vector3d initialEye = camera.getPosition();
        double correctedY = dummyCameraEntity.getY() + lensY - initialEye.y;
        dummyCameraEntity.setPos(initialEye.x, correctedY, initialEye.z);
        dummyCameraEntity.yo = correctedY;
        dummyCameraEntity.yOld = correctedY;
        camera.setup(mc.level, dummyCameraEntity, false, false, partialTicks);

        MatrixStack view = new MatrixStack();
        view.mulPose(Vector3f.XP.rotationDegrees(camera.getXRot()));
        view.mulPose(Vector3f.YP.rotationDegrees(camera.getYRot() + 180.0F));
        Matrix4f projection = Matrix4f.perspective(fov, (float) fbo.viewWidth / fbo.viewHeight,
                0.05F, Math.max(128.0F, mc.options.renderDistance * 64.0F));
        mc.gameRenderer.resetProjectionMatrix(projection);

        // Call the world pass directly. GameRenderer also dispatches viewport overlays
        // from other mods, some positioned relative to the player's own viewpoint.
        mc.getProfiler().push("broadcast_world");
        try {
            mc.levelRenderer.renderLevel(view, partialTicks, Util.getNanos(), false,
                    camera, mc.gameRenderer, mc.gameRenderer.lightTexture(), projection);
        } finally {
            mc.getProfiler().pop();
        }

        // Forge 1.16.5 skips the local player in the world entity loop when
        // ActiveRenderInfo points to a different entity. Draw only that player here.
        PlayerEntity player = mc.player;
        Vector3d eye = camera.getPosition();
        if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(eye) <= 64.0D * 64.0D) {
            fbo.bindWrite(true);
            RenderHelper.setupLevel(view.last().pose());
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            double x = MathHelper.lerp(partialTicks, player.xOld, player.getX()) - eye.x;
            double y = MathHelper.lerp(partialTicks, player.yOld, player.getY()) - eye.y;
            double z = MathHelper.lerp(partialTicks, player.zOld, player.getZ()) - eye.z;
            float yaw = rotLerp(player.yRotO, player.yRot, partialTicks);
            int light = mc.getEntityRenderDispatcher().getPackedLightCoords(player, partialTicks);
            mc.getEntityRenderDispatcher().render(player, x, y, z, yaw, partialTicks, view,
                    mc.renderBuffers().bufferSource(), light);
            mc.renderBuffers().bufferSource().endBatch();
        }
    }

    private static void render2DBroadcastHud(Minecraft mc, Framebuffer fbo) {
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.ortho(0.0D, fbo.viewWidth, fbo.viewHeight, 0.0D, 1000.0D, 3000.0D);

        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.translatef(0.0F, 0.0F, -2000.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        MatrixStack ms = new MatrixStack();

        net.minecraft.util.text.StringTextComponent live = new net.minecraft.util.text.StringTextComponent("LIVE");
        live.setStyle(net.minecraft.util.text.Style.EMPTY.withFont(com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils.FONT_GP));
        String label = (activeTargetName != null && !activeTargetName.isEmpty()) ? activeTargetName : "TRACK";
        net.minecraft.util.text.StringTextComponent target = new net.minecraft.util.text.StringTextComponent(label);
        target.setStyle(net.minecraft.util.text.Style.EMPTY.withFont(com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils.FONT_SESSION));
        float preferredScale = Math.max(1.25f, Math.min(1.6f, fbo.viewWidth / 800f));
        float liveScale = Math.max(1f, Math.min(fbo.viewWidth / 112f, preferredScale));
        ms.scale(liveScale, liveScale, 1f);
        int badgeWidth = Math.max(90, Math.min((int)(fbo.viewWidth / liveScale) - 12, mc.font.width(target) + 22));
        AbstractGui.fill(ms, 6, 6, 6 + badgeWidth, 31, 0xDD121418);
        AbstractGui.fill(ms, 6, 6, 9, 31, 0xFFE10600);
        AbstractGui.fill(ms, 13, 11, 16, 14, 0xFFE10600);
        mc.font.draw(ms, live, 21, 9, 0xFFFFFF);
        ms.pushPose(); ms.translate(13, 21, 0);
        float labelScale = Math.min(1F, (badgeWidth - 14F) / Math.max(1, mc.font.width(target)));
        ms.scale(labelScale,labelScale,1); mc.font.draw(ms,target,0,0,0xFFEED36A); ms.popPose();

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();

        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    private static void setMainRenderTarget(Minecraft mc, Framebuffer target) {
        try {
            MAIN_RENDER_TARGET_FIELD.set(mc, target);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Unable to switch camera framebuffer", exception);
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        BroadcastEndScreenManager.reset();
        isRenderingCamera = false;
        activeCameraPos = null;
        dummyCameraEntity = null;
        VISIBLE_CIRCUITS.clear();
        CIRCUIT_CAMERAS.clear();
        LAST_RENDERED_CAM_ID.clear();
        READY_TEXTURES.clear();
        currentWorld = null;
        lastScheduledCircuit = null;
        nextCaptureNanos = 0;
        nextErrorLogNanos = 0;
        for (Framebuffer fbo : CIRCUIT_FBOS.values()) {
            if (fbo != null) {
                fbo.destroyBuffers();
            }
        }
        CIRCUIT_FBOS.clear();
        CIRCUIT_TEXTURES.clear();
        ScreenTileEntity.CLIENT_SCREENS.clear();
        CameraTileEntity.CLIENT_CAMERAS.clear();
    }

    private static float rotLerp(float current, float target, float factor) {
        float diff = MathHelper.wrapDegrees(target - current);
        return current + diff * factor;
    }

}

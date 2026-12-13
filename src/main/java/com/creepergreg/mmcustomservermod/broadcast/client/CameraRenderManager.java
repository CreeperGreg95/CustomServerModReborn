package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.creepergreg.mmcustomservermod.motogp.hud.session.SessionBadgeHud;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

import java.util.*;

@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT)
public class CameraRenderManager {

    // ==========================================
    // SWITCH DÉVELOPPEUR : Activer ou non la Timing Tower (false = 100% Direct Live sur le joueur)
    // ==========================================
    public static boolean enableTimingTowerCycle = false;

    public static boolean isRenderingCamera = false;
    public static Framebuffer activeFbo = null;
    public static float activeCameraFov = 45.0f;
    public static BlockPos activeCameraPos = null;
    public static String activeTargetName = "";

    public static final Map<String, List<ClientCameraData>> CIRCUIT_CAMERAS = new HashMap<>();
    private static final Map<String, Framebuffer> CIRCUIT_FBOS = new HashMap<>();
    private static final Map<String, ResourceLocation> CIRCUIT_TEXTURES = new HashMap<>();
    private static final Set<String> VISIBLE_CIRCUITS = new HashSet<>();
    private static final Map<String, String> LAST_RENDERED_CAM_ID = new HashMap<>();

    private static ArmorStandEntity dummyCameraEntity = null;
    private static long lastRenderTimeNanos = 0L;

    private static int fboWidth = 320;
    private static int fboHeight = 180;
    private static int targetFps = 15;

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

    public static void detectGpuProfile() {
        String gpu = GL11.glGetString(GL11.GL_RENDERER);
        if (gpu != null && gpu.toLowerCase(Locale.ROOT).contains("intel")) {
            fboWidth = 320;
            fboHeight = 180;
            targetFps = 15;
        } else if (gpu != null && (gpu.contains("RTX") || gpu.contains("RX 6") || gpu.contains("RX 7"))) {
            fboWidth = 1280;
            fboHeight = 720;
            targetFps = 30;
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

    public static ResourceLocation getBroadcastTexture(String circuitId) {
        if (circuitId == null || circuitId.isEmpty()) return null;

        if (!CIRCUIT_TEXTURES.containsKey(circuitId)) {
            Framebuffer fbo = CIRCUIT_FBOS.computeIfAbsent(circuitId,
                    id -> new Framebuffer(fboWidth, fboHeight, true, Minecraft.ON_OSX));
            String safeId = circuitId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            ResourceLocation resLoc = new ResourceLocation("minecraftmodde", "broadcast_fbo_" + safeId);
            Minecraft.getInstance().getTextureManager().register(resLoc, new FboTexture(fbo));
            CIRCUIT_TEXTURES.put(circuitId, resLoc);
        }
        return CIRCUIT_TEXTURES.get(circuitId);
    }

    public static double getMaxAllowedDistance() {
        int renderDistBlocks = (Minecraft.getInstance().options.renderDistance - 2) * 16;
        return Math.max(32.0D, Math.min(400.0D, renderDistBlocks));
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || isRenderingCamera) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getConnection() == null || VISIBLE_CIRCUITS.isEmpty()) return;

        long now = Util.getNanos();
        long frameIntervalNanos = 1_000_000_000L / targetFps;
        if (now - lastRenderTimeNanos < frameIntervalNanos) return;
        lastRenderTimeNanos = now;

        List<String> circuitsToRender = new ArrayList<>(VISIBLE_CIRCUITS);
        VISIBLE_CIRCUITS.clear();

        double maxDistSqr = Math.pow(getMaxAllowedDistance(), 2);

        for (String circuitId : circuitsToRender) {
            ClientCameraData cam = selectBestCameraForPlayer(mc, circuitId, maxDistSqr);
            if (cam == null) continue;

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
            renderCameraToFbo(circuitId, cam.x, cam.y, cam.z, cam.currentYaw, cam.currentPitch, fov, event.renderTickTime);
        }
    }

    private static ClientCameraData selectBestCameraForPlayer(Minecraft mc, String circuitId, double maxDistSqr) {
        List<ClientCameraData> cams = CIRCUIT_CAMERAS.get(circuitId);
        if (cams == null || cams.isEmpty()) return null;

        ClientCameraData fallbackBest = null;
        int bestScore = Integer.MIN_VALUE;

        for (ClientCameraData cam : cams) {
            if (mc.player.distanceToSqr(cam.x, cam.y, cam.z) > maxDistSqr) continue;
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
        getBroadcastTexture(circuitId);
        Framebuffer fbo = CIRCUIT_FBOS.get(circuitId);
        if (fbo == null) return;

        if (dummyCameraEntity == null || dummyCameraEntity.level != mc.level) {
            dummyCameraEntity = new ArmorStandEntity(mc.level, x, y, z);
        }

        float realEyeHeight = mc.player != null ? mc.player.getEyeHeight() : 1.62F;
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
        boolean originalBobView = mc.options.bobView;
        PointOfView originalPov = mc.options.getCameraType();

        isRenderingCamera = true;
        activeFbo = fbo;
        activeCameraFov = fov;
        activeCameraPos = new BlockPos(Math.floor(x), Math.floor(y - 0.5D), Math.floor(z));

        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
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

        try {
            mc.options.bobView = false;
            mc.options.setCameraType(PointOfView.FIRST_PERSON);
            mc.setCameraEntity(dummyCameraEntity);
            mc.gameRenderer.lightTexture().updateLightTexture(partialTicks);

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
                mc.gameRenderer.renderLevel(partialTicks, Util.getNanos(), new MatrixStack());
                mc.renderBuffers().bufferSource().endBatch();
                render2DBroadcastHud(mc, fbo);
            }

            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);

            fbo.unbindWrite();
        } finally {
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.popMatrix();

            mc.setCameraEntity(originalCam);
            mc.options.bobView = originalBobView;
            mc.options.setCameraType(originalPov);
            activeFbo = null;
            activeCameraPos = null;
            isRenderingCamera = false;
            mc.getMainRenderTarget().bindWrite(true);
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

    @SubscribeEvent
    public static void onRenderCameraPlayer(RenderWorldLastEvent event) {
        if (!isRenderingCamera) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (activeFbo != null) activeFbo.bindWrite(true);

        Vector3d camPos = mc.gameRenderer.getMainCamera().getPosition();
        MatrixStack ms = event.getMatrixStack();
        float pt = event.getPartialTicks();

        RenderHelper.setupLevel(ms.last().pose());
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableTexture();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        IRenderTypeBuffer.Impl buffer = mc.renderBuffers().bufferSource();
        double maxEntityDistSqr = 128.0D * 128.0D;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == null || !entity.isAlive() || entity == dummyCameraEntity) continue;
            if (entity.distanceToSqr(camPos) > maxEntityDistSqr) continue;

            double ex = MathHelper.lerp(pt, entity.xo, entity.getX());
            double ey = MathHelper.lerp(pt, entity.yo, entity.getY());
            double ez = MathHelper.lerp(pt, entity.zo, entity.getZ());
            float eYaw = MathHelper.lerp(pt, entity.yRotO, entity.yRot);

            int light = mc.getEntityRenderDispatcher().getPackedLightCoords(entity, pt);
            mc.getEntityRenderDispatcher().render(entity, ex - camPos.x, ey - camPos.y, ez - camPos.z, eYaw, pt, ms, buffer, light);
        }

        for (TileEntity te : mc.level.blockEntityList) {
            if (te == null || te.isRemoved()) continue;
            BlockPos pos = te.getBlockPos();
            if (camPos.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > maxEntityDistSqr) continue;

            ms.pushPose();
            ms.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            TileEntityRendererDispatcher.instance.render(te, pt, ms, buffer);
            ms.popPose();
        }

        for (ScreenTileEntity screen : ScreenTileEntity.CLIENT_SCREENS) {
            if (screen == null || screen.isRemoved()) continue;
            BlockPos pos = screen.getBlockPos();
            if (camPos.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > maxEntityDistSqr) continue;

            ms.pushPose();
            ms.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            TileEntityRendererDispatcher.instance.render(screen, pt, ms, buffer);
            ms.popPose();
        }

        for (CameraTileEntity otherCam : CameraTileEntity.CLIENT_CAMERAS) {
            if (otherCam == null || otherCam.isRemoved()) continue;
            BlockPos pos = otherCam.getBlockPos();
            if (pos.equals(activeCameraPos)) continue;
            if (camPos.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > maxEntityDistSqr) continue;

            ms.pushPose();
            ms.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            TileEntityRendererDispatcher.instance.render(otherCam, pt, ms, buffer);
            ms.popPose();
        }

        buffer.endBatch();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        BroadcastEndScreenManager.reset();
        isRenderingCamera = false;
        activeFbo = null;
        activeCameraPos = null;
        dummyCameraEntity = null;
        VISIBLE_CIRCUITS.clear();
        CIRCUIT_CAMERAS.clear();
        LAST_RENDERED_CAM_ID.clear();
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

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (isRenderingCamera) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFovModifier(EntityViewRenderEvent.FOVModifier event) {
        if (isRenderingCamera) event.setFOV(activeCameraFov);
    }
}
package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.blocks.TrackLightBlock;
import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;
import org.lwjgl.opengl.GL11;

public class TrackLightRenderer extends TileEntityRenderer<TrackLightTileEntity> {

    private static final float[] LIGHT_X = {-0.34f, -0.17f, 0.0f, 0.17f, 0.34f};
    private static final float LIGHT_RADIUS = 0.055f;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final String HIGHWAY_POLE_ID = "mmcustomservermod:highway_pole";

    private static final float SHADE_TOP    = 1.15f;
    private static final float SHADE_FRONT  = 1.00f;
    private static final float SHADE_SIDES  = 0.85f;
    private static final float SHADE_BACK   = 0.75f;
    private static final float SHADE_BOTTOM = 0.60f;

    private static class CustomRenderTypes extends RenderType {
        public CustomRenderTypes(String name, VertexFormat format, int drawMode, int bufferSize, boolean useDelegate, boolean needsSorting, Runnable setupTask, Runnable clearTask) {
            super(name, format, drawMode, bufferSize, useDelegate, needsSorting, setupTask, clearTask);
        }

        public static final RenderType COLOR_RENDER_TYPE = create(
                "track_light_color",
                DefaultVertexFormats.POSITION_COLOR_LIGHTMAP,
                GL11.GL_QUADS,
                256,
                false,
                true,
                State.builder()
                        .setShadeModelState(SMOOTH_SHADE)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false)
        );
    }

    public TrackLightRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(TrackLightTileEntity te, float partialTicks, MatrixStack ms, IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {
        TrackLightTileEntity.LightState state = te.getCurrentState();
        Direction dir = Direction.NORTH;
        float mountMaxY = 0.0f;
        boolean isHighway = false;

        if (te.hasLevel()) {
            BlockState blockState = te.getBlockState();
            if (blockState != null && blockState.hasProperty(TrackLightBlock.FACING)) {
                dir = blockState.getValue(TrackLightBlock.FACING);
            }
            mountMaxY = calculateMountHeight(te);
            isHighway = isHighwayPole(te);
        }

        mountMaxY /= te.getScale();
        float barWidth = isHighway ? 0.045f : 0.025f;

        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        ms.scale(te.getScale(), te.getScale(), te.getScale());
        ms.mulPose(Vector3f.YP.rotationDegrees(-dir.toYRot()));

        IVertexBuilder vb = buffer.getBuffer(CustomRenderTypes.COLOR_RENDER_TYPE);

        if (mountMaxY > 0.15f) {
            drawBox(ms, vb, -0.36f - barWidth, 0.15f, -0.12f, -0.31f + barWidth, mountMaxY, -0.05f, 50, 52, 56, combinedLight);
            drawBox(ms, vb,  0.31f - barWidth, 0.15f, -0.12f,  0.36f + barWidth, mountMaxY, -0.05f, 50, 52, 56, combinedLight);
            drawBox(ms, vb, -0.38f - barWidth, mountMaxY - 0.04f, -0.14f, -0.29f + barWidth, mountMaxY, -0.03f, 75, 78, 85, combinedLight);
            drawBox(ms, vb,  0.29f - barWidth, mountMaxY - 0.04f, -0.14f,  0.38f + barWidth, mountMaxY, -0.03f, 75, 78, 85, combinedLight);
            drawBox(ms, vb, -0.37f - barWidth, mountMaxY - 0.06f, -0.13f, -0.30f + barWidth, mountMaxY - 0.04f, -0.04f, 160, 165, 175, combinedLight);
            drawBox(ms, vb,  0.30f - barWidth, mountMaxY - 0.06f, -0.13f,  0.37f + barWidth, mountMaxY - 0.04f, -0.04f, 160, 165, 175, combinedLight);
        }

        drawBox(ms, vb, -0.36f, -0.15f, -0.12f, -0.31f, 0.15f, -0.05f, 50, 52, 56, combinedLight);
        drawBox(ms, vb,  0.31f, -0.15f, -0.12f,  0.36f, 0.15f, -0.05f, 50, 52, 56, combinedLight);
        drawBox(ms, vb, -0.31f, -0.02f, -0.10f,  0.31f, 0.02f, -0.06f, 40, 42, 46, combinedLight);
        drawBox(ms, vb, -0.37f,  0.08f, -0.13f, -0.30f,  0.12f, -0.11f, 160, 165, 175, combinedLight);
        drawBox(ms, vb, -0.37f, -0.12f, -0.13f, -0.30f, -0.08f, -0.11f, 160, 165, 175, combinedLight);
        drawBox(ms, vb,  0.30f,  0.08f, -0.13f,  0.37f,  0.12f, -0.11f, 160, 165, 175, combinedLight);
        drawBox(ms, vb,  0.30f, -0.12f, -0.13f,  0.37f, -0.08f, -0.11f, 160, 165, 175, combinedLight);

        drawBox(ms, vb, -0.47f, -0.14f, -0.05f, 0.47f, 0.14f, 0.05f, 24, 25, 28, combinedLight);
        drawBox(ms, vb, -0.46f,  0.135f, -0.045f, 0.46f, 0.155f, 0.045f, 38, 40, 44, combinedLight);
        drawBox(ms, vb, -0.46f, -0.155f, -0.045f, 0.46f, -0.135f, 0.045f, 38, 40, 44, combinedLight);
        drawBox(ms, vb, -0.472f, -0.13f, -0.04f, -0.462f, 0.13f, 0.048f, 255, 190, 0, combinedLight);
        drawBox(ms, vb,  0.462f, -0.13f, -0.04f,  0.472f, 0.13f, 0.048f, 255, 190, 0, combinedLight);
        drawQuad(ms, vb, -0.455f, -0.125f, 0.455f, 0.125f, 0.051f, 12, 12, 14, 255, combinedLight);

        for (int i = 0; i < 5; i++) {
            float cx = LIGHT_X[i];
            boolean lit = isLightOn(state, i);
            int[] rgb = getLightColor(state, lit);
            int lightLevel = lit ? FULL_BRIGHT : combinedLight;
            drawBox(ms, vb, cx - 0.065f, 0.065f, 0.05f, cx + 0.065f, 0.075f, 0.13f, 18, 19, 21, combinedLight);
            drawBox(ms, vb, cx - 0.065f, -0.055f, 0.05f, cx - 0.055f, 0.065f, 0.12f, 18, 19, 21, combinedLight);
            drawBox(ms, vb, cx + 0.055f, -0.055f, 0.05f, cx + 0.065f, 0.065f, 0.12f, 18, 19, 21, combinedLight);
            if (lit) drawQuad(ms, vb, cx - 0.054f, 0.064f, cx + 0.054f, 0.064f, 0.09f, rgb[0], rgb[1], rgb[2], 90, FULL_BRIGHT);
            drawQuad(ms, vb, cx - LIGHT_RADIUS - 0.008f, -LIGHT_RADIUS - 0.008f, cx + LIGHT_RADIUS + 0.008f, LIGHT_RADIUS + 0.008f, 0.052f, 32, 33, 36, 255, combinedLight);
            drawQuad(ms, vb, cx - LIGHT_RADIUS, -LIGHT_RADIUS, cx + LIGHT_RADIUS, LIGHT_RADIUS, 0.053f, lit ? Math.max(0, rgb[0] - 80) : rgb[0], lit ? Math.max(0, rgb[1] - 80) : rgb[1], lit ? Math.max(0, rgb[2] - 80) : rgb[2], 255, lightLevel);
            float subOffset = 0.022f; float subRadius = 0.012f;
            drawLedDot(ms, vb, cx - subOffset, 0, subRadius, rgb, lit, lightLevel);
            drawLedDot(ms, vb, cx + subOffset, 0, subRadius, rgb, lit, lightLevel);
            drawLedDot(ms, vb, cx, -subOffset, subRadius, rgb, lit, lightLevel);
            drawLedDot(ms, vb, cx, subOffset, subRadius, rgb, lit, lightLevel);
            drawLedDot(ms, vb, cx, 0, 0.018f, rgb, lit, lightLevel);
            if (lit) {
                drawQuad(ms, vb, cx - 0.010f, -0.010f, cx + 0.010f, 0.010f, 0.056f, Math.min(255, rgb[0] + 120), Math.min(255, rgb[1] + 120), Math.min(255, rgb[2] + 120), 255, FULL_BRIGHT);
                drawQuad(ms, vb, cx - LIGHT_RADIUS + 0.005f, -LIGHT_RADIUS + 0.005f, cx + LIGHT_RADIUS - 0.005f, LIGHT_RADIUS - 0.005f, 0.057f, rgb[0], rgb[1], rgb[2], 140, FULL_BRIGHT);
            } else {
                drawQuad(ms, vb, cx - LIGHT_RADIUS + 0.012f, LIGHT_RADIUS - 0.028f, cx - LIGHT_RADIUS + 0.028f, LIGHT_RADIUS - 0.012f, 0.055f, 255, 255, 255, 60, combinedLight);
            }
        }
        ms.popPose();
    }

    private float calculateMountHeight(TrackLightTileEntity te) {
        BlockPos pos = te.getBlockPos();
        for (int i = 1; i <= 3; i++) {
            BlockPos checkPos = pos.above(i);
            BlockState state = te.getLevel().getBlockState(checkPos);
            if (!state.isAir()) return (i - 1) + (isHighwayPole(te) ? 0.85f : 0.5f);
        }
        return 0.0f;
    }

    private boolean isHighwayPole(TrackLightTileEntity te) {
        if (!te.hasLevel()) return false;
        BlockState state = te.getLevel().getBlockState(te.getBlockPos().above());
        return state.getBlock().getRegistryName() != null && state.getBlock().getRegistryName().toString().equals(HIGHWAY_POLE_ID);
    }

    private void drawLedDot(MatrixStack ms, IVertexBuilder vb, float x, float y, float r, int[] rgb, boolean lit, int light) {
        drawQuad(ms, vb, x - r, y - r, x + r, y + r, 0.054f, lit ? rgb[0] : Math.min(255, rgb[0] + 15), lit ? rgb[1] : Math.min(255, rgb[1] + 15), lit ? rgb[2] : Math.min(255, rgb[2] + 15), 255, light);
    }

    private boolean isLightOn(TrackLightTileEntity.LightState state, int index) {
        switch (state) {
            case START_1: return index == 0;
            case START_2: return index <= 1;
            case START_3: return index <= 2;
            case START_4: return index <= 3;
            case START_5: return index <= 4;
            case GREEN: case RED_FIXED: return true;
            case YELLOW_FLASHING: return (System.currentTimeMillis() / 200) % 2 == 0;
            default: return false;
        }
    }

    private int[] getLightColor(TrackLightTileEntity.LightState state, boolean lit) {
        if (!lit) return state == TrackLightTileEntity.LightState.GREEN ? new int[]{8, 28, 12} : state == TrackLightTileEntity.LightState.YELLOW_FLASHING ? new int[]{32, 24, 6} : new int[]{28, 8, 8};
        switch (state) {
            case GREEN: return new int[]{0, 255, 65};
            case YELLOW_FLASHING: return new int[]{255, 195, 0};
            case RED_FIXED: return new int[]{255, 15, 15};
            default: return new int[]{255, 25, 25};
        }
    }

    private void drawQuad(MatrixStack ms, IVertexBuilder vb, float x1, float y1, float x2, float y2, float z, int r, int g, int b, int a, int light) {
        Matrix4f mat = ms.last().pose();
        vb.vertex(mat, x1, y1, z).color(r, g, b, a).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z).color(r, g, b, a).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z).color(r, g, b, a).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z).color(r, g, b, a).uv2(light).endVertex();
    }

    private void drawBox(MatrixStack ms, IVertexBuilder vb, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int light) {
        Matrix4f mat = ms.last().pose();
        int rf = shade(r, SHADE_FRONT), gf = shade(g, SHADE_FRONT), bf = shade(b, SHADE_FRONT);
        vb.vertex(mat, x1, y1, z2).color(rf, gf, bf, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z2).color(rf, gf, bf, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z2).color(rf, gf, bf, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z2).color(rf, gf, bf, 255).uv2(light).endVertex();
        int rba = shade(r, SHADE_BACK), gba = shade(g, SHADE_BACK), bba = shade(b, SHADE_BACK);
        vb.vertex(mat, x2, y1, z1).color(rba, gba, bba, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y1, z1).color(rba, gba, bba, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z1).color(rba, gba, bba, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z1).color(rba, gba, bba, 255).uv2(light).endVertex();
        int rt = shade(r, SHADE_TOP), gt = shade(g, SHADE_TOP), bt = shade(b, SHADE_TOP);
        vb.vertex(mat, x1, y2, z2).color(rt, gt, bt, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z2).color(rt, gt, bt, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z1).color(rt, gt, bt, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z1).color(rt, gt, bt, 255).uv2(light).endVertex();
        int rbo = shade(r, SHADE_BOTTOM), gbo = shade(g, SHADE_BOTTOM), bbo = shade(b, SHADE_BOTTOM);
        vb.vertex(mat, x1, y1, z1).color(rbo, gbo, bbo, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z1).color(rbo, gbo, bbo, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z2).color(rbo, gbo, bbo, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y1, z2).color(rbo, gbo, bbo, 255).uv2(light).endVertex();
        int rs = shade(r, SHADE_SIDES), gs = shade(g, SHADE_SIDES), bs = shade(b, SHADE_SIDES);
        vb.vertex(mat, x1, y1, z1).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y1, z2).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z2).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x1, y2, z1).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z2).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y1, z1).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z1).color(rs, gs, bs, 255).uv2(light).endVertex();
        vb.vertex(mat, x2, y2, z2).color(rs, gs, bs, 255).uv2(light).endVertex();
    }

    private static int shade(int c, float factor) {
        return Math.min(255, Math.max(0, Math.round(c * factor)));
    }
    @Override
    public boolean shouldRenderOffScreen(TrackLightTileEntity tile) { return true; }
}
package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Direction;
import net.minecraftforge.client.model.data.EmptyModelData;
import net.minecraftforge.client.model.data.IModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TrackLightBakedModel implements IBakedModel {

    private final Map<TrackLightTileEntity.LightState, IBakedModel> stateModels;
    private final IBakedModel fallback;

    public TrackLightBakedModel(Map<TrackLightTileEntity.LightState, IBakedModel> stateModels,
                                IBakedModel fallback) {
        this.stateModels = stateModels;
        this.fallback    = fallback;
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state,
                                    @Nullable Direction side,
                                    @Nonnull Random rand,
                                    @Nonnull IModelData data) {
        TrackLightTileEntity.LightState ls = data.getData(TrackLightTileEntity.LIGHT_STATE_PROPERTY);
        if (ls == null) ls = TrackLightTileEntity.LightState.OFF;
        IBakedModel target = stateModels.getOrDefault(ls, fallback);
        return target.getQuads(state, side, rand, EmptyModelData.INSTANCE);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state,
                                    @Nullable Direction side,
                                    @Nonnull Random rand) {
        return fallback.getQuads(state, side, rand);
    }

    @Override public boolean useAmbientOcclusion() { return false; }
    @Override public boolean isGui3d()             { return true;  }

    @Override
    public boolean usesBlockLight() {
        return false;
    }

    @Override public boolean isCustomRenderer()    { return false; }

    // ✅ Signature correcte en 1.16.5
    @Override
    public TextureAtlasSprite getParticleIcon() {
        return fallback.getParticleIcon();
    }

    @Override public ItemOverrideList getOverrides()       { return ItemOverrideList.EMPTY; }
    @Override public ItemCameraTransforms getTransforms()  { return fallback.getTransforms(); }
}
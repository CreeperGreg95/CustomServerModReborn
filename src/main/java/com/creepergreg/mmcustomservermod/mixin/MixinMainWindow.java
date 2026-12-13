package com.creepergreg.mmcustomservermod.mixin;

import com.creepergreg.mmcustomservermod.broadcast.client.CameraRenderManager;
import net.minecraft.client.MainWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MainWindow.class)
public class MixinMainWindow {

    @Inject(method = "getWidth", at = @At("HEAD"), cancellable = true)
    private void broadcast$overrideWidth(CallbackInfoReturnable<Integer> cir) {
        if (CameraRenderManager.isRenderingCamera && CameraRenderManager.activeFbo != null) {
            cir.setReturnValue(CameraRenderManager.activeFbo.viewWidth);
        }
    }

    @Inject(method = "getHeight", at = @At("HEAD"), cancellable = true)
    private void broadcast$overrideHeight(CallbackInfoReturnable<Integer> cir) {
        if (CameraRenderManager.isRenderingCamera && CameraRenderManager.activeFbo != null) {
            cir.setReturnValue(CameraRenderManager.activeFbo.viewHeight);
        }
    }
}
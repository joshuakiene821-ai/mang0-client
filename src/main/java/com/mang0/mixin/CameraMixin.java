package com.mang0.mixin;

import com.mang0.Cam;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow private float yRot;
    @Shadow private float xRot;
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("TAIL"))
    private void mang0$camera(CallbackInfo ci) {
        if (Cam.free) {
            Cam.move();
            setRotation(Cam.yaw, Cam.pitch);
            setPosition(Cam.x, Cam.y, Cam.z);
            detached = true;
        } else if (Cam.looking()) {
            setRotation(Cam.yaw, Cam.pitch);
        } else {
            Cam.yaw = yRot;
            Cam.pitch = xRot;
        }
    }
}

package com.mang0.mixin;

import com.mang0.Cam;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class TurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void mang0$turn(double dx, double dy, CallbackInfo ci) {
        if ((Object) this == Minecraft.getInstance().player && (Cam.free || Cam.looking())) {
            Cam.yaw += (float) dx * 0.15f;
            Cam.pitch = Math.max(-90, Math.min(90, Cam.pitch + (float) dy * 0.15f));
            ci.cancel();
        }
    }
}

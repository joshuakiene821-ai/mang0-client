package com.mang0.mixin;

import com.mang0.Mang0Client;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: enquanto segura a tecla, o campo de visao diminui. */
@Mixin(GameRenderer.class)
public class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void mang0$zoom(CallbackInfoReturnable<Float> cir) {
        float z = com.mang0.mods.Modulos.fatorZoom();
        if (z > 1.001f) cir.setReturnValue(cir.getReturnValue() / z);
    }
}

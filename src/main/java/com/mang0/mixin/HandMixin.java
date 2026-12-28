package com.mang0.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mang0.Mang0Client;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Maos pequenas: o item na mao fica menor e mais para baixo (so visual). */
@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderArmWithItem",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER),
            require = 0)
    private void mang0$small(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        if (com.mang0.mods.Modulos.MAOS.on) {
            float t = (float) com.mang0.mods.Modulos.maosTamanho.v;
            pose.translate(0.0F, -(float) com.mang0.mods.Modulos.maosAltura.v, -0.05F);
            pose.scale(t, t, t);
        }
    }
}

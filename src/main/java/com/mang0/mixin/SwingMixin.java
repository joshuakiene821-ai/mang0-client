package com.mang0.mixin;

import com.mang0.Mang0Client;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class SwingMixin {
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void mang0$swing(CallbackInfoReturnable<Integer> cir) {
        if (com.mang0.mods.Modulos.SWING.on && (Object) this == Minecraft.getInstance().player) {
            cir.setReturnValue((int) com.mang0.mods.Modulos.swingVel.v);
        }
    }
}

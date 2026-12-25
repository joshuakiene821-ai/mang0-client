package com.mang0.mixin;

import com.mang0.Mang0Client;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sem fogo na tela: so para o SEU jogador, so na sua tela.
 * Voce continua queimando normal (o dano e do servidor); some so o desenho do fogo.
 */
@Mixin(Entity.class)
public class FireMixin {
    @Inject(method = "isOnFire", at = @At("HEAD"), cancellable = true, require = 0)
    private void mang0$fire(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (Mang0Client.cfg != null && Mang0Client.cfg.noFire && mc != null && (Object) this == mc.player) {
            cir.setReturnValue(false);
        }
    }
}

package com.mang0;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class Cam {
    public static boolean free;
    public static float yaw, pitch;
    public static double x, y, z;
    private static long last;

    /**
     * Freecam atravessa paredes (da para ver bases e baus escondidos),
     * entao so funciona no criativo ou no espectador.
     */
    public static boolean allowed() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (mc.player.isSpectator() || mc.player.isCreative());
    }

    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (!free && !allowed()) {
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("§6Mang0 §7» §cFreecam só no criativo ou espectador."), true);
            return;
        }
        free = !free;
        if (free && mc.player != null) {
            x = mc.player.getX();
            y = mc.player.getEyeY();
            z = mc.player.getZ();
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            last = System.nanoTime();
        }
    }

    /** Freelook: segurar a tecla (Alt esquerdo por padrao) para olhar em volta sem virar o personagem. */
    public static boolean looking() {
        Minecraft mc = Minecraft.getInstance();
        return com.mang0.mods.Modulos.FREELOOK.on && mc.screen == null
                && Mang0Client.FREELOOK != null && Mang0Client.FREELOOK.isDown();
    }

    public static void move() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        double step = Math.min((now - last) / 1e9, 0.1) * 12;
        last = now;
        double f = axis(mc.options.keyUp.isDown(), mc.options.keyDown.isDown());
        double s = axis(mc.options.keyLeft.isDown(), mc.options.keyRight.isDown());
        double r = Math.toRadians(yaw);
        x += (-Math.sin(r) * f + Math.cos(r) * s) * step;
        z += (Math.cos(r) * f + Math.sin(r) * s) * step;
        y += axis(mc.options.keyJump.isDown(), mc.options.keyShift.isDown()) * step;
    }

    private static double axis(boolean plus, boolean minus) {
        return (plus ? 1 : 0) - (minus ? 1 : 0);
    }
}

package com.mang0;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.time.LocalTime;

public class Mang0Client implements ClientModInitializer {
    public static Config cfg;
    public static final int[] SWING = {6, 4, 12};
    public static final FontDescription FONT =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("mang0client", "mang0"));

    public static final float[] ZOOMS = {2f, 4f, 8f};
    // teclas (todas aparecem em Opcoes > Controles, categoria Diversos)
    public static KeyMapping MENU, FREECAM, FREELOOK, ZOOM, HUD, SPRINT, MAOS;

    private static final Deque<Long> cliquesE = new ArrayDeque<>(), cliquesD = new ArrayDeque<>();
    private static boolean tinhaE, tinhaD;

    @Override
    public void onInitializeClient() {
        cfg = Config.load();
        MENU = tecla("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        FREECAM = tecla("freecam", GLFW.GLFW_KEY_UNKNOWN);
        FREELOOK = tecla("freelook", GLFW.GLFW_KEY_LEFT_ALT);
        ZOOM = tecla("zoom", GLFW.GLFW_KEY_C);
        HUD = tecla("hud", GLFW.GLFW_KEY_UNKNOWN);
        SPRINT = tecla("sprint", GLFW.GLFW_KEY_UNKNOWN);
        MAOS = tecla("smallhands", GLFW.GLFW_KEY_UNKNOWN);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (Cam.free && !Cam.allowed()) Cam.free = false;
            while (MENU.consumeClick()) mc.setScreen(new MenuScreen());
            while (FREECAM.consumeClick()) Cam.toggle();
            while (HUD.consumeClick()) { cfg.hudOn = !cfg.hudOn; cfg.save(); }
            while (SPRINT.consumeClick()) { cfg.autoSprint = !cfg.autoSprint; cfg.save(); aviso("Correr sozinho: " + (cfg.autoSprint ? "ON" : "OFF")); }
            while (MAOS.consumeClick()) { cfg.smallHands = !cfg.smallHands; cfg.save(); }
            // correr sozinho: igual segurar Ctrl (respeita a fome e o agachar)
            if (cfg.autoSprint && mc.player != null && mc.screen == null && mc.options.keyUp.isDown()
                    && !mc.player.isShiftKeyDown() && !mc.player.isUsingItem()
                    && mc.player.getFoodData().getFoodLevel() > 6 && !mc.player.isSprinting()) {
                mc.player.setSprinting(true);
            }
            // velocidade em blocos por segundo
            if (mc.player != null) {
                double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo;
                bps = bps * 0.7 + Math.sqrt(dx * dx + dz * dz) * 20 * 0.3;
            }
        });

        // RoyalCraft (parceria) sempre no topo da lista de Multiplayer, com estrela
        ClientLifecycleEvents.CLIENT_STARTED.register(Mang0Client::fixarParceiro);

        // guarda o ultimo servidor para o launcher entrar direto nele
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ServerData sd = client.getCurrentServer();
            if (sd != null && sd.ip != null && !sd.ip.isBlank()) {
                cfg.lastServer = sd.ip;
                cfg.save();
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("mang0client", "hud"), (g, delta) -> hud(g));

        // logo da manga na tela inicial
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
                    if (!cfg.titleLogo) return;
                    Font f = Minecraft.getInstance().font;
                    mango(g, 26, 30, 2);
                    g.drawString(f, txt("Mang0 Client"), 50, 18, cfg.color);
                    g.drawString(f, txt("Right Shift = menu"), 50, 30, 0xFFDDDDDD);
                });
            }
        });
    }

    public static final String PARCEIRO_IP = "royalcraft.fun";
    public static final String PARCEIRO_NOME = "§6★ §e§lRoyalCraft §7(parceiro)";

    private static void fixarParceiro(Minecraft mc) {
        try {
            ServerList lista = new ServerList(mc);
            lista.load();
            int achou = -1;
            for (int i = 0; i < lista.size(); i++) {
                ServerData sd = lista.get(i);
                if (sd.ip != null && sd.ip.trim().equalsIgnoreCase(PARCEIRO_IP)) { achou = i; break; }
            }
            if (achou < 0) {
                lista.add(new ServerData(PARCEIRO_NOME, PARCEIRO_IP, ServerData.Type.OTHER), false);
                achou = lista.size() - 1;
            } else {
                lista.get(achou).name = PARCEIRO_NOME;
            }
            for (int i = achou; i > 0; i--) lista.swap(i, i - 1); // leva para o topo
            lista.save();
        } catch (Exception e) {
            System.err.println("[Mang0 Client] nao consegui fixar o servidor parceiro: " + e.getMessage());
        }
    }

    private static KeyMapping tecla(String nome, int padrao) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mang0client." + nome, padrao, KeyMapping.Category.MISC));
    }

    public static boolean zoomAtivo() {
        Minecraft mc = Minecraft.getInstance();
        return ZOOM != null && mc.screen == null && ZOOM.isDown();
    }

    public static void aviso(String m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("§6Mang0 §7» §f" + m), true);
    }

    /** Deixa o jogo mais leve: sem nuvens, sem sombras, mistura de bioma 0, entidades mais perto. */
    public static void aplicarFpsBoost(boolean ligar) {
        Minecraft mc = Minecraft.getInstance();
        if (ligar) {
            mc.options.cloudStatus().set(CloudStatus.OFF);
            mc.options.entityShadows().set(false);
            mc.options.biomeBlendRadius().set(0);
            mc.options.entityDistanceScaling().set(0.75);
        } else {
            mc.options.cloudStatus().set(CloudStatus.FAST);
            mc.options.entityShadows().set(true);
            mc.options.biomeBlendRadius().set(2);
            mc.options.entityDistanceScaling().set(1.0);
        }
        mc.options.save();
    }

    private static double bps;

    // ================================================================ texto e desenho

    /** Texto com a fonte do Mang0 (se estiver ligada). */
    public static Component txt(String s) {
        MutableComponent c = Component.literal(s);
        return cfg != null && cfg.font ? c.withStyle(st -> st.withFont(FONT)) : c;
    }

    /** Manga desenhada em codigo. cx/cy = centro, escala 1 = ~26x34 pixels. */
    public static void mango(GuiGraphics g, int cx, int cy, int esc) {
        for (int dy = -16 * esc; dy <= 16 * esc; dy++) {
            double t = dy / (16.0 * esc);
            int half = (int) (13 * esc * Math.sqrt(Math.max(0, 1 - t * t)));
            int x = cx + dy / 4;
            g.fill(x - half, cy + dy, x + half, cy + dy + 1, dy < -5 * esc ? 0xFFFF5722 : 0xFFFFB300);
        }
        g.fill(cx - 4 * esc, cy - 21 * esc, cx - 2 * esc, cy - 15 * esc, 0xFF6D4C41);
        g.fill(cx - 2 * esc, cy - 22 * esc, cx + 9 * esc, cy - 18 * esc, 0xFF43A047);
    }

    // ================================================================ CPS

    private static void contarCliques(Minecraft mc) {
        long agora = System.currentTimeMillis();
        boolean e = false, d = false;
        if (mc.screen == null) {
            long janela = mc.getWindow().handle();
            e = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            d = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        }
        if (e && !tinhaE) cliquesE.addLast(agora);
        if (d && !tinhaD) cliquesD.addLast(agora);
        tinhaE = e; tinhaD = d;
        while (!cliquesE.isEmpty() && agora - cliquesE.peekFirst() > 1000) cliquesE.removeFirst();
        while (!cliquesD.isEmpty() && agora - cliquesD.peekFirst() > 1000) cliquesD.removeFirst();
    }

    // ================================================================ HUD

    private static final int M = 5; // margem da tela

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        contarCliques(mc);
        if (!cfg.hudOn || Cam.free) return;
        int[] pilha = new int[4]; // quanto ja foi usado em cada canto
        int W = g.guiWidth(), H = g.guiHeight();

        // ---- bloco de informacoes
        List<Component> linhas = new ArrayList<>();
        if (cfg.fps) linhas.add(txt("FPS: " + mc.getFps()));
        if (cfg.cps) linhas.add(txt("CPS: " + cliquesE.size() + " | " + cliquesD.size()));
        if (cfg.ping && mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) linhas.add(txt("Ping: " + info.getLatency() + "ms"));
        }
        if (cfg.coords) {
            linhas.add(txt("XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()));
            linhas.add(txt("Direção: " + direcao(mc.player.getYRot())));
        }
        if (cfg.speed) linhas.add(txt(String.format("Velocidade: %.1f b/s", bps)));
        if (cfg.clock) { LocalTime t = LocalTime.now(); linhas.add(txt(String.format("Hora: %02d:%02d", t.getHour(), t.getMinute()))); }
        if (!linhas.isEmpty()) {
            int w = 0;
            for (Component c : linhas) w = Math.max(w, mc.font.width(c));
            w += 8;
            int h = linhas.size() * 11 + 5;
            int[] p = lugar(cfg.posInfo, w, h, W, H, pilha);
            g.fill(p[0], p[1], p[0] + w, p[1] + h, 0x70000000);
            g.fill(p[0], p[1], p[0] + 2, p[1] + h, cfg.color);
            int y = p[1] + 4;
            for (Component c : linhas) { g.drawString(mc.font, c, p[0] + 5, y, 0xFFFFFFFF); y += 11; }
        }

        // ---- keystrokes
        if (cfg.keys) {
            int w = 64, h = 76;
            int[] p = lugar(cfg.posKeys, w, h, W, H, pilha);
            int x = p[0], y = p[1];
            tecla(g, "W", x + 22, y, 20, 20, mc.options.keyUp.isDown());
            tecla(g, "A", x, y + 22, 20, 20, mc.options.keyLeft.isDown());
            tecla(g, "S", x + 22, y + 22, 20, 20, mc.options.keyDown.isDown());
            tecla(g, "D", x + 44, y + 22, 20, 20, mc.options.keyRight.isDown());
            tecla(g, "LMB", x, y + 44, 31, 20, mc.options.keyAttack.isDown());
            tecla(g, "RMB", x + 33, y + 44, 31, 20, mc.options.keyUse.isDown());
            boolean pulo = mc.options.keyJump.isDown();
            tecla(g, "", x, y + 66, 64, 10, pulo);
            g.fill(x + 20, y + 70, x + 44, y + 72, pulo ? 0xFF000000 : 0xFFFFFFFF); // barra de espaco
        }

        // ---- armadura
        if (cfg.armor) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            List<ItemStack> itens = new ArrayList<>();
            for (EquipmentSlot s : slots) {
                ItemStack it = mc.player.getItemBySlot(s);
                if (!it.isEmpty()) itens.add(it);
            }
            ItemStack mao = mc.player.getMainHandItem();
            if (!mao.isEmpty()) itens.add(mao);
            if (!itens.isEmpty()) {
                int w = 50, h = itens.size() * 17;
                int[] p = lugar(cfg.posArmor, w, h, W, H, pilha);
                int y = p[1];
                boolean direita = cfg.posArmor == 1 || cfg.posArmor == 3;
                for (ItemStack it : itens) {
                    int ix = direita ? p[0] + w - 16 : p[0];
                    g.renderItem(it, ix, y);
                    g.renderItemDecorations(mc.font, it, ix, y);
                    if (it.isDamageableItem()) {
                        int resta = it.getMaxDamage() - it.getDamageValue();
                        Component c = txt(String.valueOf(resta));
                        int tw = mc.font.width(c);
                        int tx = direita ? ix - 3 - tw : ix + 19;
                        int cor = resta * 4 < it.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF;
                        g.drawString(mc.font, c, tx, y + 4, cor);
                    }
                    y += 17;
                }
            }
        }
    }

    /** Calcula a posicao de um bloco num canto, empilhando com os outros do mesmo canto. */
    private static int[] lugar(int canto, int w, int h, int W, int H, int[] pilha) {
        canto = Math.floorMod(canto, 4);
        int x = (canto == 1 || canto == 3) ? W - w - M : M;
        int y;
        if (canto < 2) y = M + pilha[canto];
        else y = H - h - M - pilha[canto];
        pilha[canto] += h + 4;
        return new int[]{x, y};
    }

    private static void tecla(GuiGraphics g, String nome, int x, int y, int w, int h, boolean apertada) {
        g.fill(x, y, x + w, y + h, apertada ? (cfg.color & 0x00FFFFFF) | 0xE0000000 : 0x80000000);
        Font f = Minecraft.getInstance().font;
        Component c = txt(nome);
        g.drawString(f, c, x + (w - f.width(c)) / 2, y + (h - 8) / 2, apertada ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    private static String direcao(float yaw) {
        String[] d = {"S", "SO", "O", "NO", "N", "NE", "L", "SE"};
        int i = Math.floorMod(Math.round(yaw / 45f), 8);
        return d[i];
    }
}

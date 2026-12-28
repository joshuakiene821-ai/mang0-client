package com.mang0;

import com.mang0.gui.ModMenu;
import com.mang0.mods.ModHud;
import com.mang0.mods.Modulo;
import com.mang0.mods.Modulos;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class Mang0Client implements ClientModInitializer {
    public static final String ID = "mang0client";
    public static Config cfg;
    public static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath(ID, "mang0"));
    public static final Identifier LOGO = Identifier.fromNamespaceAndPath(ID, "textures/gui/logo.png");
    public static final Identifier WORDMARK = Identifier.fromNamespaceAndPath(ID, "textures/gui/wordmark.png");

    public static KeyMapping MENU, ZOOM, FREELOOK, FREECAM, SPRINT, EDITOR;
    private static boolean tinhaE, tinhaD;

    public static final String PARCEIRO_IP = "royalcraft.fun";
    public static final String PARCEIRO_NOME = "§6★ §e§lRoyalCraft §7(parceiro)";

    @Override
    public void onInitializeClient() {
        Modulos.iniciar();
        cfg = Config.load();
        for (Modulo m : Modulos.TODOS) m.carregar(cfg.mods.get(m.id));
        if (cfg.versao < 2) { // posições novas, sem HUD um em cima do outro
            for (var h : Modulos.HUD) h.resetarPosicao();
            cfg.versao = 2;
            salvar();
        }

        MENU = tecla("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        ZOOM = tecla("zoom", GLFW.GLFW_KEY_C);
        FREELOOK = tecla("freelook", GLFW.GLFW_KEY_LEFT_ALT);
        FREECAM = tecla("freecam", GLFW.GLFW_KEY_UNKNOWN);
        SPRINT = tecla("sprint", GLFW.GLFW_KEY_UNKNOWN);
        EDITOR = tecla("editor", GLFW.GLFW_KEY_UNKNOWN);

        ClientTickEvents.END_CLIENT_TICK.register(Mang0Client::tick);

        // HUD (desenhado antes do chat) e a mira personalizada
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(ID, "hud"), (g, delta) -> hud(g));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (Modulos.MIRA.on && mc.options.getCameraType().isFirstPerson() && !Cam.free) mira(g);
            else original.render(g, delta);
        });

        // logo na tela inicial
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
                    if (Modulos.LOGO.on) g.blit(RenderPipelines.GUI_TEXTURED, WORDMARK, 8, 8, 0f, 0f, 128, 32, 1024, 256, 1024, 256);
                });
            }
        });

        // RoyalCraft (parceria) sempre no topo da lista de Multiplayer
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            fixarParceiro(mc);
            System.out.println("[Mang0 Client] pronto");
            if (System.getenv("MANG0_TESTE") != null) testeInicio = System.currentTimeMillis();
        });

        // ultimo servidor (o launcher entra direto nele)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ServerData sd = client.getCurrentServer();
            if (sd != null && sd.ip != null && !sd.ip.isBlank()) { cfg.lastServer = sd.ip; cfg.save(); }
        });

        // combo e alcance
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player) {
                long agora = System.currentTimeMillis();
                Modulos.combo = agora - Modulos.ultimoGolpe > 2500 ? 1 : Modulos.combo + 1;
                Modulos.ultimoGolpe = agora;
                Vec3 olho = player.getEyePosition();
                AABB b = entity.getBoundingBox();
                double x = Math.max(b.minX, Math.min(olho.x, b.maxX)), y = Math.max(b.minY, Math.min(olho.y, b.maxY)), z = Math.max(b.minZ, Math.min(olho.z, b.maxZ));
                Modulos.alcance = olho.distanceTo(new Vec3(x, y, z));
                Modulos.alcanceEm = agora;
            }
            return InteractionResult.PASS;
        });
    }

    private static KeyMapping tecla(String nome, int padrao) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key." + ID + "." + nome, padrao, KeyMapping.Category.MISC));
    }

    public static boolean zoomApertado() {
        Minecraft mc = Minecraft.getInstance();
        return ZOOM != null && mc.screen == null && ZOOM.isDown();
    }

    public static void salvar() {
        for (Modulo m : Modulos.TODOS) cfg.mods.put(m.id, m.paraSalvar());
        cfg.save();
    }

    public static void aviso(String m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("§6Mang0 §7» §f" + m), true);
    }

    /** Texto com a fonte do Mang0 (se o mod Fonte estiver ligado). */
    public static Component txt(String s) {
        MutableComponent c = Component.literal(s);
        return Modulos.FONTE.on ? c.withStyle(st -> st.withFont(FONT)) : c;
    }

    // ================================================================ tick

    // modo de teste automatico (so quando a variavel MANG0_TESTE existe)
    private static long testeInicio;
    private static int testePasso;

    private static void teste(Minecraft mc) {
        if (testeInicio == 0) return;
        long t = System.currentTimeMillis() - testeInicio;
        long[] tempos = {12000, 20000, 28000, 36000, 44000};
        if (testePasso >= tempos.length || t < tempos[testePasso]) return;
        switch (testePasso) {
            case 0 -> foto(mc, "1-inicio");
            case 1 -> mc.setScreen(new ModMenu(null));
            case 2 -> foto(mc, "2-menu");
            case 3 -> mc.setScreen(new com.mang0.gui.HudEditor(null));
            case 4 -> { foto(mc, "3-editor"); System.out.println("[Mang0 Teste] fim"); }
        }
        testePasso++;
        if (testePasso == 4) testeInicio -= 0; // continua
    }

    private static void foto(Minecraft mc, String nome) {
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, nome + ".png", mc.getMainRenderTarget(), 1, msg -> {});
        System.out.println("[Mang0 Teste] foto " + nome);
    }

    private static void tick(Minecraft mc) {
        teste(mc);
        while (MENU.consumeClick()) mc.setScreen(new ModMenu(null));
        while (EDITOR.consumeClick()) mc.setScreen(new com.mang0.gui.HudEditor(null));
        while (FREECAM.consumeClick()) { Cam.toggle(); Modulos.FREECAM.on = Cam.free; }
        while (SPRINT.consumeClick()) { Modulos.SPRINT.alternar(); aviso("Correr sozinho: " + (Modulos.SPRINT.on ? "ON" : "OFF")); }
        for (Modulo m : Modulos.TODOS) if (m.on) m.tick(mc);

        if (mc.player != null) {
            double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo;
            Modulos.bps = Modulos.bps * 0.7 + Math.sqrt(dx * dx + dz * dz) * 20 * 0.3;
            if (mc.player.hurtTime > 0) Modulos.combo = 0;
        }
        if (System.currentTimeMillis() - Modulos.ultimoGolpe > 2500) Modulos.combo = 0;
    }

    // ================================================================ HUD

    private static void contarCliques(Minecraft mc) {
        long agora = System.currentTimeMillis();
        boolean e = false, d = false;
        if (mc.screen == null) {
            long janela = mc.getWindow().handle();
            e = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            d = GLFW.glfwGetMouseButton(janela, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        }
        if (e && !tinhaE) Modulos.CLIQUES_E.addLast(agora);
        if (d && !tinhaD) Modulos.CLIQUES_D.addLast(agora);
        tinhaE = e; tinhaD = d;
        while (!Modulos.CLIQUES_E.isEmpty() && agora - Modulos.CLIQUES_E.peekFirst() > 1000) Modulos.CLIQUES_E.removeFirst();
        while (!Modulos.CLIQUES_D.isEmpty() && agora - Modulos.CLIQUES_D.peekFirst() > 1000) Modulos.CLIQUES_D.removeFirst();
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        contarCliques(mc);
        if (Cam.free || mc.screen instanceof com.mang0.gui.HudEditor) return;
        for (ModHud m : Modulos.HUD) if (m.on) m.render(g, mc, false);
    }

    private static void mira(GuiGraphics g) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int t = (int) Modulos.miraTamanho.v, e = (int) Modulos.miraEspessura.v, v = (int) Modulos.miraVao.v;
        int cor = Modulos.miraCor.v;
        int estilo = Modulos.miraEstilo.v;
        boolean contorno = Modulos.miraContorno.v;
        int a = -e / 2, b = a + e;
        java.util.List<int[]> r = new java.util.ArrayList<>();
        if (estilo == 0 || estilo == 2) {
            r.add(new int[]{cx - v - t, cy + a, cx - v, cy + b});
            r.add(new int[]{cx + v + 1, cy + a, cx + v + 1 + t, cy + b});
            r.add(new int[]{cx + a, cy - v - t, cx + b, cy - v});
            r.add(new int[]{cx + a, cy + v + 1, cx + b, cy + v + 1 + t});
        }
        if (estilo == 1 || estilo == 2) r.add(new int[]{cx + a, cy + a, cx + b, cy + b});
        if (estilo == 3) {
            int raio = Math.max(2, t);
            for (int i = 0; i < 48; i++) {
                double ang = i * Math.PI * 2 / 48;
                int px = cx + (int) Math.round(Math.cos(ang) * raio), py = cy + (int) Math.round(Math.sin(ang) * raio);
                r.add(new int[]{px, py, px + e, py + e});
            }
        }
        if (contorno) for (int[] q : r) g.fill(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1, 0xC0000000);
        for (int[] q : r) g.fill(q[0], q[1], q[2], q[3], cor);
    }

    // ================================================================ parceiro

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
            for (int i = achou; i > 0; i--) lista.swap(i, i - 1);
            lista.save();
        } catch (Exception e) {
            System.err.println("[Mang0 Client] nao consegui fixar o servidor parceiro: " + e.getMessage());
        }
    }
}

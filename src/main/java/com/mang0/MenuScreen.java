package com.mang0;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

/** Menu do Mang0 Client (Right Shift): painel com abas na esquerda. */
public class MenuScreen extends Screen {
    private static final String[] ABAS = {"HUD", "Posições", "Jogo", "Teclas", "Tema"};
    private static final String[] SPEEDS = {"Normal", "Rápido", "Lento"};
    private static final String[] CANTOS = {"Cima esq.", "Cima dir.", "Baixo esq.", "Baixo dir."};
    private static final int[] CORES = {0xFFFFB300, 0xFFFF5722, 0xFF43A047, 0xFF29B6F6, 0xFFAB47BC, 0xFFEC407A, 0xFFFFFFFF};
    private static final String[] NOMES_CORES = {"Manga", "Laranja", "Verde", "Azul", "Roxo", "Rosa", "Branco"};
    private static final String[] FUNDOS = {"Claro", "Médio", "Escuro"};
    private static final int[] ALFAS = {0x90, 0xC0, 0xEE};
    private static int aba = 0;

    private static final int PW = 340, PH = 230, LADO = 86;

    public MenuScreen() {
        super(Component.literal("Mang0 Client"));
    }

    private int px() { return (width - PW) / 2; }
    private int py() { return Math.max(4, (height - PH) / 2); }

    @Override
    protected void init() {
        Config c = Mang0Client.cfg;
        // abas na esquerda
        for (int i = 0; i < ABAS.length; i++) {
            final int n = i;
            String nome = (i == aba ? "» " : "") + ABAS[i];
            addRenderableWidget(Button.builder(Mang0Client.txt(nome), b -> { aba = n; rebuildWidgets(); })
                    .bounds(px() + 6, py() + 34 + i * 24, LADO - 12, 20).build());
        }
        addRenderableWidget(Button.builder(Mang0Client.txt("Fechar"), b -> onClose())
                .bounds(px() + 6, py() + PH - 26, LADO - 12, 20).build());

        switch (aba) {
            case 0 -> { // HUD
                op(0, 0, "FPS: " + on(c.fps), () -> c.fps = !c.fps);
                op(1, 0, "CPS: " + on(c.cps), () -> c.cps = !c.cps);
                op(0, 1, "Ping: " + on(c.ping), () -> c.ping = !c.ping);
                op(1, 1, "Coordenadas: " + on(c.coords), () -> c.coords = !c.coords);
                op(0, 2, "Keystrokes: " + on(c.keys), () -> c.keys = !c.keys);
                op(1, 2, "Armadura: " + on(c.armor), () -> c.armor = !c.armor);
                op(0, 3, "Velocidade: " + on(c.speed), () -> c.speed = !c.speed);
                op(1, 3, "Relógio: " + on(c.clock), () -> c.clock = !c.clock);
                op(0, 4, "HUD inteiro: " + on(c.hudOn), () -> c.hudOn = !c.hudOn);
            }
            case 1 -> { // posicoes
                op(0, 0, "Info: " + CANTOS[Math.floorMod(c.posInfo, 4)], () -> c.posInfo = (c.posInfo + 1) % 4);
                op(1, 0, "Teclas: " + CANTOS[Math.floorMod(c.posKeys, 4)], () -> c.posKeys = (c.posKeys + 1) % 4);
                op(0, 1, "Armadura: " + CANTOS[Math.floorMod(c.posArmor, 4)], () -> c.posArmor = (c.posArmor + 1) % 4);
            }
            case 2 -> { // jogo
                op(0, 0, "Zoom: " + (int) Mang0Client.ZOOMS[Math.floorMod(c.zoom, 3)] + "x", () -> c.zoom = (c.zoom + 1) % 3);
                op(1, 0, "Swing: " + SPEEDS[Math.floorMod(c.swing, 3)], () -> c.swing = (c.swing + 1) % 3);
                op(0, 1, "Mãos pequenas: " + on(c.smallHands), () -> c.smallHands = !c.smallHands);
                op(1, 1, "Sem fogo na tela: " + on(c.noFire), () -> c.noFire = !c.noFire);
                op(0, 2, "Correr sozinho: " + on(c.autoSprint), () -> c.autoSprint = !c.autoSprint);
                op(1, 2, "FPS Boost: " + on(c.fpsBoost), () -> { c.fpsBoost = !c.fpsBoost; Mang0Client.aplicarFpsBoost(c.fpsBoost); });
                op(0, 3, "Freelook: " + on(c.freelook), () -> c.freelook = !c.freelook);
                op(1, 3, "Freecam: " + (Cam.free ? "ON" : Cam.allowed() ? "OFF" : "só criativo"), Cam::toggle);
            }
            case 3 -> { // teclas
                KeyMapping[] ks = {Mang0Client.MENU, Mang0Client.ZOOM, Mang0Client.FREELOOK, Mang0Client.FREECAM,
                        Mang0Client.HUD, Mang0Client.SPRINT, Mang0Client.MAOS};
                String[] nomes = {"Menu", "Zoom", "Freelook", "Freecam", "HUD", "Correr", "Mãos peq."};
                for (int i = 0; i < ks.length; i++) {
                    Component tecla = ks[i] == null ? Component.literal("-") : ks[i].getTranslatedKeyMessage();
                    Component rot = Mang0Client.txt(nomes[i] + ": ").copy().append(tecla);
                    final int linha = i / 2, col = i % 2;
                    addRenderableWidget(Button.builder(rot, b -> abrirControles())
                            .bounds(colX(col), py() + 34 + linha * 24, 118, 20).build());
                }
                addRenderableWidget(Button.builder(Mang0Client.txt("Mudar teclas..."), b -> abrirControles())
                        .bounds(colX(0), py() + 34 + 4 * 24, 240, 20).build());
            }
            case 4 -> { // tema
                op(0, 0, "Cor: " + NOMES_CORES[indiceCor(c.color)], () -> c.color = CORES[(indiceCor(c.color) + 1) % CORES.length]);
                op(1, 0, "Fundo: " + FUNDOS[Math.floorMod(c.menuAlpha, 3)], () -> c.menuAlpha = (c.menuAlpha + 1) % 3);
                op(0, 1, "Fonte Mang0: " + on(c.font), () -> c.font = !c.font);
                op(1, 1, "Logo no início: " + on(c.titleLogo), () -> c.titleLogo = !c.titleLogo);
            }
            default -> {}
        }
    }

    private void abrirControles() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new KeyBindsScreen(this, mc.options));
    }

    private int colX(int col) { return px() + LADO + 6 + col * 124; }

    private static int indiceCor(int cor) {
        for (int i = 0; i < CORES.length; i++) if (CORES[i] == cor) return i;
        return 0;
    }

    private static String on(boolean b) { return b ? "ON" : "OFF"; }

    private void op(int col, int row, String label, Runnable action) {
        addRenderableWidget(Button.builder(Mang0Client.txt(label), b -> {
            action.run();
            Mang0Client.cfg.save();
            rebuildWidgets();
        }).bounds(colX(col), py() + 34 + row * 24, 118, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Config c = Mang0Client.cfg;
        int cor = c.color;
        // fundo da tela com neve
        g.fillGradient(0, 0, width, height, 0xA0102040, 0xA0402800);
        long t = System.currentTimeMillis() / 30;
        for (int i = 0; i < 120; i++) {
            int x = (i * 97) % Math.max(width, 1);
            int y = (int) ((i * 53 + t * (1 + i % 3)) % Math.max(height, 1));
            g.fill(x, y, x + 2, y + 2, 0xCCFFFFFF);
        }
        // painel
        int x = px(), y = py();
        int alfa = ALFAS[Math.floorMod(c.menuAlpha, 3)] << 24;
        g.fill(x, y, x + PW, y + PH, alfa | 0x0E0E14);
        g.fill(x, y, x + LADO, y + PH, alfa | 0x15151F);
        // bordas na cor do client
        g.fill(x, y, x + PW, y + 1, cor);
        g.fill(x, y + PH - 1, x + PW, y + PH, cor);
        g.fill(x, y, x + 1, y + PH, cor);
        g.fill(x + PW - 1, y, x + PW, y + PH, cor);
        g.fill(x + LADO, y + 28, x + LADO + 1, y + PH - 4, (cor & 0x00FFFFFF) | 0x60000000);
        // cabecalho
        Mang0Client.mango(g, x + 16, y + 16, 1);
        g.drawString(font, Mang0Client.txt("Mang0 Client"), x + 32, y + 6, cor);
        g.drawString(font, Mang0Client.txt(ABAS[aba]), x + 32, y + 16, 0xFFBBBBBB);
        g.drawString(font, Mang0Client.txt("Merry Christmas"), x + PW - 6 - font.width(Mang0Client.txt("Merry Christmas")), y + 10, 0xFFFFFFFF);
        g.fill(x + 4, y + 28, x + PW - 4, y + 29, (cor & 0x00FFFFFF) | 0x60000000);
        if (aba == 2 && c.fpsBoost) {
            g.drawString(font, Mang0Client.txt("FPS Boost: sem nuvens, sem sombras, bioma 0."), colX(0), y + PH - 22, 0xFF999999);
        }
        if (aba == 3) {
            g.drawString(font, Mang0Client.txt("Clique para trocar em Controles > Diversos."), colX(0), y + PH - 22, 0xFF999999);
        }
    }
}

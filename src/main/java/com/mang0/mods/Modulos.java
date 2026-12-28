package com.mang0.mods;

import com.mang0.Cam;
import com.mang0.Mang0Client;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

/** Todos os mods do Mang0 Client. */
public final class Modulos {
    private Modulos() {}

    public static final List<Modulo> TODOS = new ArrayList<>();
    public static final List<ModHud> HUD = new ArrayList<>();

    private static <T extends Modulo> T add(T m) {
        TODOS.add(m);
        if (m instanceof ModHud h) HUD.add(h);
        return m;
    }

    /** HUD simples: uma ou mais linhas de texto. */
    static class TextoHud extends ModHud {
        final Function<Minecraft, List<String>> fonte;
        TextoHud(String id, String nome, String desc, boolean on, double fx, double fy, Function<Minecraft, List<String>> fonte) {
            super(id, nome, desc, on, fx, fy);
            this.fonte = fonte;
        }
        @Override
        public void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo) {
            List<Component> ls = new ArrayList<>();
            for (String s : fonte.apply(mc)) ls.add(t(s));
            if (ls.isEmpty()) ls.add(t(nome));
            linhas(g, mc, ls);
        }
    }

    // ================================================================ dados que os HUDs mostram

    public static final Deque<Long> CLIQUES_E = new ArrayDeque<>(), CLIQUES_D = new ArrayDeque<>();
    public static double bps;
    public static int combo;
    public static long ultimoGolpe;
    public static double alcance = -1;
    public static long alcanceEm;

    // ================================================================ HUD

    public static final TextoHud FPS = add(new TextoHud("fps", "FPS", "Quadros por segundo.", true, 0.005, 0.01,
            mc -> List.of(mc.getFps() + " FPS")));

    public static final TextoHud CPS = add(new TextoHud("cps", "CPS", "Cliques por segundo (esquerdo | direito).", true, 0.005, 0.075,
            mc -> List.of(CLIQUES_E.size() + " | " + CLIQUES_D.size() + " CPS")));

    public static final TextoHud PING = add(new TextoHud("ping", "Ping", "Sua latência com o servidor.", true, 0.005, 0.14, mc -> {
        if (mc.getConnection() == null || mc.player == null) return List.of("0 ms");
        PlayerInfo i = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return List.of((i == null ? 0 : i.getLatency()) + " ms");
    }));

    public static final TextoHud COORDS;
    static {
        COORDS = add(new TextoHud("coords", "Coordenadas", "X, Y, Z e a direção.", false, 0.005, 0.205, null) {
            final Ajuste.Bool dir = bool("direcao", "Mostrar direção", true);
            final Ajuste.Bool bioma = bool("nether", "Mostrar coords do Nether", false);
            @Override
            public void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo) {
                List<Component> ls = new ArrayList<>();
                if (mc.player != null) {
                    ls.add(t("X: " + mc.player.getBlockX()));
                    ls.add(t("Y: " + mc.player.getBlockY()));
                    ls.add(t("Z: " + mc.player.getBlockZ()));
                    if (dir.v) ls.add(t("Direção: " + direcao(mc.player.getYRot())));
                    if (bioma.v) ls.add(t("Nether: " + (mc.player.getBlockX() / 8) + ", " + (mc.player.getBlockZ() / 8)));
                } else ls.add(t("X: 0  Y: 64  Z: 0"));
                linhas(g, mc, ls);
            }
        });
    }

    public static final TextoHud VELOCIDADE = add(new TextoHud("velocidade", "Velocidade", "Blocos por segundo.", false, 0.005, 0.40,
            mc -> List.of(String.format("%.2f b/s", bps))));

    public static final TextoHud RELOGIO = add(new TextoHud("relogio", "Relógio", "Hora do seu computador.", false, 0.88, 0.01, mc -> {
        LocalTime t = LocalTime.now();
        return List.of(String.format("%02d:%02d", t.getHour(), t.getMinute()));
    }));

    public static final TextoHud SERVIDOR = add(new TextoHud("servidor", "Servidor", "Mostra em qual servidor você está.", false, 0.4, 0.01, mc -> {
        ServerData sd = mc.getCurrentServer();
        return List.of(sd == null ? "Singleplayer" : sd.ip);
    }));

    public static final TextoHud COMBO = add(new TextoHud("combo", "Combo", "Golpes seguidos sem levar dano.", false, 0.45, 0.6,
            mc -> List.of(combo + " Combo")));

    public static final TextoHud ALCANCE = add(new TextoHud("alcance", "Alcance", "Distância do seu último golpe.", false, 0.45, 0.67,
            mc -> List.of(alcance < 0 || System.currentTimeMillis() - alcanceEm > 3000 ? "-- blocos" : String.format("%.2f blocos", alcance))));

    public static final TextoHud MEMORIA = add(new TextoHud("memoria", "Memória", "RAM usada pelo jogo.", false, 0.88, 0.075, mc -> {
        Runtime r = Runtime.getRuntime();
        long usada = (r.totalMemory() - r.freeMemory()) / 1048576, max = r.maxMemory() / 1048576;
        return List.of("RAM: " + (usada * 100 / Math.max(1, max)) + "%");
    }));

    public static final TextoHud DIA = add(new TextoHud("dia", "Dia", "Em que dia do mundo você está.", false, 0.88, 0.14,
            mc -> List.of("Dia " + (mc.level == null ? 0 : mc.level.getDayTime() / 24000L))));

    // ---------------- keystrokes
    public static final ModHud TECLAS;
    static {
        TECLAS = add(new ModHud("keystrokes", "Keystrokes", "Mostra as teclas e o mouse que você aperta.", true, 0.005, 0.74) {
            final Ajuste.Bool mouse = bool("mouse", "Mostrar mouse", true);
            final Ajuste.Bool espaco = bool("espaco", "Mostrar espaço", true);
            final Ajuste.Bool cpsNoMouse = bool("cps", "CPS nos botões do mouse", true);
            final Ajuste.Cor apertada = cor("apertada", "Cor ao apertar", 0xFFFFB300);
            @Override
            public void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo) {
                int s = 20, e = 2;
                w = s * 3 + e * 2;
                int y = 0;
                tecla(g, mc, "W", s + e, y, s, s, mc.options.keyUp.isDown());
                y += s + e;
                tecla(g, mc, "A", 0, y, s, s, mc.options.keyLeft.isDown());
                tecla(g, mc, "S", s + e, y, s, s, mc.options.keyDown.isDown());
                tecla(g, mc, "D", (s + e) * 2, y, s, s, mc.options.keyRight.isDown());
                y += s + e;
                if (mouse.v) {
                    int mw = (w - e) / 2;
                    tecla(g, mc, cpsNoMouse.v ? CLIQUES_E.size() + " CPS" : "LMB", 0, y, mw, s, mc.options.keyAttack.isDown());
                    tecla(g, mc, cpsNoMouse.v ? CLIQUES_D.size() + " CPS" : "RMB", mw + e, y, mw, s, mc.options.keyUse.isDown());
                    y += s + e;
                }
                if (espaco.v) {
                    boolean p = mc.options.keyJump.isDown();
                    tecla(g, mc, "", 0, y, w, 10, p);
                    g.fill(w / 2 - 12, y + 4, w / 2 + 12, y + 6, p ? 0xFF000000 : corTexto.v);
                    y += 10 + e;
                }
                h = y - e;
            }
            void tecla(GuiGraphics g, Minecraft mc, String nome, int x, int y, int tw, int th, boolean ap) {
                g.fill(x, y, x + tw, y + th, ap ? apertada.v : fundo.v ? 0x78000000 : 0x00000000);
                Component c = t(nome);
                Font f = mc.font;
                g.drawString(f, c, x + (tw - f.width(c)) / 2, y + (th - 8) / 2, ap ? 0xFF000000 : corTexto.v, sombra.v && !ap);
            }
        });
    }

    // ---------------- armadura
    public static final ModHud ARMADURA;
    static {
        ARMADURA = add(new ModHud("armadura", "Armadura", "Sua armadura e o item da mão, com a durabilidade.", true, 0.9, 0.8) {
            final Ajuste.Bool horizontal = bool("horizontal", "Em linha (horizontal)", false);
            final Ajuste.Bool durab = bool("durabilidade", "Mostrar durabilidade", true);
            final Ajuste.Bool mao = bool("mao", "Mostrar item da mão", true);
            @Override
            public void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo) {
                List<ItemStack> itens = new ArrayList<>();
                if (mc.player != null) {
                    for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                        ItemStack it = mc.player.getItemBySlot(s);
                        if (!it.isEmpty()) itens.add(it);
                    }
                    if (mao.v && !mc.player.getMainHandItem().isEmpty()) itens.add(mc.player.getMainHandItem());
                }
                if (itens.isEmpty()) { linhas(g, mc, List.of(t("Armadura"))); return; }
                Font f = mc.font;
                int x = 0, y = 0, maxW = 0;
                for (ItemStack it : itens) {
                    g.renderItem(it, x, y);
                    g.renderItemDecorations(f, it, x, y);
                    int larg = 16;
                    if (durab.v && it.isDamageableItem()) {
                        int resta = it.getMaxDamage() - it.getDamageValue();
                        Component c = t(String.valueOf(resta));
                        int cor = resta * 4 < it.getMaxDamage() ? 0xFFFF5555 : corTexto.v;
                        texto(g, f, c, x + 18, y + 4, cor);
                        larg = 18 + f.width(c);
                    }
                    if (horizontal.v) { x += larg + 4; maxW = x; } else { maxW = Math.max(maxW, larg); y += 17; }
                }
                w = Math.max(16, maxW);
                h = horizontal.v ? 16 : y;
            }
        });
    }

    // ---------------- efeitos de pocao
    public static final ModHud EFEITOS;
    static {
        EFEITOS = add(new ModHud("efeitos", "Efeitos", "Poções ativas e o tempo que falta.", false, 0.005, 0.50) {
            @Override
            public void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo) {
                List<Component> ls = new ArrayList<>();
                if (mc.player != null) {
                    for (MobEffectInstance e : mc.player.getActiveEffects()) {
                        String nome = e.getEffect().value().getDisplayName().getString();
                        String nivel = e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "";
                        String tempo = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                        ls.add(t(nome + nivel + "  " + tempo));
                    }
                }
                if (ls.isEmpty()) { if (exemplo) ls.add(t("Velocidade 2  1:30")); else { w = 0; h = 0; return; } }
                linhas(g, mc, ls);
            }
        });
    }

    // ================================================================ VISUAL

    public static final Modulo MIRA;
    public static Ajuste.Escolha miraEstilo;
    public static Ajuste.Num miraTamanho, miraEspessura, miraVao;
    public static Ajuste.Cor miraCor;
    public static Ajuste.Bool miraContorno;
    static {
        MIRA = add(new Modulo("mira", "Mira", "Troca a mira do jogo por uma personalizada.", Modulo.Cat.VISUAL, false) {});
        miraEstilo = MIRA.escolha("estilo", "Estilo", 0, "Cruz", "Ponto", "Cruz com ponto", "Círculo");
        miraTamanho = MIRA.num("tamanho", "Tamanho", 5, 1, 15, 1, "");
        miraEspessura = MIRA.num("espessura", "Espessura", 1, 1, 4, 1, "");
        miraVao = MIRA.num("vao", "Espaço no meio", 2, 0, 8, 1, "");
        miraCor = MIRA.cor("cor", "Cor", 0xFFFFFFFF);
        miraContorno = MIRA.bool("contorno", "Contorno preto", true);
    }

    public static final Modulo FONTE = add(new Modulo("fonte", "Fonte Mang0", "Usa a fonte do Mang0 no HUD e no menu.", Modulo.Cat.VISUAL, true) {});

    public static final Modulo SWING;
    public static Ajuste.Num swingVel;
    static {
        SWING = add(new Modulo("swing", "Swing", "Velocidade da animação do braço (só visual).", Modulo.Cat.VISUAL, false) {});
        swingVel = SWING.num("duracao", "Duração do golpe", 6, 2, 20, 1, " ticks");
    }

    public static final Modulo MAOS;
    public static Ajuste.Num maosTamanho, maosAltura;
    static {
        MAOS = add(new Modulo("maos", "Mãos pequenas", "Deixa o item da mão menor.", Modulo.Cat.VISUAL, false) {});
        maosTamanho = MAOS.num("tamanho", "Tamanho", 0.7, 0.3, 1.0, 0.05, "x");
        maosAltura = MAOS.num("altura", "Abaixar", 0.12, 0.0, 0.4, 0.02, "");
    }

    public static final Modulo SEM_FOGO = add(new Modulo("semfogo", "Sem fogo na tela", "Tira o fogo que cobre a tela quando você queima.", Modulo.Cat.VISUAL, false) {});

    public static final Modulo FULLBRIGHT = add(new Modulo("fullbright", "Fullbright", "Enxerga no escuro (visão noturna só para você).", Modulo.Cat.VISUAL, false) {
        boolean demos;
        @Override public void tick(Minecraft mc) {
            if (mc.player == null) return;
            MobEffectInstance e = mc.player.getEffect(MobEffects.NIGHT_VISION);
            if (e == null) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
                demos = true;
            }
        }
        @Override public void aoMudar() {
            Minecraft mc = Minecraft.getInstance();
            if (!on && demos && mc.player != null) { mc.player.removeEffect(MobEffects.NIGHT_VISION); demos = false; }
        }
    });

    public static final Modulo LOGO = add(new Modulo("logo", "Logo no início", "Mostra o logo do Mang0 na tela inicial.", Modulo.Cat.VISUAL, true) {});

    // ================================================================ JOGO

    public static final Modulo ZOOM;
    public static Ajuste.Num zoomNivel;
    public static Ajuste.Bool zoomSuave;
    static {
        ZOOM = add(new Modulo("zoom", "Zoom", "Segure a tecla (C) para dar zoom.", Modulo.Cat.JOGO, true) {});
        zoomNivel = ZOOM.num("nivel", "Zoom", 4, 2, 10, 1, "x");
        zoomSuave = ZOOM.bool("suave", "Zoom suave", true);
    }
    private static float zoomAtual = 1f;
    private static long zoomUlt = System.nanoTime();

    /** Fator de divisao do FOV (1 = sem zoom). Chamado a cada quadro. */
    public static float fatorZoom() {
        long agora = System.nanoTime();
        float dt = Math.min(0.1f, (agora - zoomUlt) / 1e9f);
        zoomUlt = agora;
        float alvo = ZOOM.on && Mang0Client.zoomApertado() ? (float) zoomNivel.v : 1f;
        if (!zoomSuave.v) zoomAtual = alvo;
        else zoomAtual += (alvo - zoomAtual) * Math.min(1f, dt * 14f);
        return zoomAtual;
    }

    public static final Modulo FREELOOK = add(new Modulo("freelook", "Freelook", "Segure Alt para olhar em volta sem virar.", Modulo.Cat.JOGO, true) {});

    public static final Modulo FREECAM = add(new Modulo("freecam", "Freecam", "Câmera livre (só no criativo/espectador).", Modulo.Cat.JOGO, false) {
        @Override public void aoMudar() {
            if (on != Cam.free) Cam.toggle();
            on = Cam.free;
        }
        @Override public void tick(Minecraft mc) { if (!Cam.free) on = false; }
    });

    public static final Modulo SPRINT = add(new Modulo("sprint", "Correr sozinho", "Corre sem segurar Ctrl.", Modulo.Cat.JOGO, false) {
        @Override public void tick(Minecraft mc) {
            if (mc.player != null && mc.screen == null && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()
                    && !mc.player.isUsingItem() && mc.player.getFoodData().getFoodLevel() > 6 && !mc.player.isSprinting()) {
                mc.player.setSprinting(true);
            }
        }
    });

    public static final Modulo FPS_BOOST = add(new Modulo("fpsboost", "FPS Boost", "Deixa o jogo leve para PC fraco.", Modulo.Cat.JOGO, true) {
        final Ajuste.Num dist = num("distancia", "Distância de renderização", 8, 2, 16, 1, " chunks");
        final Ajuste.Bool particulas = bool("particulas", "Menos partículas", true);
        final Ajuste.Bool luz = bool("luz", "Sem iluminação suave", true);
        final Ajuste.Bool nuvens = bool("nuvens", "Sem nuvens", true);
        final Ajuste.Bool sombras = bool("sombras", "Sem sombras de entidades", true);
        final Ajuste.Bool vsync = bool("vsync", "Desligar VSync", true);
        boolean aplicado;

        @Override public void tick(Minecraft mc) {
            if (!aplicado) { aplicado = true; aoMudar(); }
        }

        @Override public void aoMudar() {
            Minecraft mc = Minecraft.getInstance();
            var o = mc.options;
            if (on) {
                o.renderDistance().set((int) dist.v);
                o.simulationDistance().set(Math.min(o.simulationDistance().get(), Math.max(5, (int) dist.v)));
                o.particles().set(particulas.v ? net.minecraft.server.level.ParticleStatus.MINIMAL : net.minecraft.server.level.ParticleStatus.ALL);
                o.ambientOcclusion().set(!luz.v);
                o.cloudStatus().set(nuvens.v ? CloudStatus.OFF : CloudStatus.FAST);
                o.entityShadows().set(!sombras.v);
                if (vsync.v) o.enableVsync().set(false);
                o.biomeBlendRadius().set(0);
                o.entityDistanceScaling().set(0.75);
            } else {
                o.renderDistance().set(12);
                o.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
                o.ambientOcclusion().set(true);
                o.cloudStatus().set(CloudStatus.FANCY);
                o.entityShadows().set(true);
                o.biomeBlendRadius().set(2);
                o.entityDistanceScaling().set(1.0);
            }
            o.save();
        }
    });

    // ================================================================

    public static String direcao(float yaw) {
        String[] d = {"Sul", "Sudoeste", "Oeste", "Noroeste", "Norte", "Nordeste", "Leste", "Sudeste"};
        return d[Math.floorMod(Math.round(yaw / 45f), 8)];
    }

    public static void iniciar() { /* forca a criacao de todos os campos estaticos */ }
}

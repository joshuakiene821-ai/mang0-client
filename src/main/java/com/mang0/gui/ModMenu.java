package com.mang0.gui;

import com.mang0.Mang0Client;
import com.mang0.mods.Ajuste;
import com.mang0.mods.ModHud;
import com.mang0.mods.Modulo;
import com.mang0.mods.Modulos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Menu do Mang0 Client (Right Shift): cartoes dos mods, com ajustes em cada um. */
public class ModMenu extends Screen {
    private static Modulo.Cat filtro = null; // null = todos
    private static final int[] TEMAS = {0xFFFFB300, 0xFFFF8A00, 0xFFFF5722, 0xFFEC407A, 0xFFAB47BC, 0xFF29B6F6, 0xFF43A047};

    private final Screen anterior;
    private Modulo aberto;
    private double rolagem;
    private int rolagemMax;

    // areas clicaveis montadas a cada quadro
    private record Area(int x1, int y1, int x2, int y2, Runnable acao, DoubleConsumer arrasto) {}
    private final List<Area> areas = new ArrayList<>();
    private Area arrastando;

    private int px, py, pw, ph;
    private static final int LADO = 108;

    public ModMenu(Screen anterior) {
        super(Component.literal("Mang0 Client"));
        this.anterior = anterior;
    }

    private int tema() { return Mang0Client.cfg.tema; }
    private Component t(String s) { return Mang0Client.txt(s); }

    @Override
    public void onClose() {
        Mang0Client.salvar();
        minecraft.setScreen(anterior);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    // ================================================================ desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        areas.clear();
        pw = Math.min(width - 16, 500);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Font f = font;
        int tema = tema();

        // painel
        g.fill(px, py, px + pw, py + ph, 0xF0121218);
        g.fill(px, py, px + LADO, py + ph, 0xF0191921);
        borda(g, px, py, px + pw, py + ph, (tema & 0x00FFFFFF) | 0x90000000);

        // lado esquerdo
        g.blit(RenderPipelines.GUI_TEXTURED, Mang0Client.WORDMARK, px + 8, py + 9, 0f, 0f, 92, 23, 1024, 256, 1024, 256);
        String[] nomes = {"Todos", "HUD", "Visual", "Jogo"};
        Modulo.Cat[] cats = {null, Modulo.Cat.HUD, Modulo.Cat.VISUAL, Modulo.Cat.JOGO};
        for (int i = 0; i < nomes.length; i++) {
            final Modulo.Cat c = cats[i];
            boolean ativo = aberto == null && filtro == c;
            int y = py + 44 + i * 19;
            botaoLado(g, mx, my, nomes[i], y, ativo, () -> { filtro = c; aberto = null; rolagem = 0; });
        }
        botaoLado(g, mx, my, "Editar HUD", py + ph - 82, false, () -> minecraft.setScreen(new HudEditor(this)));
        botaoLado(g, mx, my, "Teclas", py + ph - 63, false, () -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options)));
        // cor do client
        int ty = py + ph - 44;
        g.drawString(f, t("Cor"), px + 10, ty + 3, 0xFFAAAAAA, false);
        for (int i = 0; i < TEMAS.length; i++) {
            int sx = px + 30 + i * 10;
            final int c = TEMAS[i];
            g.fill(sx, ty + 2, sx + 8, ty + 10, c);
            if (c == tema) borda(g, sx - 1, ty + 1, sx + 9, ty + 11, 0xFFFFFFFF);
            areas.add(new Area(sx, ty + 2, sx + 8, ty + 10, () -> { Mang0Client.cfg.tema = c; Mang0Client.salvar(); }, null));
        }
        botaoLado(g, mx, my, "Fechar", py + ph - 24, false, this::onClose);

        // conteudo
        int cx = px + LADO + 8, cy = py + 10, cw = pw - LADO - 16, ch = ph - 20;
        if (aberto == null) cartoes(g, mx, my, cx, cy, cw, ch);
        else ajustes(g, mx, my, cx, cy, cw, ch);
    }

    private void botaoLado(GuiGraphics g, int mx, int my, String nome, int y, boolean ativo, Runnable acao) {
        int x1 = px + 6, x2 = px + LADO - 6, y2 = y + 16;
        boolean sobre = dentro(mx, my, x1, y, x2, y2);
        if (ativo) g.fill(x1, y, x2, y2, (tema() & 0x00FFFFFF) | 0x40000000);
        else if (sobre) g.fill(x1, y, x2, y2, 0x30FFFFFF);
        if (ativo) g.fill(x1, y, x1 + 2, y2, tema());
        g.drawString(font, t(nome), x1 + 7, y + 4, ativo ? tema() : 0xFFDDDDDD, false);
        areas.add(new Area(x1, y, x2, y2, acao, null));
    }

    private void cartoes(GuiGraphics g, int mx, int my, int x, int y, int w, int h) {
        Font f = font;
        String titulo = filtro == null ? "Todos os mods" : filtro.nome;
        g.drawString(f, t(titulo), x, y + 2, 0xFFFFFFFF, false);
        int ligados = 0, total = 0;
        for (Modulo m : Modulos.TODOS) if (filtro == null || m.cat == filtro) { total++; if (m.on) ligados++; }
        Component cont = t(ligados + "/" + total + " ligados");
        g.drawString(f, cont, x + w - f.width(cont), y + 2, 0xFF888888, false);

        int top = y + 16, area = h - 16;
        int cols = w >= 330 ? 3 : 2, gap = 5;
        int cardW = (w - gap * (cols - 1)) / cols, cardH = 48;
        List<Modulo> lista = new ArrayList<>();
        for (Modulo m : Modulos.TODOS) if (filtro == null || m.cat == filtro) lista.add(m);
        int linhas = (lista.size() + cols - 1) / cols;
        rolagemMax = Math.max(0, linhas * (cardH + gap) - gap - area);
        rolagem = Math.max(0, Math.min(rolagemMax, rolagem));

        g.enableScissor(x, top, x + w, top + area);
        for (int i = 0; i < lista.size(); i++) {
            Modulo m = lista.get(i);
            int cxx = x + (i % cols) * (cardW + gap);
            int cyy = top + (i / cols) * (cardH + gap) - (int) rolagem;
            if (cyy + cardH < top || cyy > top + area) continue;
            boolean sobre = dentro(mx, my, cxx, cyy, cxx + cardW, cyy + cardH) && my >= top && my <= top + area;
            g.fill(cxx, cyy, cxx + cardW, cyy + cardH, sobre ? 0xFF262631 : 0xFF1E1E27);
            if (m.on) borda(g, cxx, cyy, cxx + cardW, cyy + cardH, tema());
            g.drawString(f, t(m.nome), cxx + 6, cyy + 6, m.on ? 0xFFFFFFFF : 0xFFBBBBBB, false);
            g.drawString(f, t(cortar(f, m.desc, cardW - 12)), cxx + 6, cyy + 18, 0xFF808088, false);
            pilula(g, cxx + 6, cyy + cardH - 13, m.on);
            final Modulo mm = m;
            areas.add(new Area(cxx, Math.max(top, cyy), cxx + cardW, Math.min(top + area, cyy + cardH), mm::alternar, null));
            boolean temAjustes = !m.ajustes.isEmpty();
            if (temAjustes) {
                Component aj = t("Ajustes »");
                int ax = cxx + cardW - 6 - f.width(aj);
                boolean sobreAj = dentro(mx, my, ax - 3, cyy + cardH - 16, cxx + cardW, cyy + cardH);
                g.drawString(f, aj, ax, cyy + cardH - 13, sobreAj ? tema() : 0xFF999999, false);
                areas.add(new Area(ax - 3, Math.max(top, cyy + cardH - 16), cxx + cardW, Math.min(top + area, cyy + cardH), () -> { aberto = mm; rolagem = 0; }, null));
            }
        }
        g.disableScissor();
    }

    private void ajustes(GuiGraphics g, int mx, int my, int x, int y, int w, int h) {
        Font f = font;
        Modulo m = aberto;
        Component voltar = t("« Voltar");
        boolean sobreV = dentro(mx, my, x, y, x + f.width(voltar) + 4, y + 12);
        g.drawString(f, voltar, x, y + 2, sobreV ? tema() : 0xFFAAAAAA, false);
        areas.add(new Area(x, y, x + f.width(voltar) + 4, y + 12, () -> { aberto = null; rolagem = 0; }, null));
        g.drawString(f, t(m.nome), x + f.width(voltar) + 12, y + 2, 0xFFFFFFFF, false);
        pilula(g, x + w - 24, y + 1, m.on);
        areas.add(new Area(x + w - 24, y, x + w, y + 12, m::alternar, null));
        g.drawString(f, t(cortar(f, m.desc, w)), x, y + 16, 0xFF808088, false);

        int top = y + 30, area = h - 30, linha = 22;
        List<Ajuste> lista = m.ajustes;
        int extras = m instanceof ModHud ? 2 : 1;
        rolagemMax = Math.max(0, (lista.size() + extras) * linha - area);
        rolagem = Math.max(0, Math.min(rolagemMax, rolagem));
        int ctrlX = x + w - 150;

        g.enableScissor(x, top, x + w, top + area);
        int ry = top - (int) rolagem;
        for (Ajuste a : lista) {
            boolean visivel = ry + linha > top && ry < top + area;
            g.fill(x, ry, x + w, ry + linha - 2, 0xFF1C1C24);
            g.drawString(f, t(a.nome), x + 6, ry + 6, 0xFFDDDDDD, false);
            if (a instanceof Ajuste.Bool b) {
                pilula(g, x + w - 30, ry + 5, b.v);
                if (visivel) areas.add(new Area(x + w - 30, ry + 3, x + w - 4, ry + 17, () -> { b.v = !b.v; m.aoMudar(); m.salvar(); }, null));
            } else if (a instanceof Ajuste.Num n) {
                int sx1 = ctrlX, sx2 = x + w - 44;
                int ym = ry + 10;
                double p = (n.v - n.min) / (n.max - n.min);
                g.fill(sx1, ym - 1, sx2, ym + 1, 0xFF3A3A48);
                g.fill(sx1, ym - 1, sx1 + (int) ((sx2 - sx1) * p), ym + 1, tema());
                int kx = sx1 + (int) ((sx2 - sx1) * p);
                g.fill(kx - 2, ym - 4, kx + 2, ym + 4, 0xFFFFFFFF);
                Component val = t(n.texto());
                g.drawString(f, val, x + w - 6 - f.width(val), ry + 6, 0xFFFFFFFF, false);
                if (visivel) {
                    DoubleConsumer arr = mxv -> { n.set(n.min + (n.max - n.min) * Math.max(0, Math.min(1, (mxv - sx1) / (double) (sx2 - sx1)))); m.aoMudar(); };
                    areas.add(new Area(sx1 - 3, ry + 2, sx2 + 3, ry + 18, null, arr));
                }
            } else if (a instanceof Ajuste.Cor c) {
                int[] pal = Ajuste.Cor.PALETA;
                int sx = x + w - 6 - pal.length * 9;
                for (int i = 0; i < pal.length; i++) {
                    int qx = sx + i * 9;
                    final int cor = pal[i];
                    g.fill(qx, ry + 6, qx + 8, ry + 14, cor);
                    if (c.v == cor) borda(g, qx - 1, ry + 5, qx + 9, ry + 15, tema());
                    if (visivel) areas.add(new Area(qx, ry + 5, qx + 8, ry + 15, () -> { c.v = cor; m.aoMudar(); m.salvar(); }, null));
                }
            } else if (a instanceof Ajuste.Escolha e) {
                Component v = t("«  " + e.atual() + "  »");
                int bx = x + w - 6 - f.width(v);
                g.drawString(f, v, bx, ry + 6, tema(), false);
                if (visivel) areas.add(new Area(bx - 4, ry + 2, x + w - 2, ry + 18, () -> { e.proxima(); m.aoMudar(); m.salvar(); }, null));
            }
            ry += linha;
        }
        if (m instanceof ModHud) {
            botaoLinha(g, mx, my, x, ry, w, "Mudar posição (Editar HUD)", visivel(ry, top, area, linha), () -> minecraft.setScreen(new HudEditor(this)));
            ry += linha;
        }
        botaoLinha(g, mx, my, x, ry, w, "Voltar ao padrão", visivel(ry, top, area, linha), () -> { m.resetar(); m.salvar(); });
        g.disableScissor();
    }

    private static boolean visivel(int ry, int top, int area, int linha) { return ry + linha > top && ry < top + area; }

    private void botaoLinha(GuiGraphics g, int mx, int my, int x, int ry, int w, String nome, boolean visivel, Runnable acao) {
        boolean sobre = dentro(mx, my, x, ry, x + w, ry + 20);
        g.fill(x, ry, x + w, ry + 20, sobre ? 0xFF2A2A36 : 0xFF1C1C24);
        g.drawString(font, t(nome), x + 6, ry + 6, tema(), false);
        if (visivel) areas.add(new Area(x, ry, x + w, ry + 20, acao, null));
    }

    private void pilula(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 20, y + 9, on ? tema() : 0xFF44444F);
        int k = on ? x + 12 : x + 1;
        g.fill(k, y + 1, k + 7, y + 8, 0xFFFFFFFF);
    }

    private static void borda(GuiGraphics g, int x1, int y1, int x2, int y2, int cor) {
        g.fill(x1, y1, x2, y1 + 1, cor);
        g.fill(x1, y2 - 1, x2, y2, cor);
        g.fill(x1, y1, x1 + 1, y2, cor);
        g.fill(x2 - 1, y1, x2, y2, cor);
    }

    private static boolean dentro(double mx, double my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }

    // ================================================================ mouse

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        if (e.button() == 0) {
            // de tras para frente: o mais especifico (adicionado por ultimo) ganha
            for (int i = areas.size() - 1; i >= 0; i--) {
                Area a = areas.get(i);
                if (dentro(e.x(), e.y(), a.x1, a.y1, a.x2, a.y2)) {
                    if (a.arrasto != null) { arrastando = a; a.arrasto.accept(e.x()); }
                    else if (a.acao != null) a.acao.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(e, duplo);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (arrastando != null) { arrastando.arrasto.accept(e.x()); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (arrastando != null) { arrastando = null; Mang0Client.salvar(); return true; }
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        rolagem -= sy * 20;
        rolagem = Math.max(0, Math.min(rolagemMax, rolagem));
        return true;
    }

    /** Corta o texto com "…" para caber na largura (usando a fonte do client). */
    private String cortar(net.minecraft.client.gui.Font f, String s, int w) {
        if (f.width(t(s)) <= w) return s;
        while (s.length() > 1 && f.width(t(s + "…")) > w) s = s.substring(0, s.length() - 1);
        return s.trim() + "…";
    }
}

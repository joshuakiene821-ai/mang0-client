package com.mang0.gui;

import com.mang0.Mang0Client;
import com.mang0.mods.ModHud;
import com.mang0.mods.Modulos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Arraste os elementos do HUD com o mouse. Roda do mouse em cima = muda o tamanho. */
public class HudEditor extends Screen {
    private final Screen anterior;
    private ModHud segurando;
    private double offX, offY;
    private static final int IMA = 4; // distancia para "grudar" no centro e nas bordas

    public HudEditor(Screen anterior) {
        super(Component.literal("Editar HUD"));
        this.anterior = anterior;
    }

    @Override
    public void onClose() {
        Mang0Client.salvar();
        minecraft.setScreen(anterior);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x50000000);
    }

    private ModHud sob(double mx, double my) {
        for (int i = Modulos.HUD.size() - 1; i >= 0; i--) {
            ModHud m = Modulos.HUD.get(i);
            if (!m.on) continue;
            int x = m.x(width), y = m.y(height);
            if (mx >= x && mx < x + m.larguraTela() && my >= y && my < y + m.alturaTela()) return m;
        }
        return null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        int tema = Mang0Client.cfg.tema;
        // linhas do centro
        g.fill(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        g.fill(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);

        ModHud sobre = segurando != null ? segurando : sob(mx, my);
        for (ModHud m : Modulos.HUD) {
            if (!m.on) continue;
            m.render(g, minecraft, true);
            int x = m.x(width), y = m.y(height), w = Math.max(8, m.larguraTela()), h = Math.max(8, m.alturaTela());
            int cor = m == sobre ? tema : 0x80FFFFFF;
            g.fill(x - 1, y - 1, x + w + 1, y, cor);
            g.fill(x - 1, y + h, x + w + 1, y + h + 1, cor);
            g.fill(x - 1, y, x, y + h, cor);
            g.fill(x + w, y, x + w + 1, y + h, cor);
            if (m == sobre) g.drawString(font, Mang0Client.txt(m.nome + "  " + String.format("%.1fx", m.tamanho.v)), x, y - 10 < 0 ? y + h + 2 : y - 10, tema, true);
        }

        Component dica = Mang0Client.txt("Arraste = mover · Roda = tamanho · Botão direito = esconder");
        int dy = height / 2 - 40;
        g.fill((width - font.width(dica)) / 2 - 5, dy - 3, (width + font.width(dica)) / 2 + 5, dy + 11, 0xB0000000);
        g.drawString(font, dica, (width - font.width(dica)) / 2, dy, 0xFFFFFFFF, true);
        botao(g, mx, my, "Mods", width / 2 - 104, height - 18, 100);
        botao(g, mx, my, "Resetar posições", width / 2 + 4, height - 18, 100);
    }

    private void botao(GuiGraphics g, int mx, int my, String nome, int x, int y, int w) {
        boolean s = mx >= x && mx < x + w && my >= y && my < y + 14;
        g.fill(x, y, x + w, y + 14, s ? (Mang0Client.cfg.tema & 0x00FFFFFF) | 0xC0000000 : 0xC0101016);
        Component c = Mang0Client.txt(nome);
        g.drawString(font, c, x + (w - font.width(c)) / 2, y + 3, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
        double mx = e.x(), my = e.y();
        if (my >= height - 18 && my < height - 4) {
            if (mx >= width / 2 - 104 && mx < width / 2 - 4) { minecraft.setScreen(new ModMenu(this)); return true; }
            if (mx >= width / 2 + 4 && mx < width / 2 + 104) { for (ModHud m : Modulos.HUD) m.resetarPosicao(); Mang0Client.salvar(); return true; }
        }
        ModHud m = sob(mx, my);
        if (m != null) {
            if (e.button() == 1) { m.alternar(); return true; }
            segurando = m;
            offX = mx - m.x(width);
            offY = my - m.y(height);
            return true;
        }
        return super.mouseClicked(e, duplo);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (segurando == null) return super.mouseDragged(e, dx, dy);
        ModHud m = segurando;
        double nx = e.x() - offX, ny = e.y() - offY;
        int w = m.larguraTela(), h = m.alturaTela();
        // ima: centro e bordas
        if (Math.abs(nx + w / 2.0 - width / 2.0) < IMA) nx = width / 2.0 - w / 2.0;
        if (Math.abs(ny + h / 2.0 - height / 2.0) < IMA) ny = height / 2.0 - h / 2.0;
        if (nx < IMA) nx = 0;
        if (ny < IMA) ny = 0;
        if (nx + w > width - IMA) nx = width - w;
        if (ny + h > height - IMA) ny = height - h;
        m.fx = Math.max(0, Math.min(1, nx / width));
        m.fy = Math.max(0, Math.min(1, ny / height));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (segurando != null) { segurando = null; Mang0Client.salvar(); return true; }
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        ModHud m = sob(mx, my);
        if (m != null) { m.tamanho.set(m.tamanho.v + (sy > 0 ? 0.1 : -0.1)); Mang0Client.salvar(); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}

package com.mang0.mods;

import com.mang0.Config;
import com.mang0.Mang0Client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Mod que aparece na tela e pode ser arrastado no editor de HUD. */
public abstract class ModHud extends Modulo {
    /** Posicao como fracao da tela (0 a 1), para funcionar em qualquer resolucao. */
    public double fx, fy;
    private final double pfx, pfy;
    public final Ajuste.Num tamanho;
    public final Ajuste.Cor corTexto;
    public final Ajuste.Bool fundo, sombra;
    /** Tamanho do ultimo desenho (sem escala). */
    public int w = 40, h = 12;

    protected ModHud(String id, String nome, String desc, boolean on, double fx, double fy) {
        super(id, nome, desc, Cat.HUD, on);
        this.fx = fx; this.fy = fy; this.pfx = fx; this.pfy = fy;
        tamanho = num("tamanho", "Tamanho", 1.0, 0.5, 2.5, 0.1, "x");
        corTexto = cor("cor", "Cor do texto", 0xFFFFFFFF);
        fundo = bool("fundo", "Fundo", true);
        sombra = bool("sombra", "Sombra no texto", true);
    }

    /** Desenha em (0,0) e atualiza w/h. */
    public abstract void desenhar(GuiGraphics g, Minecraft mc, boolean exemplo);

    public float escala() { return (float) tamanho.v; }
    public int larguraTela() { return Math.round(w * escala()); }
    public int alturaTela() { return Math.round(h * escala()); }

    public int x(int W) { return (int) Math.max(0, Math.min(W - larguraTela(), Math.round(fx * W))); }
    public int y(int H) { return (int) Math.max(0, Math.min(H - alturaTela(), Math.round(fy * H))); }

    public void render(GuiGraphics g, Minecraft mc, boolean exemplo) {
        int W = g.guiWidth(), H = g.guiHeight();
        g.pose().pushMatrix();
        g.pose().translate(x(W), y(H));
        g.pose().scale(escala(), escala());
        desenhar(g, mc, exemplo);
        g.pose().popMatrix();
    }

    // ---------------------------------------------------------------- ajudantes de desenho

    protected void caixa(GuiGraphics g, int w, int h) {
        if (fundo.v) g.fill(0, 0, w, h, 0x78000000);
    }

    protected void texto(GuiGraphics g, Font f, Component c, int x, int y, int cor) {
        g.drawString(f, c, x, y, cor, sombra.v);
    }

    /** Caixa com linhas de texto (o caso mais comum). */
    protected void linhas(GuiGraphics g, Minecraft mc, List<Component> ls) {
        Font f = mc.font;
        int lw = 0;
        for (Component c : ls) lw = Math.max(lw, f.width(c));
        w = lw + 8;
        h = ls.size() * 10 + 5;
        caixa(g, w, h);
        int y = 3;
        for (Component c : ls) { texto(g, f, c, 4, y, corTexto.v); y += 10; }
    }

    protected Component t(String s) { return Mang0Client.txt(s); }

    public void resetarPosicao() { fx = pfx; fy = pfy; }

    @Override
    public void resetar() { super.resetar(); resetarPosicao(); }

    @Override
    public void carregar(Config.ModSave s) {
        super.carregar(s);
        if (s != null && s.x >= 0 && s.y >= 0) { fx = s.x; fy = s.y; }
    }

    @Override
    public Config.ModSave paraSalvar() {
        Config.ModSave s = super.paraSalvar();
        s.x = fx; s.y = fy;
        return s;
    }
}

package com.mang0.mods;

import com.mang0.Config;
import com.mang0.Mang0Client;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Um mod do client (FPS, Zoom, Mira...). */
public abstract class Modulo {
    public enum Cat {
        HUD("HUD"), VISUAL("Visual"), JOGO("Jogo");
        public final String nome;
        Cat(String n) { nome = n; }
    }

    public final String id, nome, desc;
    public final Cat cat;
    public boolean on;
    private final boolean padraoOn;
    public final List<Ajuste> ajustes = new ArrayList<>();

    protected Modulo(String id, String nome, String desc, Cat cat, boolean padraoOn) {
        this.id = id; this.nome = nome; this.desc = desc; this.cat = cat; this.on = padraoOn; this.padraoOn = padraoOn;
    }

    protected Ajuste.Bool bool(String id, String nome, boolean p) { Ajuste.Bool a = new Ajuste.Bool(id, nome, p); ajustes.add(a); return a; }
    protected Ajuste.Num num(String id, String nome, double p, double min, double max, double passo, String un) {
        Ajuste.Num a = new Ajuste.Num(id, nome, p, min, max, passo, un); ajustes.add(a); return a;
    }
    protected Ajuste.Cor cor(String id, String nome, int p) { Ajuste.Cor a = new Ajuste.Cor(id, nome, p); ajustes.add(a); return a; }
    protected Ajuste.Escolha escolha(String id, String nome, int p, String... op) { Ajuste.Escolha a = new Ajuste.Escolha(id, nome, p, op); ajustes.add(a); return a; }

    /** Chamado a cada tick do jogo (so quando ligado, a nao ser que o mod diga o contrario). */
    public void tick(Minecraft mc) {}

    /** Chamado quando o mod e ligado ou desligado. */
    public void aoMudar() {}

    public void alternar() { on = !on; aoMudar(); salvar(); }

    public void resetar() {
        on = padraoOn;
        for (Ajuste a : ajustes) {
            if (a instanceof Ajuste.Bool b) b.v = b.padrao;
            else if (a instanceof Ajuste.Num n) n.v = n.padrao;
            else if (a instanceof Ajuste.Cor c) c.v = c.padrao;
            else if (a instanceof Ajuste.Escolha e) e.v = e.padrao;
        }
        aoMudar();
    }

    // ---------------------------------------------------------------- salvar / carregar

    public void carregar(Config.ModSave s) {
        if (s == null) return;
        on = s.on;
        for (Ajuste a : ajustes) {
            if (a instanceof Ajuste.Bool b && s.bools.containsKey(a.id)) b.v = s.bools.get(a.id);
            else if (a instanceof Ajuste.Num n && s.nums.containsKey(a.id)) n.set(s.nums.get(a.id));
            else if (a instanceof Ajuste.Cor c && s.ints.containsKey(a.id)) c.v = s.ints.get(a.id);
            else if (a instanceof Ajuste.Escolha e && s.ints.containsKey(a.id)) e.v = s.ints.get(a.id);
        }
    }

    public Config.ModSave paraSalvar() {
        Config.ModSave s = new Config.ModSave();
        s.on = on;
        for (Ajuste a : ajustes) {
            if (a instanceof Ajuste.Bool b) s.bools.put(a.id, b.v);
            else if (a instanceof Ajuste.Num n) s.nums.put(a.id, n.v);
            else if (a instanceof Ajuste.Cor c) s.ints.put(a.id, c.v);
            else if (a instanceof Ajuste.Escolha e) s.ints.put(a.id, e.v);
        }
        return s;
    }

    public void salvar() { Mang0Client.salvar(); }
}

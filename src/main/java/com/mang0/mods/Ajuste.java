package com.mang0.mods;

/** Um ajuste de um mod: liga/desliga, numero (barra), cor ou escolha. */
public abstract class Ajuste {
    public final String id, nome;

    protected Ajuste(String id, String nome) { this.id = id; this.nome = nome; }

    public static class Bool extends Ajuste {
        public boolean v;
        public final boolean padrao;
        public Bool(String id, String nome, boolean padrao) { super(id, nome); this.v = padrao; this.padrao = padrao; }
    }

    public static class Num extends Ajuste {
        public double v;
        public final double padrao, min, max, passo;
        public final String unidade;
        public Num(String id, String nome, double padrao, double min, double max, double passo, String unidade) {
            super(id, nome); this.v = padrao; this.padrao = padrao; this.min = min; this.max = max; this.passo = passo; this.unidade = unidade;
        }
        public void set(double x) {
            x = Math.max(min, Math.min(max, x));
            this.v = Math.round(x / passo) * passo;
        }
        public String texto() {
            boolean inteiro = passo >= 1;
            return (inteiro ? String.valueOf((long) Math.round(v)) : String.format("%.1f", v)) + unidade;
        }
    }

    public static class Cor extends Ajuste {
        public static final int[] PALETA = {0xFFFFFFFF, 0xFFFFB300, 0xFFFF8A00, 0xFFFF5722, 0xFFE53935, 0xFFEC407A,
                0xFFAB47BC, 0xFF5C6BC0, 0xFF29B6F6, 0xFF26C6DA, 0xFF43A047, 0xFF9CCC65, 0xFFFFEE58, 0xFF9E9E9E, 0xFF000000};
        public int v;
        public final int padrao;
        public Cor(String id, String nome, int padrao) { super(id, nome); this.v = padrao; this.padrao = padrao; }
    }

    public static class Escolha extends Ajuste {
        public int v;
        public final int padrao;
        public final String[] opcoes;
        public Escolha(String id, String nome, int padrao, String... opcoes) { super(id, nome); this.v = padrao; this.padrao = padrao; this.opcoes = opcoes; }
        public String atual() { return opcoes[Math.floorMod(v, opcoes.length)]; }
        public void proxima() { v = (v + 1) % opcoes.length; }
    }
}

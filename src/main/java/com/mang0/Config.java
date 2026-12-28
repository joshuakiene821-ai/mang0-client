package com.mang0;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tudo o que o jogador configura, salvo em config/mang0client.json. */
public class Config {
    /** Estado de cada mod (ligado, posicao no HUD e ajustes). */
    public Map<String, ModSave> mods = new LinkedHashMap<>();
    /** Cor principal do client. */
    public int tema = 0xFFFFB300;
    /** Ultimo servidor em que jogou (o launcher usa para entrar direto). */
    public String lastServer = "";
    public int versao = 0;

    public static class ModSave {
        public boolean on;
        public double x = -1, y = -1;
        public Map<String, Double> nums = new HashMap<>();
        public Map<String, Boolean> bools = new HashMap<>();
        public Map<String, Integer> ints = new HashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("mang0client.json"); }

    public static Config load() {
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                Config c = GSON.fromJson(r, Config.class);
                if (c != null) {
                    if (c.mods == null) c.mods = new LinkedHashMap<>();
                    if (c.lastServer == null) c.lastServer = "";
                    return c;
                }
            } catch (Exception e) {
                System.err.println("[Mang0 Client] config invalido, usando o padrao: " + e.getMessage());
            }
        }
        return new Config();
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) { GSON.toJson(this, w); }
        } catch (Exception e) {
            System.err.println("[Mang0 Client] nao consegui salvar o config: " + e.getMessage());
        }
    }
}

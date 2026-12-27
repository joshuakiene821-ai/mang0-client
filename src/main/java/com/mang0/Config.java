package com.mang0;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opcoes do client, salvas em config/mang0client.json. */
public class Config {
    // HUD
    public boolean fps = true;
    public boolean cps = true;
    public boolean coords = false;
    public boolean ping = true;
    public boolean armor = true;
    public boolean keys = true;
    // visual
    public boolean font = true;
    public int swing = 0; // 0 normal, 1 rapido, 2 lento
    public boolean freelook = true;
    public boolean titleLogo = true;
    // cantos: 0 cima-esquerda, 1 cima-direita, 2 baixo-esquerda, 3 baixo-direita
    public int posInfo = 0;
    public int posKeys = 0;
    public int posArmor = 3;
    public int color = 0xFFFFB300;
    public boolean clock = false;      // relogio de verdade
    public boolean speed = false;      // velocidade (blocos por segundo)
    public boolean hudOn = true;       // esconder/mostrar o HUD inteiro
    // jogo
    public boolean smallHands = false; // itens menores na mao
    public boolean noFire = false;     // sem fogo na tela
    public int zoom = 1;               // 0 = 2x, 1 = 4x, 2 = 8x
    public boolean autoSprint = false; // correr sozinho
    public boolean fpsBoost = false;
    // UI
    public int menuAlpha = 1;          // 0 = claro, 1 = medio, 2 = escuro
    // ultimo servidor em que jogou (o launcher usa para entrar direto)
    public String lastServer = "";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("mang0client.json"); }

    public static Config load() {
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                Config c = GSON.fromJson(r, Config.class);
                if (c != null) return c;
            } catch (Exception e) {
                System.err.println("[Mang0 Client] config invalido, usando o padrao: " + e.getMessage());
            }
        }
        Config c = new Config();
        c.save();
        return c;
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

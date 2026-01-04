package com.udpsendtofailed.glitch;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

public class GlitchConfig {
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("glitch.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Core
    public boolean visualGlitching = true;
    public boolean audioGlitching = true;
    public boolean hudGlitching = true;
    public boolean glitchOnWorldJoin = false;
    public boolean falseDecayVisuals = true;
    public boolean fakeItemBreak = true;
    public boolean deadClicks = true;
    public boolean hotbarGlitch = true;
    public boolean chatGaslighting = true;
    public boolean vertigo = true;
    public boolean treacherousBridging = true;

    public long currentSeed = System.nanoTime();

    private static GlitchConfig INSTANCE;

    public static GlitchConfig getInstance() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, GlitchConfig.class);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (INSTANCE == null) INSTANCE = new GlitchConfig();
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
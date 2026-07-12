package com.pixelforge.sniffershollow.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class HollowConfig {
    // --- Cozy visuals ---
    public boolean glowEnabled = true;       // soft white glow (non-scary mode)
    public boolean fogMistEnabled = true;    // low ground mist + wisps
    public boolean ambientSounds = true;     // gentle idle hum
    public int particleDensity = 2;          // 0 (off) to 5 (lots)
    public float soundVolume = 0.35f;        // 0.0 to 1.0
    public int treasureCooldownSeconds = 45; // befriended gift interval

    // --- SCARE KIT (master switch first) ---
    public boolean scaryMode = true;         // turn ALL scares off with false
    public boolean stareAtPlayer = true;     // always turns to face you
    public boolean redEyes = true;           // glowing red eyes + dark wisps
    public boolean weepingAngel = true;      // freezes when watched, creeps when not
    public boolean darknessPulse = true;     // darkness vignette when near
    public boolean teleportScare = true;     // teleports behind you if you stare too long
    public boolean heartbeat = true;         // warden heartbeat, faster as it nears
    public double approachSpeed = 1.0;        // creep speed when unseen
    public boolean whispers = true;          // faint sounds before you see it
    public boolean glowThroughWalls = true;  // outline visible through terrain
    public boolean noticeStinger = true;     // shriek the moment it first sees you
    public boolean dreadAura = true;         // slows you when it's very close
    public boolean nauseaWhenClose = false;  // screen-warp when very close (intense; opt-in)
    public boolean escalate = true;          // gets faster the longer it stalks you

    // --- HUNTER / JUMPSCARE MODE ---
    public boolean aggressiveMode = true;    // fast chaser instead of slow dread
    public boolean attackPlayer = true;      // deals melee damage on contact
    public double attackDamage = 4.0;         // half-hearts x2 = hearts; 4.0 = 2 hearts
    public double huntSpeed = 1.8;            // chase speed multiplier
    public boolean jumpscare = true;          // scream + smoke burst on hit
    public boolean rampageOnHit = true;       // attacking it makes it go berserk
    public double rampageSpeed = 2.6;         // berserk chase speed multiplier
    public boolean lockCameraOnHit = true;    // snaps your view to it when you hit it

    // --- Natural night/cave spawning ---
    public boolean nightCaveSpawning = false; // Hollow Sniffer no longer natural-spawns
    public float spawnChance = 0.35f;
    public int worldwideLimit = 1;
    public int maxNearby = 4;
    public int maxGroupSize = 1;

    // --- Stalking Axle ---
    public boolean axleSpawning = true;
    public float axleSpawnChance = 0.7f;     // frequent
    public int axleLimit = 3;                // up to 3 stalking at once
    public double axleSpeed = 0.38;          // base; phase 3 is 1.6×
    public double axleDamage = 5.0;          // 2.5 hearts per hit

    public static HollowConfig INSTANCE = new HollowConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("sniffers-hollow.json");
    }

    public static void load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    HollowConfig loaded = GSON.fromJson(r, HollowConfig.class);
                    if (loaded != null) INSTANCE = loaded;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            INSTANCE = new HollowConfig();
        }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(path())) {
            GSON.toJson(INSTANCE, w);
        } catch (Exception ignored) {}
    }
}

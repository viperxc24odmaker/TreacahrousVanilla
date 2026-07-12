package com.pixelforge.sniffershollow.client;

import com.pixelforge.sniffershollow.config.HollowConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public class HollowConfigScreen extends Screen {

    private static final int COL_W = 140;
    private static final int COL_GAP = 8;
    private static final int ROW_H = 19;
    private static final int PER_COL = 9;
    private static final int START_Y = 30;

    @FunctionalInterface
    private interface WFactory {
        ClickableWidget make(int x, int y);
    }

    private final List<WFactory> factories = new ArrayList<>();

    public HollowConfigScreen() {
        super(Text.literal("Sniffer's Hollow \u2014 Settings"));
    }

    @Override
    protected void init() {
        factories.clear();
        HollowConfig c = HollowConfig.INSTANCE;

        // --- Scare toggles ---
        toggle("Scary Mode", () -> c.scaryMode, v -> c.scaryMode = v);
        toggle("Stare", () -> c.stareAtPlayer, v -> c.stareAtPlayer = v);
        toggle("Red Eyes", () -> c.redEyes, v -> c.redEyes = v);
        toggle("Weeping Angel", () -> c.weepingAngel, v -> c.weepingAngel = v);
        toggle("Darkness Pulse", () -> c.darknessPulse, v -> c.darknessPulse = v);
        toggle("Teleport Scare", () -> c.teleportScare, v -> c.teleportScare = v);
        toggle("Heartbeat", () -> c.heartbeat, v -> c.heartbeat = v);
        toggle("Whispers", () -> c.whispers, v -> c.whispers = v);
        toggle("Glow Thru Walls", () -> c.glowThroughWalls, v -> c.glowThroughWalls = v);
        toggle("Notice Stinger", () -> c.noticeStinger, v -> c.noticeStinger = v);
        toggle("Dread Aura", () -> c.dreadAura, v -> c.dreadAura = v);
        toggle("Nausea (intense)", () -> c.nauseaWhenClose, v -> c.nauseaWhenClose = v);
        toggle("Escalate", () -> c.escalate, v -> c.escalate = v);
        toggle("Aggressive", () -> c.aggressiveMode, v -> c.aggressiveMode = v);
        toggle("Attack", () -> c.attackPlayer, v -> c.attackPlayer = v);
        toggle("Jumpscare", () -> c.jumpscare, v -> c.jumpscare = v);
        toggle("Rampage On Hit", () -> c.rampageOnHit, v -> c.rampageOnHit = v);
        toggle("Cam Lock", () -> c.lockCameraOnHit, v -> c.lockCameraOnHit = v);
        toggle("Axle Spawning", () -> c.axleSpawning, v -> c.axleSpawning = v);

        // --- Cozy toggles ---
        toggle("Ambient Sounds", () -> c.ambientSounds, v -> c.ambientSounds = v);
        toggle("Glow", () -> c.glowEnabled, v -> c.glowEnabled = v);
        toggle("Fog / Mist", () -> c.fogMistEnabled, v -> c.fogMistEnabled = v);

        // --- Numeric sliders ---
        slider("Particles", 0, 5, true, c.particleDensity, v -> c.particleDensity = (int) v);
        slider("Sound Vol", 0, 1, false, c.soundVolume, v -> c.soundVolume = (float) v);
        slider("Creep Speed", 0.2, 2.0, false, c.approachSpeed, v -> c.approachSpeed = v);
        slider("Attack Dmg", 0, 12, false, c.attackDamage, v -> c.attackDamage = v);
        slider("Hunt Speed", 1.0, 3.0, false, c.huntSpeed, v -> c.huntSpeed = v);
        slider("Rampage Speed", 1.5, 4.0, false, c.rampageSpeed, v -> c.rampageSpeed = v);
        slider("Axle Chance", 0, 1, false, c.axleSpawnChance, v -> c.axleSpawnChance = (float) v);
        slider("Axle Limit", 1, 8, true, c.axleLimit, v -> c.axleLimit = (int) v);
        slider("Axle Speed", 0.2, 1.0, false, c.axleSpeed, v -> c.axleSpeed = v);
        slider("Axle Damage", 1, 20, false, c.axleDamage, v -> c.axleDamage = v);
        slider("Spawn Chance", 0, 1, false, c.spawnChance, v -> c.spawnChance = (float) v);
        slider("World Limit", 1, 8, true, c.worldwideLimit, v -> c.worldwideLimit = (int) v);
        slider("Max Nearby", 0, 12, true, c.maxNearby, v -> c.maxNearby = (int) v);
        slider("Group Size", 1, 6, true, c.maxGroupSize, v -> c.maxGroupSize = (int) v);
        slider("Gift Secs", 5, 120, true, c.treasureCooldownSeconds, v -> c.treasureCooldownSeconds = (int) v);

        // Lay out into auto-centered columns
        int n = factories.size();
        int cols = (n + PER_COL - 1) / PER_COL;
        int totalW = cols * COL_W + (cols - 1) * COL_GAP;
        int sx = this.width / 2 - totalW / 2;
        for (int i = 0; i < n; i++) {
            int col = i / PER_COL;
            int row = i % PER_COL;
            int x = sx + col * (COL_W + COL_GAP);
            int y = START_Y + row * ROW_H;
            this.addDrawableChild(factories.get(i).make(x, y));
        }

        // Buttons row: Reset + Done
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset Defaults"), b -> {
            HollowConfig.INSTANCE = new HollowConfig();
            this.clearAndInit();
        }).dimensions(this.width / 2 - 125, this.height - 28, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done (save)"), b -> {
            HollowConfig.save();
            this.close();
        }).dimensions(this.width / 2 + 5, this.height - 28, 120, 20).build());
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        factories.add((x, y) -> ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            boolean nv = !get.getAsBoolean();
            set.accept(nv);
            b.setMessage(label(name, nv));
        }).dimensions(x, y, COL_W, 18).build());
    }

    private void slider(String name, double min, double max, boolean isInt, double current, DoubleConsumer set) {
        factories.add((x, y) -> new ConfigSlider(x, y, COL_W, 18, name, min, max, isInt, current, set));
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "\u00a7aON" : "\u00a7cOFF"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }

    private static class ConfigSlider extends SliderWidget {
        private final String name;
        private final double min;
        private final double max;
        private final boolean isInt;
        private final DoubleConsumer setter;

        ConfigSlider(int x, int y, int w, int h, String name, double min, double max,
                     boolean isInt, double current, DoubleConsumer setter) {
            super(x, y, w, h, Text.literal(name), (current - min) / (max - min));
            this.name = name;
            this.min = min;
            this.max = max;
            this.isInt = isInt;
            this.setter = setter;
            updateMessage();
        }

        private double real() {
            double v = min + this.value * (max - min);
            return isInt ? Math.round(v) : v;
        }

        @Override
        protected void updateMessage() {
            double v = real();
            String s = isInt ? String.valueOf((int) v) : String.format("%.2f", v);
            setMessage(Text.literal(name + ": " + s));
        }

        @Override
        protected void applyValue() {
            setter.accept(real());
        }
    }
}

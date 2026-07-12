package com.pixelforge.sniffershollow.rage;

import com.pixelforge.sniffershollow.entity.HollowSnifferEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.World;

/**
 * Tracks whether a Hollow Sniffer is currently raging, and where.
 * While active, mobs that load inside the zone are removed (no respawning)
 * until the rage ends.
 */
public final class RageState {
    private static boolean active = false;
    private static World world;
    private static double x, y, z, radius;

    private RageState() {}

    public static void set(World w, double px, double py, double pz, double r) {
        active = true;
        world = w;
        x = px;
        y = py;
        z = pz;
        radius = r;
    }

    public static void clear() {
        active = false;
        world = null;
    }

    public static boolean blocks(Entity e) {
        if (!active || world == null || e.getWorld() != world) return false;
        if (!(e instanceof MobEntity)) return false;       // never touch players, items, xp, projectiles
        if (e instanceof HollowSnifferEntity) return false; // never delete the hunter itself
        double dx = e.getX() - x, dy = e.getY() - y, dz = e.getZ() - z;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}

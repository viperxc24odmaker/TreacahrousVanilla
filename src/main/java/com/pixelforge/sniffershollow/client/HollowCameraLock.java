package com.pixelforge.sniffershollow.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Forces the local player's view to stare at a target entity for a short time. */
public final class HollowCameraLock {
    private static Entity target;
    private static int ticks;

    private HollowCameraLock() {}

    public static void lock(Entity e, int durationTicks) {
        target = e;
        ticks = durationTicks;
    }

    public static void tick(MinecraftClient client) {
        if (ticks <= 0 || target == null) { target = null; return; }
        if (client.player == null || !target.isAlive() || target.isRemoved()) {
            target = null;
            ticks = 0;
            return;
        }

        Vec3d eye = client.player.getEyePos();
        Vec3d tp = target.getPos().add(0, target.getHeight() * 0.5, 0);
        double dx = tp.x - eye.x;
        double dy = tp.y - eye.y;
        double dz = tp.z - eye.z;

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float pitch = (float) MathHelper.clamp(-Math.toDegrees(Math.atan2(dy, horiz)), -90.0, 90.0);

        client.player.setYaw(yaw);
        client.player.prevYaw = yaw;
        client.player.setPitch(pitch);
        client.player.prevPitch = pitch;

        ticks--;
    }
}

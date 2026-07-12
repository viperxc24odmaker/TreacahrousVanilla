package com.pixelforge.sniffershollow.spawn;

import com.pixelforge.sniffershollow.SniffersHollow;
import com.pixelforge.sniffershollow.config.HollowConfig;
import com.pixelforge.sniffershollow.entity.StalkingAxleEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public class HollowSpawner {
    private static int cooldown = 0;

    public static void tick(ServerWorld world) {
        HollowConfig cfg = HollowConfig.INSTANCE;
        if (!cfg.axleSpawning) return;
        if (cooldown-- > 0) return;
        cooldown = 160; // ~8s between attempts

        int total = 0;
        for (Entity e : world.iterateEntities()) {
            if (e instanceof StalkingAxleEntity) total++;
        }
        if (total >= cfg.axleLimit) return;

        Random rand = world.getRandom();
        for (PlayerEntity player : world.getPlayers()) {
            if (total >= cfg.axleLimit) return;
            if (rand.nextFloat() > cfg.axleSpawnChance) continue;

            double ang = rand.nextDouble() * Math.PI * 2.0;
            double d = 16.0 + rand.nextDouble() * 16.0;
            int x = (int) (player.getX() + Math.cos(ang) * d);
            int z = (int) (player.getZ() + Math.sin(ang) * d);
            BlockPos spot = findSpot(world, x, z, (int) player.getY() + 6, (int) player.getY() - 12);
            if (spot == null) continue;

            StalkingAxleEntity a = new StalkingAxleEntity(SniffersHollow.STALKING_AXLE, world);
            a.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5,
                    rand.nextFloat() * 360.0f, 0.0f);
            a.setPersistent();
            world.spawnEntity(a);
            total++;
            world.spawnParticles(ParticleTypes.SMOKE, a.getX(), a.getY() + 0.4, a.getZ(), 8, 0.3, 0.3, 0.3, 0.01);
        }
    }

    private static BlockPos findSpot(ServerWorld world, int x, int z, int topY, int botY) {
        for (int y = topY; y >= botY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!world.getBlockState(p.down()).isAir()
                    && world.getBlockState(p).isAir()
                    && world.getBlockState(p.up()).isAir()) {
                return p;
            }
        }
        return null;
    }
}

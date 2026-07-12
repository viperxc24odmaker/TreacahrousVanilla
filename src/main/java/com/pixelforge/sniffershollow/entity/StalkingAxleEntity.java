package com.pixelforge.sniffershollow.entity;

import com.pixelforge.sniffershollow.config.HollowConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.passive.AxolotlEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Stalking Axle: an axolotl that shadows you for 3 days, then snaps. */
public class StalkingAxleEntity extends AxolotlEntity {
    private long spawnDay = -1L;
    private int attackCooldown = 0;
    private int soundCooldown = 0;

    public StalkingAxleEntity(EntityType<? extends AxolotlEntity> type, World world) {
        super(type, world);
        this.moveControl = new MoveControl(this); // walk on land instead of swim-flopping
    }

    public static DefaultAttributeContainer.Builder createAxleAttributes() {
        return AxolotlEntity.createAxolotlAttributes()
                .add(EntityAttributes.MAX_HEALTH, 30.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.4);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new MobNavigation(this, world);
    }

    @Override
    protected void initGoals() {
        // No vanilla goals; behavior is driven entirely from tick().
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.DRY_OUT)) return false; // never dries out on land
        return super.damage(world, source, amount);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putLong("SpawnDay", spawnDay);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        spawnDay = nbt.getLong("SpawnDay");
    }

    private int phase(World world) {
        long day = world.getTimeOfDay() / 24000L;
        if (spawnDay < 0) spawnDay = day;
        long diff = day - spawnDay;
        if (diff <= 0) return 1;
        if (diff == 1) return 2;
        return 3;
    }

    @Override
    public void tick() {
        super.tick();
        World world = this.getWorld();
        if (world.isClient) return;

        ServerWorld sw = (ServerWorld) world;
        PlayerEntity player = world.getClosestPlayer(this, 64.0);
        if (player == null) return;

        int p = phase(world);
        double distSq = this.squaredDistanceTo(player);
        double dist = Math.sqrt(distSq);
        this.getLookControl().lookAt(player, 60f, 60f);

        double base = HollowConfig.INSTANCE.axleSpeed;

        if (p == 1) {
            // Day 1 - silent watcher: keeps its distance and just stares.
            if (dist > 14.0) this.getNavigation().startMovingTo(player, base * 0.6);
            else if (dist < 7.0) {
                Vec3d away = this.getPos().subtract(player.getPos()).normalize().multiply(4.0);
                this.getNavigation().startMovingTo(getX() + away.x, getY(), getZ() + away.z, base * 0.5);
            } else this.getNavigation().stop();
        } else if (p == 2) {
            // Day 2 - open watcher: follows closer, occasional whisper.
            if (dist > 6.0) this.getNavigation().startMovingTo(player, base * 0.9);
            else this.getNavigation().stop();
            if (++soundCooldown > 120) {
                soundCooldown = 0;
                sw.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_AMBIENT, SoundCategory.HOSTILE, 0.5f, 1.4f);
            }
        } else {
            // Day 3 - it snaps: hunts and kills, 2x fast.
            this.getNavigation().startMovingTo(player, base * 1.6);
            if (this.age % 20 == 0) {
                sw.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1.2f, 1.6f);
            }
            if (distSq < 5.3 && attackCooldown <= 0) {
                attackCooldown = 12;
                player.damage(sw, sw.getDamageSources().mobAttack(this), (float) HollowConfig.INSTANCE.axleDamage);
                Vec3d push = player.getPos().subtract(this.getPos()).normalize().multiply(0.5);
                player.addVelocity(push.x, 0.25, push.z);
                player.velocityModified = true;
                sw.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.0f, 1.3f);
            }
        }
        if (attackCooldown > 0) attackCooldown--;

        if (p >= 2 && this.age % 6 == 0) {
            sw.spawnParticles(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0.01);
        }
    }
}

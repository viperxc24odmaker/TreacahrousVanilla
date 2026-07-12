package com.pixelforge.sniffershollow.entity;

import com.pixelforge.sniffershollow.config.HollowConfig;
import com.pixelforge.sniffershollow.rage.RageState;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SnifferEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class HollowSnifferEntity extends SnifferEntity {

    private static final TrackedData<Boolean> BEFRIENDED =
            DataTracker.registerData(HollowSnifferEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    // 0xFF0000 red. If this constructor is flagged on your MC build, see the note in README.
    private static final DustParticleEffect RED_EYE = new DustParticleEffect(0xFF0000, 1.0f);

    private int followCounter = 0;
    private int treasureCounter = 0;
    private int soundCounter = 0;
    private int heartbeatCounter = 0;
    private int stareTicks = 0;
    private boolean wasSeen = false;
    private int stalkTicks = 0;
    private int whisperCounter = 0;
    private boolean rampaging = false;
    private int rampageTicks = 0;
    private int attackCooldown = 0;

    public HollowSnifferEntity(EntityType<? extends SnifferEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createHollowAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MAX_HEALTH, 20.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(BEFRIENDED, false);
    }

    public boolean isBefriended() { return this.dataTracker.get(BEFRIENDED); }
    public void setBefriended(boolean v) { this.dataTracker.set(BEFRIENDED, v); }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Befriended", isBefriended());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setBefriended(nbt.getBoolean("Befriended"));
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!isBefriended() && stack.isOf(Items.TORCHFLOWER_SEEDS)) {
            if (!this.getWorld().isClient) {
                setBefriended(true); // calms it: scares switch off
                if (!player.isCreative()) stack.decrement(1);
                ServerWorld sw = (ServerWorld) this.getWorld();
                sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        getX(), getY() + getHeight() * 0.6, getZ(), 18, 0.4, 0.4, 0.4, 0.1);
                this.getWorld().playSound(null, getX(), getY(), getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.NEUTRAL, 0.7f, 1.2f);
            }
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    // Hitting it (while not befriended) sends it into a rampage.
    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        boolean result = super.damage(world, source, amount);
        if (result && !isBefriended() && HollowConfig.INSTANCE.rampageOnHit
                && source.getAttacker() instanceof PlayerEntity) {
            rampaging = true;
            rampageTicks = 140;
            world.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENTITY_ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.2f, 0.6f);
        }
        return result;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (rampaging) RageState.clear(); // if it dies mid-rage, mobs may spawn again
        super.remove(reason);
    }

    // ---------------- HUNT / RAMPAGE ----------------
    private void huntTick(ServerWorld world, HollowConfig cfg) {
        PlayerEntity player = world.getClosestPlayer(this, 48.0);

        if (cfg.glowThroughWalls) {
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, false, false));
        }

        // RAGE: slaughter every nearby mob and suppress respawns in the zone.
        if (rampaging) {
            RageState.set(world, getX(), getY(), getZ(), 32.0);

            MobEntity prey = findPrey(world);
            if (prey != null) {
                faceTowards(prey);
                this.getNavigation().startMovingTo(prey, cfg.rampageSpeed);
                if (this.squaredDistanceTo(prey) < 5.3 && attackCooldown <= 0) {
                    attackCooldown = 5;
                    prey.damage(world, world.getDamageSources().mobAttack(this), 1000.0f);
                    world.spawnParticles(ParticleTypes.SMOKE,
                            prey.getX(), prey.getY() + prey.getHeight() * 0.5, prey.getZ(),
                            18, 0.3, 0.4, 0.3, 0.05);
                    world.playSound(null, prey.getX(), prey.getY(), prey.getZ(),
                            SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.0f, 1.1f);
                    rampageTicks = Math.min(240, rampageTicks + 40); // stays enraged while prey remains
                }
            } else if (player != null) {
                faceTowards(player);
                this.getNavigation().startMovingTo(player, cfg.rampageSpeed);
                meleePlayer(world, cfg, player);
            }

            if (this.age % 16 == 0) {
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1.3f, 1.5f);
            }
            if (player != null && this.squaredDistanceTo(player) < 36.0 && this.age % 40 == 0) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 0, false, false));
            }

            if (attackCooldown > 0) attackCooldown--;
            if (--rampageTicks <= 0) {
                rampaging = false;
                RageState.clear(); // rage lost -> mobs may spawn again
            }
            return;
        }

        // NORMAL HUNT: chase and attack the player.
        if (player == null) return;
        double dist = Math.sqrt(this.squaredDistanceTo(player));
        faceTowards(player);
        this.getNavigation().startMovingTo(player, cfg.huntSpeed);
        meleePlayer(world, cfg, player);
        if (attackCooldown > 0) attackCooldown--;

        if (cfg.heartbeat) {
            int interval = MathHelper.clamp((int) (dist * 4), 6, 50);
            if (++heartbeatCounter >= interval) {
                heartbeatCounter = 0;
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1.0f, 1.1f);
            }
        }
    }

    private void meleePlayer(ServerWorld world, HollowConfig cfg, PlayerEntity player) {
        if (cfg.attackPlayer && this.squaredDistanceTo(player) < 5.3 && attackCooldown <= 0) {
            attackCooldown = rampaging ? 8 : 14;
            player.damage(world, world.getDamageSources().mobAttack(this), (float) cfg.attackDamage);
            Vec3d push = player.getPos().subtract(this.getPos()).normalize().multiply(0.55);
            player.addVelocity(push.x, 0.25, push.z);
            player.velocityModified = true;
            world.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.0f, 1.0f);
            if (cfg.jumpscare) {
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.0f, 0.8f);
                world.spawnParticles(ParticleTypes.SMOKE,
                        getX(), getY() + getHeight() * 0.6, getZ(), 18, 0.3, 0.4, 0.3, 0.04);
            }
        }
    }

    private MobEntity findPrey(ServerWorld world) {
        Box box = this.getBoundingBox().expand(24.0);
        MobEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (MobEntity m : world.getEntitiesByClass(MobEntity.class, box,
                m -> m.isAlive() && !(m instanceof HollowSnifferEntity))) {
            double d = this.squaredDistanceTo(m);
            if (d < bestD) { bestD = d; best = m; }
        }
        return best;
    }

    @Override
    public void tick() {
        super.tick();
        World world = this.getWorld();
        if (world.isClient) {
            spawnAmbientParticles(world);
            return;
        }

        HollowConfig cfg = HollowConfig.INSTANCE;
        if (isBefriended()) {
            friendlyTick((ServerWorld) world, cfg);
        } else if (rampaging || cfg.aggressiveMode) {
            huntTick((ServerWorld) world, cfg);
        } else if (cfg.scaryMode) {
            scaryTick((ServerWorld) world, cfg);
        }

        if (cfg.ambientSounds && ++soundCounter >= 160 && this.random.nextInt(4) == 0) {
            soundCounter = 0;
            world.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, SoundCategory.NEUTRAL,
                    cfg.soundVolume, 0.7f);
        }
    }

    // ---------------- FRIENDLY ----------------
    private void friendlyTick(ServerWorld world, HollowConfig cfg) {
        // Bodyguard: intercept any Stalking Axle within 20 blocks.
        Box guard = this.getBoundingBox().expand(20.0);
        List<StalkingAxleEntity> threats = world.getEntitiesByClass(
                StalkingAxleEntity.class, guard, e -> e.isAlive());
        if (!threats.isEmpty()) {
            StalkingAxleEntity target = threats.get(0);
            this.getNavigation().startMovingTo(target, 1.4);
            if (this.squaredDistanceTo(target) < 5.0) {
                target.damage(world, world.getDamageSources().mobAttack(this), 10.0f);
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.NEUTRAL, 0.8f, 1.1f);
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        target.getX(), target.getY() + 0.5, target.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
            }
            return; // skip normal follow while fighting
        }

        if (++followCounter >= 20) {
            followCounter = 0;
            PlayerEntity nearest = world.getClosestPlayer(this, 20.0);
            if (nearest != null && this.squaredDistanceTo(nearest) > 12.0) {
                this.getNavigation().startMovingTo(nearest, 1.15);
            }
        }
        int cd = Math.max(5, cfg.treasureCooldownSeconds) * 20;
        if (++treasureCounter >= cd) {
            treasureCounter = 0;
            giftTreasure(world);
        }
    }

    private void giftTreasure(ServerWorld sw) {
        ItemStack gift;
        int roll = this.random.nextInt(100);
        if (roll < 45) gift = new ItemStack(Items.TORCHFLOWER_SEEDS, 1 + this.random.nextInt(2));
        else if (roll < 75) gift = new ItemStack(Items.PITCHER_POD, 1);
        else if (roll < 92) gift = new ItemStack(Items.MOSS_BLOCK, 1);
        else gift = new ItemStack(Items.SNIFFER_EGG, 1);
        this.dropStack(sw, gift);
        sw.spawnParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 12, 0.3, 0.2, 0.3, 0.02);
        this.getWorld().playSound(null, getX(), getY(), getZ(),
                SoundEvents.ENTITY_SNIFFER_DROP_SEED, SoundCategory.NEUTRAL, 0.8f, 1.0f);
    }

    // ---------------- SCARY ----------------
    private void scaryTick(ServerWorld world, HollowConfig cfg) {
        PlayerEntity player = world.getClosestPlayer(this, 30.0);
        if (player == null) { wasSeen = false; return; }
        double dist = Math.sqrt(this.squaredDistanceTo(player));
        boolean seen = isSeenBy(player);

        // It notices you the moment you first look at it.
        if (cfg.noticeStinger && seen && !wasSeen) {
            world.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1.0f, 0.75f);
            world.spawnParticles(ParticleTypes.SMOKE,
                    getX(), getY() + getHeight() * 0.6, getZ(), 20, 0.4, 0.5, 0.4, 0.03);
        }
        wasSeen = seen;

        // Outline visible through walls.
        if (cfg.glowThroughWalls) {
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0, false, false));
        }

        if (cfg.stareAtPlayer) {
            this.getLookControl().lookAt(player, 60f, 60f);
        }

        // The longer it stalks you, the faster it moves.
        stalkTicks++;
        double speedMult = cfg.escalate ? 1.0 + Math.min(stalkTicks / 2400.0, 1.0) : 1.0;

        if (cfg.weepingAngel) {
            if (seen) {
                this.getNavigation().stop();
                faceTowards(player);
                stareTicks++;
            } else {
                stareTicks = 0;
                this.getNavigation().startMovingTo(player, cfg.approachSpeed * speedMult);
            }
        } else {
            this.getNavigation().startMovingTo(player, cfg.approachSpeed * 0.6 * speedMult);
        }

        if (cfg.teleportScare && seen && stareTicks > 60) {
            stareTicks = 0;
            teleportBehind(world, player);
        }

        // Whispers before you ever see it.
        if (cfg.whispers && !seen) {
            int wi = MathHelper.clamp((int) (dist * 8), 40, 160);
            if (++whisperCounter >= wi) {
                whisperCounter = 0;
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_AMBIENT, SoundCategory.HOSTILE, 0.5f, 0.6f);
            }
        }

        if (cfg.darknessPulse && dist < 8.0 && this.age % 40 == 0) {
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.DARKNESS, 60, 0, false, false));
        }

        if (cfg.dreadAura && dist < 4.0 && this.age % 40 == 0) {
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.SLOWNESS, 60, 1, false, false));
        }

        if (cfg.nauseaWhenClose && dist < 3.0 && this.age % 60 == 0) {
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NAUSEA, 100, 0, false, false));
        }

        if (cfg.heartbeat) {
            int interval = MathHelper.clamp((int) (dist * 5), 8, 70);
            if (++heartbeatCounter >= interval) {
                heartbeatCounter = 0;
                world.playSound(null, getX(), getY(), getZ(),
                        SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 0.9f, 1.0f);
            }
        }
    }

    private boolean isSeenBy(PlayerEntity player) {
        Vec3d toEntity = this.getPos().add(0, this.getHeight() * 0.5, 0)
                .subtract(player.getEyePos()).normalize();
        Vec3d look = player.getRotationVec(1.0f).normalize();
        if (look.dotProduct(toEntity) < 0.5) return false;
        return player.canSee(this);
    }

    private void faceTowards(net.minecraft.entity.Entity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        this.setYaw(yaw);
        this.bodyYaw = yaw;
        this.headYaw = yaw;
    }

    private void teleportBehind(ServerWorld world, PlayerEntity player) {
        Vec3d look = player.getRotationVec(1.0f);
        double bx = player.getX() - look.x * 2.5;
        double by = player.getY();
        double bz = player.getZ() - look.z * 2.5;
        this.refreshPositionAndAngles(bx, by, bz, player.getYaw(), 0.0f);
        world.spawnParticles(ParticleTypes.SMOKE, bx, by + 1.0, bz, 15, 0.3, 0.5, 0.3, 0.02);
        world.playSound(null, bx, by, bz,
                SoundEvents.ENTITY_ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.0f, 0.7f);
        world.playSound(null, bx, by, bz,
                SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1.2f, 0.6f);
    }

    // ---------------- PARTICLES (client) ----------------
    private void spawnAmbientParticles(World world) {
        HollowConfig cfg = HollowConfig.INSTANCE;
        boolean scary = cfg.scaryMode && !isBefriended();

        if (scary && cfg.redEyes) {
            double yaw = Math.toRadians(this.bodyYaw);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            double px = -fz, pz = fx;
            double eyeY = getY() + getHeight() * 0.85;
            double cxf = getX() + fx * (getWidth() * 0.55);
            double czf = getZ() + fz * (getWidth() * 0.55);
            for (int s = -1; s <= 1; s += 2) {
                world.addParticle(RED_EYE, cxf + px * 0.28 * s, eyeY, czf + pz * 0.28 * s, 0, 0, 0);
            }
            if (cfg.fogMistEnabled && this.age % 6 == 0) {
                world.addParticle(ParticleTypes.SMOKE,
                        getX() + (this.random.nextDouble() - 0.5) * getWidth(), getY() + 0.1,
                        getZ() + (this.random.nextDouble() - 0.5) * getWidth(), 0, 0.01, 0);
            }
        } else if (isBefriended()) {
            if (this.age % 8 == 0) {
                world.addParticle(ParticleTypes.HAPPY_VILLAGER,
                        getX() + (this.random.nextDouble() - 0.5) * getWidth(),
                        getY() + getHeight() * 0.7,
                        getZ() + (this.random.nextDouble() - 0.5) * getWidth(), 0, 0, 0);
            }
        } else if (cfg.glowEnabled && this.age % 3 == 0) {
            for (int i = 0; i < cfg.particleDensity; i++) {
                world.addParticle(ParticleTypes.END_ROD,
                        getX() + (this.random.nextDouble() - 0.5) * getWidth(),
                        getY() + this.random.nextDouble() * getHeight(),
                        getZ() + (this.random.nextDouble() - 0.5) * getWidth(), 0, 0.015, 0);
            }
        }

        if (cfg.fogMistEnabled && this.age % 4 == 0) {
            world.addParticle(ParticleTypes.CLOUD,
                    getX() + (this.random.nextDouble() - 0.5) * (getWidth() + 0.8), getY() + 0.05,
                    getZ() + (this.random.nextDouble() - 0.5) * (getWidth() + 0.8), 0, 0.004, 0);
        }
    }
}

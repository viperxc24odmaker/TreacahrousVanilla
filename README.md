# Sniffer's Hollow

A Minecraft mod (Fabric 1.21.4) about the Hollow Sniffer — a glowing sniffer that
can be cozy OR genuinely creepy depending on your config. Feed it a torchflower
seed to calm it into a friendly treasure-finder; leave it un-fed to keep it scary.

## PANIC SWITCH
Set `scaryMode` to `false` in `config/sniffers-hollow.json` to instantly revert to
the calm, cozy version. Every scare below is individually toggleable too.


## In-game settings (no file editing needed)
Press **K** in-game to open the Sniffer's Hollow settings screen. Toggle every
scare on/off and drag sliders for particles, sound, creep speed, spawn rate, etc.
Hit **Done (save)** and it writes to the config instantly. Rebind the key under
Options -> Controls -> Sniffer's Hollow. (Applies in singleplayer / your own world.)

## Build (browser-only, no local setup)
1. Upload EVERYTHING to a GitHub repo. The `.github/` folder can't be drag-dropped:
   Add file -> Create new file -> type `.github/workflows/build.yml` -> paste.
2. Push to `main`. The Actions tab builds it (Gradle is installed by the workflow).
3. Green build -> open the run -> download the `sniffers-hollow-jar` artifact.

## Play
1. Jar + Fabric API into `mods`.
2. Grab **Sniffer's Call** from the Spawn Eggs tab, right-click to summon one.
3. Un-fed = scary. Feed a **torchflower seed** = calm + gives treasure.

## The scare kit (all in config/sniffers-hollow.json)
- `scaryMode` — master on/off for everything below
- `stareAtPlayer` — always turns to face you
- `redEyes` — glowing red eyes + dark smoke wisps
- `weepingAngel` — freezes while you look at it, creeps toward you when you don't
- `teleportScare` — stare at it too long and it vanishes, reappears behind you
- `darknessPulse` — darkness vignette when it's within 8 blocks
- `heartbeat` — Warden heartbeat that speeds up as it closes in
- `approachSpeed` — how fast it creeps when unseen
- `nightCaveSpawning` — spawns at night, and in dark caves by day, near you
- `spawnChance` / `maxNearby` / `maxGroupSize` — tune how often / how many

## Cozy knobs (when scaryMode is false)
- `glowEnabled`, `fogMistEnabled`, `particleDensity` (0-5), `soundVolume`,
  `ambientSounds`, `treasureCooldownSeconds`

## If the build goes red (1.21.4 renamed a few things)
- `EntityAttributes.MAX_HEALTH` / `MOVEMENT_SPEED` -> try `GENERIC_` prefixed versions.
- `.registryKey(...)` on item settings flagged -> delete that one line.
- `new DustParticleEffect(0xFF0000, 1.0f)` -> if flagged, this MC build wants a
  Vector3f: use `new DustParticleEffect(new org.joml.Vector3f(1f,0f,0f), 1.0f)`.
- New sound/effect symbols, if any are flagged on your MC build:
  `ENTITY_ENDERMAN_STARE`, `ENTITY_ENDERMAN_SCREAM`, `ENTITY_WARDEN_AMBIENT`
  (all vanilla) and `StatusEffects.GLOWING/SLOWNESS/NAUSEA`. If one isn't found,
  delete the small block that uses it.
- `this.clearAndInit()` on the Reset button: if flagged, replace with
  `this.clearChildren(); this.init();`.
- Hunter mode symbols, if flagged on your MC build:
  `SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT` -> swap to `ENTITY_WARDEN_SONIC_BOOM`
  or `ENTITY_RAVAGER_ATTACK` if not found.
  The `damage(ServerWorld, DamageSource, float)` override matches 1.21.4; if a
  future MC build complains, match the current LivingEntity#damage signature.



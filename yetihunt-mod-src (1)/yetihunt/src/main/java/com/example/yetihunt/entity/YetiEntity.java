package com.example.yetihunt.entity;

import com.example.yetihunt.world.ModWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Единственный йети в мире. Пассивный «босс» без полосы здоровья.
 * Весь «мозг» — в brainTick().
 */
public class YetiEntity extends PathfinderMob {
    public static final float TRAP_DAMAGE = 20.0F;
    public static final int TRAP_TICKS = 40 * 20;

    private static final double LURK_DIST = 56.0D;   // «край видимости»
    private static final double FLEE_DIST = 40.0D;   // ближе — убегает

    private int trappedTicks;
    private int fleeTicks;
    private int activeTicks;       // сколько ещё «следит» за игроком
    private int restTicks;         // перерыв между появлениями
    private int attackCooldown;
    private int huntTeleportCooldown;
    private boolean retreating;
    private ChunkPos forcedChunk;

    public YetiEntity(EntityType<? extends YetiEntity> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        this.setPersistenceRequired();
        this.setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BrainGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    // ------------------------------------------------------------ капкан

    public boolean isTrapped() {
        return trappedTicks > 0;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || trappedTicks > 0;
    }

    public void trap(BlockPos pos) {
        if (!(level() instanceof ServerLevel sl)) return;
        trappedTicks = TRAP_TICKS;
        getNavigation().stop();
        sl.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5F, 0.5F);
        addEffect(new MobEffectInstance(MobEffects.GLOWING, TRAP_TICKS, 0, false, false));
        hurt(damageSources().generic(), TRAP_DAMAGE);
        scream();
        for (ServerPlayer p : sl.players()) {
            p.displayClientMessage(Component.translatable("message.yetihunt.yeti_trapped"), true);
        }
    }

    private void scream() {
        // громкость > 1 увеличивает дальность слышимости (≈ 16 * громкость блоков)
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 12.0F, 0.5F);
    }

    // ------------------------------------------------------------ тик

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) return;
        if (trappedTicks > 0) {
            trappedTicks--;
            Vec3 m = getDeltaMovement();
            setDeltaMovement(0.0D, m.y, 0.0D);
            if (trappedTicks > 0 && trappedTicks % 200 == 0) scream();
        }
        if (tickCount % 10 == 0) updateForcedChunk(sl);
    }

    /** Чанк с йети держится загруженным, чтобы он «жил» и подходил к игроку. */
    private void updateForcedChunk(ServerLevel sl) {
        ChunkPos cp = chunkPosition();
        if (forcedChunk == null || !forcedChunk.equals(cp)) {
            if (forcedChunk != null) releaseChunk(sl, forcedChunk);
            sl.setChunkForced(cp.x, cp.z, true);
            forcedChunk = cp;
        }
    }

    private void releaseChunk(ServerLevel sl, ChunkPos cp) {
        ModWorldData d = ModWorldData.get(sl);
        if (d.cave != null && new ChunkPos(d.cave).equals(cp)) return; // чанк пещеры всегда загружен
        sl.setChunkForced(cp.x, cp.z, false);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl && forcedChunk != null) releaseChunk(sl, forcedChunk);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide && source.getEntity() instanceof Player) {
            fleeTicks = 160; // получил от игрока — убегает, даже если игрок далеко
        }
        return r;
    }

    // ------------------------------------------------------------ мозг

    public static boolean isNight(ServerLevel level) {
        long t = level.getDayTime() % 24000L;
        return t >= 13000L && t <= 23000L;
    }

    /** Примерно одна ночь из десяти — «агрессивная». */
    public static boolean isAggressiveNight(ServerLevel level) {
        if (!isNight(level)) return false;
        long day = level.getDayTime() / 24000L;
        return new java.util.Random(level.getSeed() ^ (day * 0x9E3779B97F4A7C15L)).nextInt(10) == 0;
    }

    private void brainTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        ModWorldData data = ModWorldData.get(sl);
        Player player = sl.getNearestPlayer(this, 400.0D);

        if (attackCooldown > 0) attackCooldown--;
        if (huntTeleportCooldown > 0) huntTeleportCooldown--;
        if (fleeTicks > 0) fleeTicks--;
        if (restTicks > 0) restTicks--;
        if (activeTicks > 0 && --activeTicks == 0) restTicks = 4000 + random.nextInt(6000);

        // 1. мало здоровья — в пещеру лечиться
        if (!retreating && getHealth() < getMaxHealth() * 0.3F) retreating = true;
        if (retreating) {
            retreatTick(sl, data, player);
            return;
        }
        if (player == null) {
            homeTick(sl, data, null);
            return;
        }
        double dist = distanceTo(player);

        // 2. редкая агрессивная ночь
        if (isAggressiveNight(sl)) {
            huntTick(sl, player, dist);
            return;
        }
        // 3. убегает от близкого игрока
        if (fleeTicks > 0 || dist < FLEE_DIST) {
            fleeTick(player);
            return;
        }
        // 4. наблюдает на краю видимости
        if (activeTicks > 0) {
            lurkTick(sl, player, dist);
            return;
        }
        // 5. иногда решает «появиться»
        if (restTicks == 0 && tickCount % 20 == 0 && random.nextInt(25) == 0) {
            activeTicks = 3600 + random.nextInt(4800);
            if (dist > 100.0D) teleportAround(sl, player, LURK_DIST + 4.0D);
        }
        homeTick(sl, data, player);
    }

    private void fleeTick(Player player) {
        getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (getNavigation().isDone() || tickCount % 20 == 0) {
            Vec3 away = DefaultRandomPos.getPosAway(this, 24, 8, player.position());
            if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.4D);
        }
    }

    private void lurkTick(ServerLevel sl, Player player, double dist) {
        getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (dist > 120.0D) {
            if (tickCount % 20 == 0 && random.nextInt(10) == 0) teleportAround(sl, player, LURK_DIST + 4.0D);
            return;
        }
        if (dist > LURK_DIST + 12.0D) {
            if (tickCount % 20 == 0 || getNavigation().isDone()) {
                Vec3 pp = player.position();
                Vec3 dir = position().subtract(pp);
                dir = new Vec3(dir.x, 0.0D, dir.z);
                dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : dir.normalize();
                Vec3 t = pp.add(dir.scale(LURK_DIST));
                BlockPos bp = BlockPos.containing(t);
                if (sl.hasChunkAt(bp)) {
                    BlockPos g = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp);
                    getNavigation().moveTo(g.getX() + 0.5D, g.getY(), g.getZ() + 0.5D, 1.0D);
                }
            }
        } else {
            getNavigation().stop();
        }
    }

    private void huntTick(ServerLevel sl, Player player, double dist) {
        getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (dist > 80.0D && huntTeleportCooldown == 0) {
            teleportAround(sl, player, 50.0D);
            huntTeleportCooldown = 600;
        }
        if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(player, 1.25D);
        if (attackCooldown == 0 && getBoundingBox().inflate(1.0D, 0.2D, 1.0D).intersects(player.getBoundingBox())) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(player);
            attackCooldown = 25;
        }
    }

    private void retreatTick(ServerLevel sl, ModWorldData data, Player player) {
        Vec3 home = homePos(data);
        if (home == null) {
            retreating = false;
            return;
        }
        double d = position().distanceTo(home);
        if (d > 10.0D) {
            if (d > 60.0D && (player == null || distanceTo(player) > 70.0D)) {
                getNavigation().stop();
                moveTo(home.x, home.y, home.z, getYRot(), 0.0F); // игрок не видит — «добежал»
            } else if (tickCount % 10 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(home.x, home.y, home.z, 1.5D);
            }
        } else {
            getNavigation().stop();
            if (tickCount % 20 == 0) heal(2.0F);
            if (getHealth() >= getMaxHealth() * 0.9F) retreating = false;
        }
    }

    private void homeTick(ServerLevel sl, ModWorldData data, Player player) {
        Vec3 home = homePos(data);
        if (home == null) return;
        double d = position().distanceTo(home);
        if (d > 30.0D) {
            if (player == null || distanceTo(player) > 80.0D) {
                getNavigation().stop();
                moveTo(home.x, home.y, home.z, getYRot(), 0.0F);
            } else if (tickCount % 20 == 0) {
                getNavigation().moveTo(home.x, home.y, home.z, 1.0D);
            }
        } else if (getNavigation().isDone() && tickCount % 20 == 0 && random.nextInt(4) == 0) {
            Vec3 v = LandRandomPos.getPos(this, 8, 3);
            if (v != null) getNavigation().moveTo(v.x, v.y, v.z, 0.6D);
        }
    }

    private static Vec3 homePos(ModWorldData data) {
        return data.cave == null ? null : Vec3.atBottomCenterOf(data.cave.east(3));
    }

    private boolean teleportAround(ServerLevel sl, Player p, double dist) {
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            BlockPos bp = BlockPos.containing(p.getX() + Math.cos(a) * dist, p.getY(), p.getZ() + Math.sin(a) * dist);
            if (!sl.hasChunkAt(bp)) continue;
            BlockPos g = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp);
            BlockState below = sl.getBlockState(g.below());
            if (!below.getFluidState().isEmpty() || !below.isFaceSturdy(sl, g.below(), Direction.UP)) continue;
            AABB box = getDimensions(getPose()).makeBoundingBox(g.getX() + 0.5D, g.getY(), g.getZ() + 0.5D);
            if (!sl.noCollision(this, box)) continue;
            getNavigation().stop();
            moveTo(g.getX() + 0.5D, g.getY(), g.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------ NBT / звуки

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Trapped", trappedTicks);
        tag.putBoolean("Retreating", retreating);
        tag.putInt("Active", activeTicks);
        tag.putInt("Rest", restTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trappedTicks = tag.getInt("Trapped");
        retreating = tag.getBoolean("Retreating");
        activeTicks = tag.getInt("Active");
        restTicks = tag.getInt("Rest");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.6F, 0.8F);
    }

    // ------------------------------------------------------------ цель

    private static class BrainGoal extends Goal {
        private final YetiEntity yeti;

        BrainGoal(YetiEntity yeti) {
            this.yeti = yeti;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !yeti.isTrapped() && !yeti.level().isClientSide;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            yeti.brainTick();
        }
    }
}

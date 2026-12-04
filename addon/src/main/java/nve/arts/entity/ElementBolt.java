package nve.arts.entity;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import nve.arts.registry.ArtsRegistries;
import nve.arts.spell.Ctx;
import nve.arts.spell.Fx;

import java.util.Optional;

/**
 * Proyectil elemental de las Seis Escuelas. Un solo tipo de entidad con varias "materias":
 * la materia decide cómo se ve, cómo vuela y qué le hace a lo que toca.
 */
public class ElementBolt extends AbstractMagicProjectile {
    public enum Kind {
        FIRE(1.5f, 0.3f), WATER(1.25f, 0.35f), ROCK(1.9f, 0.25f), CANNON(2.6f, 0.2f), SAND(1.4f, 0.3f),
        VACUUM(2.0f, 0.7f), DRILL(2.3f, 0.45f), LIGHT(1.8f, 0.3f), ICICLE(1.9f, 0.25f),
        FLAME_CRESCENT(1.4f, 1.1f), ICE_CRESCENT(1.5f, 1.1f), BOULDER(0.2f, 0.6f);

        public final float speed, inflation;

        Kind(float speed, float inflation) {
            this.speed = speed;
            this.inflation = inflation;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ElementBolt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(ElementBolt.class, EntityDataSerializers.FLOAT);

    private String spellId = "";
    private float speedMul = 1f;
    private int soakTicks, freezeTicks, fireTicks;
    private float knockback;

    public ElementBolt(EntityType<? extends ElementBolt> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static ElementBolt shoot(Ctx c, Kind kind, float damage, float scale, Vec3 from, Vec3 dir) {
        ElementBolt b = new ElementBolt(ArtsRegistries.ELEMENT_BOLT.get(), c.level());
        b.setOwner(c.caster());
        b.setKind(kind);
        b.setScale(scale);
        b.speedMul = c.shape().speed;
        b.spellId = c.spell().getSpellId();
        b.setDamage(damage);
        b.setPos(from.subtract(0, b.getBbHeight() / 2, 0));
        b.shoot(dir.normalize());
        if (kind == Kind.BOULDER) b.setNoGravity(false);
        c.level().addFreshEntity(b);
        return b;
    }

    public ElementBolt soak(int ticks) { this.soakTicks = ticks; return this; }
    public ElementBolt freeze(int ticks) { this.freezeTicks = ticks; return this; }
    public ElementBolt burn(int ticks) { this.fireTicks = ticks; return this; }
    public ElementBolt knock(float k) { this.knockback = k; return this; }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public void setKind(Kind k) {
        entityData.set(KIND, k.ordinal());
    }

    public float scale() {
        return entityData.get(SCALE);
    }

    public void setScale(float s) {
        entityData.set(SCALE, s);
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KIND, 0);
        b.define(SCALE, 1f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCALE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = 0.45f * scale();
        return EntityDimensions.scalable(s, s);
    }

    @Override
    public float getSpeed() {
        return kind().speed * speedMul;
    }

    @Override
    public float getHitDetectionInflation() {
        return kind().inflation * scale();
    }

    @Override
    protected double getDefaultGravity() {
        return kind() == Kind.BOULDER ? 0.06 : 0.05;
    }

    @Override
    public Optional<Holder<SoundEvent>> getImpactSound() {
        return Optional.of(switch (kind()) {
            case FIRE, FLAME_CRESCENT -> Holder.direct(SoundEvents.FIRECHARGE_USE);
            case WATER -> Holder.direct(SoundEvents.GENERIC_SPLASH);
            case ROCK, CANNON, BOULDER -> Holder.direct(SoundEvents.STONE_BREAK);
            case SAND -> Holder.direct(SoundEvents.SAND_BREAK);
            case VACUUM, DRILL -> Holder.direct(SoundEvents.WIND_CHARGE_BURST.value());
            case LIGHT -> Holder.direct(SoundEvents.AMETHYST_BLOCK_RESONATE);
            case ICICLE, ICE_CRESCENT -> Holder.direct(SoundEvents.GLASS_BREAK);
        });
    }

    private DamageSource source() {
        AbstractSpell spell = SpellRegistry.getSpell(spellId);
        return spell.getDamageSource(this, getOwner());
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide) return;
        Entity target = hit.getEntity();
        float dmg = getDamage();
        Kind k = kind();
        if (k == Kind.LIGHT && target instanceof LivingEntity le) {
            // Luz exorcista: hecha para los muertos. Casi no daña a los vivos.
            dmg *= le.isInvertedHealAndHarm() ? 3f : 0.35f;
        }
        DamageSources.applyDamage(target, dmg, source());
        if (target instanceof LivingEntity le) {
            if (fireTicks > 0 || k == Kind.FIRE || k == Kind.FLAME_CRESCENT) le.igniteForTicks(Math.max(fireTicks, 60));
            if (freezeTicks > 0) Utils.addFreezeTicks(le, freezeTicks);
            if (soakTicks > 0) Fx.soak(le, soakTicks, getOwner());
            if (k == Kind.LIGHT && le.isInvertedHealAndHarm()) le.igniteForTicks(40);
            float kb = knockback + switch (k) {
                case WATER -> 0.9f;
                case VACUUM -> 1.4f;
                case CANNON -> 0.5f;
                default -> 0f;
            };
            if (kb > 0) Fx.push(le, getDeltaMovement().normalize().add(0, 0.25, 0), kb * Math.max(0.6, scale()));
            if (k == Kind.BOULDER) Fx.effect(le, MobEffects.MOVEMENT_SLOWDOWN, 40, 3, getOwner());
        }
        if (k == Kind.FIRE && explosionRadius > 0 || k == Kind.BOULDER || k == Kind.SAND) {
            burst(hit.getLocation());
            discard();
            return;
        }
        consumeEntityImpact(hit, true);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide) return;
        burst(hit.getLocation());
        discard();
    }

    /** Lo que pasa al estallar contra el suelo o un blanco. */
    private void burst(Vec3 at) {
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner() instanceof LivingEntity le ? le : null;
        Kind k = kind();
        switch (k) {
            case FIRE -> {
                if (explosionRadius > 0 && owner != null) {
                    for (LivingEntity e : Fx.hostiles(sl, owner, at, explosionRadius)) {
                        DamageSources.applyDamage(e, getDamage() * 0.6f, source());
                        e.igniteForTicks(80);
                        Fx.push(e, e.position().subtract(at).normalize().add(0, 0.4, 0), 0.6);
                    }
                    sl.sendParticles(explosionRadius >= 4 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, (int) (30 * explosionRadius), explosionRadius * .3, explosionRadius * .3, explosionRadius * .3, 0.15);
                    Fx.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 1.1f);
                }
            }
            case WATER -> {
                Fx.extinguish(sl, BlockPos.containing(at), 1 + (int) scale());
                sl.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 40, .5 * scale(), .3, .5 * scale(), .3);
                if (owner != null && scale() > 1.2f)
                    for (LivingEntity e : Fx.hostiles(sl, owner, at, 1.5 * scale())) Fx.soak(e, soakTicks > 0 ? soakTicks : 100, owner);
            }
            case SAND -> {
                if (owner != null) ArtsField.spawn(sl, owner, spellId, ArtsField.Kind.SAND_CLOUD, at, 2.5f * scale(), 120, getDamage() * 0.1f);
            }
            case BOULDER -> {
                if (owner != null) {
                    for (LivingEntity e : Fx.hostiles(sl, owner, at, 2.2 * scale())) {
                        DamageSources.applyDamage(e, getDamage() * 0.7f, source());
                        Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 3, owner);
                    }
                }
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()), at.x, at.y, at.z, 60, scale(), .3, scale(), .2);
                sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                Fx.sound(sl, at, SoundEvents.ANVIL_LAND, 1f, 0.6f);
            }
            default -> {
            }
        }
    }

    @Override
    public void trailParticles() {
        if (tickCount < 2) return; // sin estela pegada a la cámara del que lanza
        Level l = level();
        var r = random;
        double s = scale();
        Vec3 p = position().add(0, getBbHeight() / 2, 0);
        switch (kind()) {
            case FIRE -> {
                for (int i = 0; i < 2 + s; i++) l.addParticle(ParticleTypes.FLAME, p.x + (r.nextDouble() - .5) * .3 * s, p.y + (r.nextDouble() - .5) * .3 * s, p.z + (r.nextDouble() - .5) * .3 * s, 0, 0, 0);
                if (r.nextInt(4) == 0) l.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0.02, 0);
            }
            case WATER -> {
                for (int i = 0; i < 2; i++) l.addParticle(ParticleTypes.SPLASH, p.x + (r.nextDouble() - .5) * .4 * s, p.y + (r.nextDouble() - .5) * .4 * s, p.z + (r.nextDouble() - .5) * .4 * s, 0, 0, 0);
                if (r.nextInt(2) == 0) l.addParticle(ParticleTypes.FALLING_WATER, p.x, p.y, p.z, 0, 0, 0);
            }
            case ROCK, CANNON, BOULDER -> {
                if (r.nextInt(2) == 0) l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()), p.x, p.y, p.z, 0, 0, 0);
                if (kind() == Kind.CANNON) l.addParticle(ParticleTypes.CRIT, p.x, p.y, p.z, 0, 0, 0);
            }
            case SAND -> l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), p.x + (r.nextDouble() - .5) * .3, p.y, p.z + (r.nextDouble() - .5) * .3, 0, 0, 0);
            case VACUUM -> {
                crescent(ParticleTypes.CLOUD, 0.9 * s, 5);
                if (r.nextInt(2) == 0) l.addParticle(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 0, 0, 0);
            }
            case DRILL -> {
                Vec3 d = getDeltaMovement().normalize();
                Vec3 side = d.cross(new Vec3(0, 1, 0));
                if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
                side = side.normalize();
                Vec3 up = side.cross(d).normalize();
                for (int i = 0; i < 4; i++) {
                    double a = tickCount * 1.3 + i * Math.PI / 2;
                    Vec3 q = p.add(side.scale(Math.cos(a) * .45 * s)).add(up.scale(Math.sin(a) * .45 * s));
                    l.addParticle(ParticleTypes.CLOUD, q.x, q.y, q.z, 0, 0, 0);
                }
                if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.SMALL_GUST, p.x, p.y, p.z, 0, 0, 0);
            }
            case LIGHT -> {
                l.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, (r.nextDouble() - .5) * .05, (r.nextDouble() - .5) * .05, (r.nextDouble() - .5) * .05);
                if (r.nextInt(2) == 0) l.addParticle(ParticleTypes.WAX_OFF, p.x, p.y, p.z, 0, 0, 0);
            }
            case ICICLE -> l.addParticle(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 0, 0, 0);
            case FLAME_CRESCENT -> crescent(ParticleTypes.FLAME, 1.1 * s, 11);
            case ICE_CRESCENT -> {
                crescent(ParticleTypes.SNOWFLAKE, 1.1 * s, 9);
                crescent(ParticleTypes.ITEM_SNOWBALL, 1.0 * s, 5);
            }
        }
    }

    /** Arco de partículas perpendicular a la dirección de vuelo. */
    private void crescent(net.minecraft.core.particles.ParticleOptions particle, double radius, int n) {
        Vec3 d = getDeltaMovement().normalize();
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
        side = side.normalize();
        Vec3 c = position().add(0, getBbHeight() / 2, 0).subtract(d.scale(radius * 0.5));
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2.4 + (Math.PI / 1.2) * i / (n - 1);
            Vec3 q = c.add(side.scale(Math.sin(a) * radius)).add(d.scale(Math.cos(a) * radius * 0.6));
            level().addParticle(particle, q.x, q.y, q.z, 0, 0, 0);
        }
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        if (!(level() instanceof ServerLevel sl)) return;
        switch (kind()) {
            case FIRE, FLAME_CRESCENT -> sl.sendParticles(ParticleTypes.FLAME, x, y, z, 20, .2, .2, .2, .08);
            case WATER -> sl.sendParticles(ParticleTypes.SPLASH, x, y, z, 30, .3, .3, .3, .2);
            case ROCK, CANNON -> sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()), x, y, z, 20, .2, .2, .2, .1);
            case SAND -> sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), x, y, z, 30, .4, .4, .4, .1);
            case VACUUM, DRILL -> sl.sendParticles(ParticleTypes.GUST, x, y, z, 1, 0, 0, 0, 0);
            case LIGHT -> sl.sendParticles(ParticleTypes.END_ROD, x, y, z, 25, .1, .1, .1, .15);
            case ICICLE, ICE_CRESCENT -> sl.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 20, .2, .2, .2, .1);
            case BOULDER -> {
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", entityData.get(KIND));
        tag.putFloat("Scale", scale());
        tag.putString("Spell", spellId);
        tag.putFloat("SpeedMul", speedMul);
        tag.putInt("Soak", soakTicks);
        tag.putInt("Freeze", freezeTicks);
        tag.putInt("Burn", fireTicks);
        tag.putFloat("Knock", knockback);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, tag.getInt("Kind"));
        setScale(tag.contains("Scale") ? tag.getFloat("Scale") : 1f);
        spellId = tag.getString("Spell");
        speedMul = tag.contains("SpeedMul") ? tag.getFloat("SpeedMul") : 1f;
        soakTicks = tag.getInt("Soak");
        freezeTicks = tag.getInt("Freeze");
        fireTicks = tag.getInt("Burn");
        knockback = tag.getFloat("Knock");
    }
}

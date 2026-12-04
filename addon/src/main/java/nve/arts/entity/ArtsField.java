package nve.arts.entity;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nve.arts.registry.ArtsRegistries;
import nve.arts.spell.Fx;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Campo de magia sostenida: barro, niebla, nubes de arena, tormentas, tornados, muros y barreras.
 * Vive lo que dura el hechizo y no se guarda en el mundo.
 */
public class ArtsField extends Entity {
    public enum Kind {
        QUAGMIRE, DEEP_MIST, ICICLE_FIELD, SAND_CLOUD, SANDSTORM, CUMULONIMBUS, TORNADO,
        FLASH_OVER, FLAME_PILLAR, WATER_WALL, BARRIER_WALL, CONFINEMENT, HEAT_ISLAND
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ArtsField.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(ArtsField.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(ArtsField.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(ArtsField.class, EntityDataSerializers.INT);

    public static final float WALL_HEIGHT = 3.5f;

    private UUID ownerId;
    private LivingEntity owner;
    private String spellId = "";
    private float damage;
    private final Set<UUID> hit = new HashSet<>();
    private final Set<UUID> confined = new HashSet<>();

    public ArtsField(EntityType<? extends ArtsField> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static ArtsField spawn(ServerLevel level, LivingEntity owner, String spellId, Kind kind, Vec3 pos, float radius, int duration, float damage) {
        ArtsField f = new ArtsField(ArtsRegistries.FIELD.get(), level);
        f.ownerId = owner.getUUID();
        f.owner = owner;
        f.spellId = spellId;
        f.damage = damage;
        f.entityData.set(KIND, kind.ordinal());
        f.entityData.set(RADIUS, radius);
        f.entityData.set(DURATION, duration);
        f.entityData.set(YAW, owner.getYRot());
        f.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0);
        if (kind == Kind.CONFINEMENT) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, f.box(), e -> Fx.hostile(owner, e))) f.confined.add(e.getUUID());
        }
        level.addFreshEntity(f);
        return f;
    }

    public ArtsField yaw(float yaw) {
        entityData.set(YAW, yaw);
        setYRot(yaw);
        return this;
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public float yaw() {
        return entityData.get(YAW);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0);
        b.define(RADIUS, 3f);
        b.define(YAW, 0f);
        b.define(DURATION, 100);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    /** Normal del muro (hacia donde miraba el lanzador) y su tangente. */
    public Vec3 normal() {
        float y = yaw() * ((float) Math.PI / 180F);
        return new Vec3(-Math.sin(y), 0, Math.cos(y));
    }

    public Vec3 tangent() {
        Vec3 n = normal();
        return new Vec3(-n.z, 0, n.x);
    }

    private AABB box() {
        float r = radius();
        return switch (kind()) {
            case CONFINEMENT -> new AABB(position(), position()).inflate(r, r, r);
            case WATER_WALL, BARRIER_WALL -> new AABB(position(), position()).inflate(r + 1, WALL_HEIGHT + 1, r + 1);
            case TORNADO -> new AABB(position(), position()).inflate(r * 2.2, 8, r * 2.2);
            default -> new AABB(position(), position()).inflate(r, 3, r);
        };
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return box().inflate(2);
    }

    private LivingEntity owner() {
        if (owner == null && ownerId != null && level() instanceof ServerLevel sl && sl.getEntity(ownerId) instanceof LivingEntity le) owner = le;
        return owner;
    }

    private void hurt(LivingEntity e, float amount) {
        AbstractSpell spell = SpellRegistry.getSpell(spellId);
        DamageSources.applyDamage(e, amount, spell.getDamageSource(this, owner()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientParticles();
            return;
        }
        LivingEntity o = owner();
        if (o == null || tickCount > duration()) {
            discard();
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        float r = radius();
        Vec3 c = position();
        switch (kind()) {
            case QUAGMIRE -> {
                if (tickCount % 5 == 0) for (LivingEntity e : Fx.hostiles(sl, o, c, r)) {
                    if (Math.abs(e.getY() - c.y) > 2) continue;
                    Fx.effect(e, ArtsRegistries.MIRED, 30, 0, o);
                    if (e.hasEffect(ArtsRegistries.SOAKED)) Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2, o);
                }
            }
            case DEEP_MIST -> {
                if (tickCount % 10 == 0) {
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box(), x -> x.position().distanceToSqr(c) < r * r)) {
                        if (Fx.ally(o, e)) Fx.effect(e, MobEffects.INVISIBILITY, 30, 0, o);
                        else if (Fx.hostile(o, e)) {
                            Fx.effect(e, MobEffects.BLINDNESS, 40, 0, o);
                            if (e instanceof Mob m && m.getTarget() != null && m.distanceTo(m.getTarget()) > 3.5f) m.setTarget(null);
                        }
                    }
                }
            }
            case ICICLE_FIELD -> {
                if (tickCount == 1) {
                    Fx.freezeWater(sl, BlockPos.containing(c), (int) r);
                    for (LivingEntity e : Fx.hostiles(sl, o, c, r)) {
                        hurt(e, damage);
                        Utils.addFreezeTicks(e, 160);
                        Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 2, o);
                    }
                    Fx.sound(sl, c, SoundEvents.GLASS_BREAK, 1.5f, 0.6f);
                    Fx.sound(sl, c, SoundEvents.POWDER_SNOW_PLACE, 1.5f, 0.5f);
                } else if (tickCount % 10 == 0) {
                    for (LivingEntity e : Fx.hostiles(sl, o, c, r)) Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1, o);
                }
            }
            case SAND_CLOUD -> {
                if (tickCount % 10 == 0) for (LivingEntity e : Fx.hostiles(sl, o, c, r)) {
                    Fx.effect(e, MobEffects.BLINDNESS, 40, 0, o);
                    // Arena en la garganta: no se puede recitar ni concentrar el maná.
                    Fx.effect(e, ArtsRegistries.DISTURBED, 25, 0, o);
                    if (damage > 0) hurt(e, damage);
                }
            }
            case SANDSTORM -> {
                if (tickCount % 10 == 0) for (LivingEntity e : Fx.hostiles(sl, o, c, r)) {
                    hurt(e, damage);
                    Fx.effect(e, MobEffects.BLINDNESS, 50, 0, o);
                    Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1, o);
                    Vec3 to = e.position().subtract(c);
                    Vec3 swirl = new Vec3(-to.z, 0, to.x).normalize();
                    Fx.push(e, swirl.add(to.normalize().scale(-0.3)), 0.35);
                }
                if (tickCount % 20 == 0) Fx.sound(sl, c, SoundEvents.SAND_BREAK, 2f, 0.5f);
            }
            case CUMULONIMBUS -> {
                if (tickCount % 10 == 0) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box().inflate(0, 8, 0), x -> x.position().distanceToSqr(c) < r * r)) {
                    e.clearFire();
                    Fx.effect(e, ArtsRegistries.SOAKED, 60, 0, o);
                }
                if (tickCount % 10 == 0) Fx.extinguish(sl, BlockPos.containing(c), Math.min(6, (int) r));
                if (tickCount > 30 && tickCount % 25 == 0) {
                    List<LivingEntity> targets = Fx.hostiles(sl, o, c, r);
                    if (!targets.isEmpty()) {
                        LivingEntity t = targets.get(sl.random.nextInt(targets.size()));
                        strike(sl, t.position());
                        // Empapados por la lluvia del propio hechizo: el rayo los atraviesa.
                        for (LivingEntity e : Fx.hostiles(sl, o, t.position(), 2.5)) hurt(e, damage * (e.hasEffect(ArtsRegistries.SOAKED) ? 1.5f : 1f));
                    }
                }
            }
            case TORNADO -> {
                for (Entity e : sl.getEntities(this, box(), x -> x instanceof LivingEntity le ? Fx.hostile(o, le) : x instanceof net.minecraft.world.entity.item.ItemEntity)) {
                    Vec3 to = c.subtract(e.position());
                    Vec3 flat = new Vec3(to.x, 0, to.z);
                    double d = flat.length();
                    Vec3 swirl = new Vec3(-to.z, 0, to.x).normalize().scale(0.25);
                    Vec3 pull = d > 0.01 ? flat.normalize().scale(Math.min(0.25, d * 0.05)) : Vec3.ZERO;
                    double lift = e.getY() < c.y + 6 ? 0.09 : -0.02;
                    Vec3 m = e.getDeltaMovement();
                    e.setDeltaMovement(m.x * 0.8 + pull.x + swirl.x, Math.max(m.y, lift), m.z * 0.8 + pull.z + swirl.z);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (tickCount % 10 == 0 && e instanceof LivingEntity le && d < r) hurt(le, damage);
                }
                // El tornado avanza despacio hacia donde miraba el mago.
                Vec3 n = normal();
                setPos(c.add(n.scale(0.06)));
                if (tickCount % 20 == 0) Fx.sound(sl, c, SoundEvents.BREEZE_IDLE_GROUND, 2f, 0.5f);
            }
            case FLASH_OVER -> {
                float rr = r * Math.min(1f, tickCount / 20f);
                for (LivingEntity e : Fx.hostiles(sl, o, c, rr + 0.5)) {
                    if (hit.add(e.getUUID())) {
                        hurt(e, damage);
                        e.igniteForTicks(120);
                    }
                }
                if (tickCount <= 20) Fx.ring(sl, ParticleTypes.FLAME, c.add(0, 0.2, 0), rr, (int) (8 + rr * 6), 0.08);
                if (tickCount <= 20 && tickCount % 4 == 0) Fx.ring(sl, ParticleTypes.LAVA, c.add(0, 0.2, 0), rr, (int) (2 + rr), 0);
            }
            case FLAME_PILLAR -> {
                if (tickCount % 5 == 0) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - r, c.y - 0.5, c.z - r, c.x + r, c.y + 7, c.z + r), x -> Fx.hostile(o, x))) {
                    hurt(e, damage);
                    e.igniteForTicks(80);
                    Fx.push(e, new Vec3(0, 1, 0), 0.25);
                }
                if (tickCount % 10 == 0) Fx.sound(sl, c, SoundEvents.BLAZE_SHOOT, 1.2f, 0.6f);
            }
            case WATER_WALL, BARRIER_WALL -> wallTick(sl, o);
            case CONFINEMENT -> confineTick(sl, o);
            case HEAT_ISLAND -> {
                if (tickCount % 10 == 0) for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box(), x -> x.position().distanceToSqr(c) < r * r)) {
                    e.setTicksFrozen(0);
                    if (Fx.ally(o, e)) e.removeEffect(ArtsRegistries.FROZEN);
                }
            }
        }
    }

    private void strike(ServerLevel sl, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
        }
    }

    /** Muro de agua y escudo físico: frenan proyectiles y no dejan pasar a los enemigos. */
    private void wallTick(ServerLevel sl, LivingEntity o) {
        Vec3 c = position(), n = normal(), t = tangent();
        float half = radius();
        boolean water = kind() == Kind.WATER_WALL;
        for (Projectile p : sl.getEntitiesOfClass(Projectile.class, box())) {
            Entity po = p.getOwner();
            if (po == o || (po != null && Fx.ally(o, po))) continue;
            Vec3 local = p.position().subtract(c);
            double y = local.y, dt = local.dot(t), dn = local.dot(n);
            double dnNext = p.position().add(p.getDeltaMovement()).subtract(c).dot(n);
            if (Math.abs(dt) > half || y < -0.5 || y > WALL_HEIGHT) continue;
            if (Math.abs(dn) < 0.6 || Math.signum(dn) != Math.signum(dnNext)) {
                sl.sendParticles(water ? ParticleTypes.SPLASH : ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), 12, .2, .2, .2, .1);
                p.discard();
            }
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box(), x -> Fx.hostile(o, x))) {
            Vec3 local = e.position().subtract(c);
            double y = local.y, dt = local.dot(t), dn = local.dot(n);
            if (Math.abs(dt) > half + 0.3 || y < -1.5 || y > WALL_HEIGHT || Math.abs(dn) > 1.0) continue;
            Vec3 away = n.scale(dn >= 0 ? 1 : -1);
            Vec3 m = e.getDeltaMovement();
            double into = m.dot(away);
            if (into < 0) e.setDeltaMovement(m.subtract(away.scale(into)));
            Fx.push(e, away, water ? 0.25 : 0.45);
            if (water) {
                Fx.soak(e, 80, o);
                Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1, o);
            }
        }
        if (water && tickCount % 10 == 0) Fx.extinguish(sl, BlockPos.containing(c), (int) half);
        if (tickCount % 30 == 0) Fx.sound(sl, c, water ? SoundEvents.WATER_AMBIENT : SoundEvents.BEACON_AMBIENT, 1f, water ? 1f : 1.6f);
    }

    /** Barrera de confinamiento: lo que quedó adentro no sale ni puede dar forma a su magia. */
    private void confineTick(ServerLevel sl, LivingEntity o) {
        Vec3 c = position();
        float r = radius() - 0.4f;
        for (UUID id : confined) {
            if (!(sl.getEntity(id) instanceof LivingEntity e) || !e.isAlive()) continue;
            Vec3 p = e.position();
            double cx = Math.max(c.x - r, Math.min(c.x + r, p.x));
            double cy = Math.max(c.y - radius(), Math.min(c.y + r - e.getBbHeight(), p.y));
            double cz = Math.max(c.z - r, Math.min(c.z + r, p.z));
            if (cx != p.x || cy != p.y || cz != p.z) {
                e.teleportTo(cx, cy, cz);
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
            }
            if (tickCount % 10 == 0) Fx.effect(e, ArtsRegistries.DISTURBED, 15, 0, o);
        }
        AABB box = box();
        for (Projectile p : sl.getEntitiesOfClass(Projectile.class, box.inflate(1.5))) {
            boolean inside = box.contains(p.position()), next = box.contains(p.position().add(p.getDeltaMovement()));
            if (inside != next) {
                sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), 8, .1, .1, .1, .1);
                p.discard();
            }
        }
        if (tickCount % 40 == 0) Fx.sound(sl, c, SoundEvents.BEACON_AMBIENT, 1f, 0.7f);
    }

    // ---------------- partículas en el cliente ----------------

    private void clientParticles() {
        Level l = level();
        var rnd = random;
        float r = radius();
        Vec3 c = position();
        int area = (int) Math.min(40, r * r * 0.8);
        switch (kind()) {
            case QUAGMIRE -> {
                for (int i = 0; i < area / 2 + 2; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), q.x, q.y + 0.1, q.z, 0, 0.1, 0);
                }
                if (rnd.nextInt(4) == 0) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.BUBBLE_POP, q.x, q.y + 0.1, q.z, 0, 0.05, 0);
                }
            }
            case DEEP_MIST -> {
                for (int i = 0; i < area / 2 + 3; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.CLOUD, q.x, q.y + rnd.nextDouble() * 2.5, q.z, (rnd.nextDouble() - .5) * .02, 0.002, (rnd.nextDouble() - .5) * .02);
                }
                if (rnd.nextInt(2) == 0) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, q.x, q.y, q.z, 0, 0.01, 0);
                }
            }
            case ICICLE_FIELD -> {
                for (int i = 0; i < area / 3 + 2; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.SNOWFLAKE, q.x, q.y + rnd.nextDouble() * 1.5, q.z, 0, 0.01, 0);
                }
                if (tickCount < 4) for (int i = 0; i < 40; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.ITEM_SNOWBALL, q.x, q.y + 0.2, q.z, 0, 0.2, 0);
                }
            }
            case SAND_CLOUD -> {
                for (int i = 0; i < 6; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), q.x, q.y + rnd.nextDouble() * 2.2, q.z, 0, 0, 0);
                }
                Vec3 q = disc(c, r);
                l.addParticle(ParticleTypes.WHITE_ASH, q.x, q.y + rnd.nextDouble() * 2, q.z, 0, 0, 0);
            }
            case SANDSTORM -> {
                for (int i = 0; i < 30; i++) {
                    Vec3 q = disc(c, r);
                    Vec3 to = q.subtract(c);
                    l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), q.x, q.y + rnd.nextDouble() * 5, q.z, -to.z * .05, 0, to.x * .05);
                    if (i % 3 == 0) l.addParticle(ParticleTypes.WHITE_ASH, q.x, q.y + rnd.nextDouble() * 5, q.z, -to.z * .08, 0, to.x * .08);
                }
            }
            case CUMULONIMBUS -> {
                for (int i = 0; i < 14; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.LARGE_SMOKE, q.x, c.y + 10 + rnd.nextDouble(), q.z, 0, 0, 0);
                }
                for (int i = 0; i < 26; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.FALLING_WATER, q.x, c.y + 9, q.z, 0, -1, 0);
                }
                if (rnd.nextInt(3) == 0) {
                    Vec3 q = disc(c, r);
                    l.addParticle(ParticleTypes.SPLASH, q.x, c.y + 0.1, q.z, 0, 0.1, 0);
                }
            }
            case TORNADO -> {
                for (int i = 0; i < 18; i++) {
                    double h = rnd.nextDouble() * 10;
                    double rr = 0.5 + h * 0.35 * r / 4;
                    double a = tickCount * 0.45 + rnd.nextDouble() * Math.PI * 2;
                    l.addParticle(i % 4 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD, c.x + Math.cos(a) * rr, c.y + h, c.z + Math.sin(a) * rr, -Math.sin(a) * 0.3, 0.05, Math.cos(a) * 0.3);
                }
                if (rnd.nextInt(4) == 0) l.addParticle(ParticleTypes.GUST, c.x, c.y + 1, c.z, 0, 0, 0);
            }
            case FLAME_PILLAR -> {
                for (int i = 0; i < 18; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(rnd.nextInt(5) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, q.x, q.y + rnd.nextDouble() * 0.5, q.z, 0, 0.25 + rnd.nextDouble() * 0.25, 0);
                }
                if (rnd.nextInt(2) == 0) l.addParticle(ParticleTypes.LARGE_SMOKE, c.x, c.y + 6, c.z, 0, 0.05, 0);
            }
            case WATER_WALL -> {
                Vec3 t = tangent();
                for (int i = 0; i < 10; i++) {
                    double s = (rnd.nextDouble() * 2 - 1) * r;
                    Vec3 q = c.add(t.scale(s));
                    l.addParticle(ParticleTypes.FALLING_WATER, q.x, q.y + WALL_HEIGHT, q.z, 0, 0, 0);
                    if (i % 3 == 0) l.addParticle(ParticleTypes.SPLASH, q.x, q.y + 0.1, q.z, 0, 0.2, 0);
                    if (i % 2 == 0) l.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, q.x, q.y + rnd.nextDouble() * WALL_HEIGHT, q.z, 0, 0.1, 0);
                }
            }
            case BARRIER_WALL, CONFINEMENT -> {
                if (rnd.nextInt(3) == 0) {
                    Vec3 q = kind() == Kind.BARRIER_WALL ? c.add(tangent().scale((rnd.nextDouble() * 2 - 1) * r)).add(0, rnd.nextDouble() * WALL_HEIGHT, 0)
                            : c.add((rnd.nextDouble() * 2 - 1) * r, (rnd.nextDouble() * 2 - 1) * r, (rnd.nextDouble() * 2 - 1) * r);
                    l.addParticle(ParticleTypes.END_ROD, q.x, q.y, q.z, 0, 0, 0);
                }
            }
            case HEAT_ISLAND -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 q = disc(c, r);
                    l.addParticle(i == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.WHITE_ASH, q.x, q.y + 0.1, q.z, 0, 0.03, 0);
                }
            }
            case FLASH_OVER -> {
            }
        }
    }

    private Vec3 disc(Vec3 c, double r) {
        double a = random.nextDouble() * Math.PI * 2, rr = Math.sqrt(random.nextDouble()) * r;
        return c.add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

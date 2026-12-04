package nve.arts.spell;

import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import nve.arts.registry.ArtsRegistries;
import org.joml.Vector3f;

import java.util.List;

/** Utilidades comunes: blancos, daño, empujes, partículas y bloques conjurados. */
public final class Fx {
    private Fx() {}

    // ---------------- blancos ----------------

    public static boolean hostile(LivingEntity caster, Entity e) {
        if (!(e instanceof LivingEntity le) || e == caster || !le.isAlive() || e instanceof ArmorStand) return false;
        if (le.isSpectator() || (le instanceof Player p && p.isCreative())) return false;
        if (caster.isAlliedTo(e) || e.isAlliedTo(caster)) return false;
        if (e instanceof OwnableEntity o && o.getOwner() == caster) return false;
        return !DamageSources.isFriendlyFireBetween(caster, e);
    }

    public static boolean ally(LivingEntity caster, Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return false;
        if (e == caster) return true;
        return caster.isAlliedTo(e) || (e instanceof OwnableEntity o && o.getOwner() == caster)
                || (caster instanceof Player && e instanceof Player && DamageSources.isFriendlyFireBetween(caster, e));
    }

    public static List<LivingEntity> hostiles(Ctx c, Vec3 center, double r) {
        return hostiles(c.level(), c.caster(), center, r);
    }

    public static List<LivingEntity> hostiles(ServerLevel level, LivingEntity caster, Vec3 center, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r),
                e -> hostile(caster, e) && e.position().distanceToSqr(center) <= r * r + e.getBbWidth());
    }

    public static List<LivingEntity> hostilesInBox(ServerLevel level, LivingEntity caster, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> hostile(caster, e));
    }

    public static List<LivingEntity> allies(Ctx c, Vec3 center, double r) {
        return c.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r), e -> ally(c.caster(), e));
    }

    /** Blancos dentro de un cono frente al lanzador. */
    public static List<LivingEntity> cone(Ctx c, double range, double cosHalfAngle) {
        Vec3 eye = c.eye(), look = c.look();
        return c.level().getEntitiesOfClass(LivingEntity.class, c.caster().getBoundingBox().inflate(range),
                e -> hostile(c.caster(), e) && inCone(eye, look, e, range, cosHalfAngle));
    }

    public static boolean inCone(Vec3 eye, Vec3 look, Entity e, double range, double cos) {
        Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
        double d = to.length();
        return d <= range && (d < 1.2 || to.normalize().dot(look) >= cos);
    }

    // ---------------- daño y efectos ----------------

    public static boolean hurt(Ctx c, Entity target, float amount) {
        return DamageSources.applyDamage(target, amount, c.spell().getDamageSource(c.caster()));
    }

    public static boolean hurt(Ctx c, Entity direct, Entity target, float amount) {
        return DamageSources.applyDamage(target, amount, c.spell().getDamageSource(direct, c.caster()));
    }

    /** Empuje que respeta la resistencia al empuje. */
    public static void push(Entity e, Vec3 dir, double strength) {
        double res = e instanceof LivingEntity le ? le.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0;
        double s = strength * Math.max(0, 1 - res);
        if (s <= 0.01) return;
        e.push(dir.x * s, dir.y * s, dir.z * s);
        e.hurtMarked = true;
        if (e instanceof ServerPlayer sp) sp.hurtMarked = true;
    }

    public static void effect(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> eff, int ticks, int amp, Entity source) {
        e.addEffect(new MobEffectInstance(eff, ticks, amp, false, true, true), source);
    }

    public static void soak(LivingEntity e, int ticks, Entity source) {
        e.clearFire();
        effect(e, ArtsRegistries.SOAKED, ticks, 0, source);
    }

    /** Apaga fuego en un radio. */
    public static void extinguish(ServerLevel level, BlockPos center, int r) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof BaseFireBlock) level.removeBlock(p, false);
        }
    }

    // ---------------- partículas y sonido ----------------

    public static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    public static void burst(ServerLevel l, ParticleOptions p, Vec3 c, int n, double spread, double speed) {
        l.sendParticles(p, c.x, c.y, c.z, n, spread, spread, spread, speed);
    }

    public static void ring(ServerLevel l, ParticleOptions p, Vec3 c, double r, int n, double yVel) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            l.sendParticles(p, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 0, 0, yVel, 0, 1);
        }
    }

    /** Anillo que sale disparado hacia afuera (ondas expansivas). */
    public static void wave(ServerLevel l, ParticleOptions p, Vec3 c, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            l.sendParticles(p, c.x, c.y, c.z, 0, Math.cos(a), 0.02, Math.sin(a), speed);
        }
    }

    public static void line(ServerLevel l, ParticleOptions p, Vec3 a, Vec3 b, double step, double spread) {
        Vec3 d = b.subtract(a);
        int n = Math.max(1, (int) (d.length() / step));
        for (int i = 0; i <= n; i++) {
            Vec3 q = a.add(d.scale(i / (double) n));
            l.sendParticles(p, q.x, q.y, q.z, 1, spread, spread, spread, 0);
        }
    }

    public static void column(ServerLevel l, ParticleOptions p, Vec3 base, double r, double h, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = l.random.nextDouble() * Math.PI * 2, rr = Math.sqrt(l.random.nextDouble()) * r;
            l.sendParticles(p, base.x + Math.cos(a) * rr, base.y + l.random.nextDouble() * h, base.z + Math.sin(a) * rr, 0, 0, 1, 0, speed);
        }
    }

    public static void sound(ServerLevel l, Vec3 at, SoundEvent s, float vol, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    // ---------------- bloques conjurados ----------------

    public static boolean replaceable(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return (s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty())) && l.isInWorldBounds(p);
    }

    /**
     * Pone un bloque conjurado si el lugar está libre y el lanzador puede construir ahí.
     * lifetime &lt;= 0 = estable (no se desmorona).
     */
    public static boolean place(Ctx c, BlockPos pos, BlockState state, int lifetime) {
        ServerLevel l = c.level();
        if (!replaceable(l, pos)) return false;
        if (c.caster() instanceof Player p) {
            if (!p.mayBuild() || !l.mayInteract(p, pos)) return false;
            BlockSnapshot snap = BlockSnapshot.create(l.dimension(), l, pos);
            if (EventHooks.onBlockPlace(p, snap, net.minecraft.core.Direction.UP)) return false;
        }
        if (state.hasProperty(nve.arts.block.ConjuredBlock.STABLE)) state = state.setValue(nve.arts.block.ConjuredBlock.STABLE, lifetime <= 0);
        if (!l.setBlock(pos, state, 3)) return false;
        if (lifetime > 0) l.scheduleTick(pos, state.getBlock(), lifetime + l.random.nextInt(20));
        return true;
    }

    /** Convierte agua quieta de la superficie en hielo escarchado (se derrite solo, como el de Paso Helado). */
    public static void freezeWater(ServerLevel l, BlockPos center, int r) {
        BlockState frosted = Blocks.FROSTED_ICE.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 1, r))) {
            if (p.distSqr(center) > r * r) continue;
            BlockState s = l.getBlockState(p);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource() && l.getBlockState(p.above()).isAir()) {
                l.setBlockAndUpdate(p, frosted);
                l.scheduleTick(p.immutable(), Blocks.FROSTED_ICE, 60 + l.random.nextInt(60));
            }
        }
    }
}

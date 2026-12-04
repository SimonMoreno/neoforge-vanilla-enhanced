package nve.arts.spell;

import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nve.arts.law.Shape;

/** Todo lo que un hechizo necesita saber en el momento de lanzarse. */
public record Ctx(ServerLevel level, LivingEntity caster, int lvl, ArtsSpell spell, Shape shape, boolean silent, CastSource source) {

    /** Poder del hechizo: nivel × atributos de poder de la escuela del lanzador. */
    public float power() {
        return spell.getSpellPower(lvl, caster);
    }

    /** Daño = poder × factor × forma. */
    public float dmg(float k) {
        return power() * k * shape.damage;
    }

    public Vec3 eye() {
        return caster.getEyePosition();
    }

    public Vec3 look() {
        return caster.getLookAngle();
    }

    public Vec3 hand() {
        return caster.getEyePosition().add(caster.getLookAngle().scale(0.9)).subtract(0, 0.25, 0);
    }

    public HitResult ray(float range) {
        return Utils.raycastForEntity(level, caster, range, true, 0.35f);
    }

    /** Punto apuntado: el pie del blanco, el bloque o el final del alcance. */
    public Vec3 aimPoint(float range) {
        HitResult h = ray(range);
        if (h instanceof EntityHitResult eh) return eh.getEntity().position();
        return h.getLocation();
    }

    public LivingEntity aimed(float range) {
        HitResult h = ray(range);
        if (h instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity le) return le;
        return null;
    }

    public Vec3 ground(Vec3 p) {
        return Utils.moveToRelativeGroundLevel(level, p, 6);
    }

    public Player player() {
        return caster instanceof Player p ? p : null;
    }

    public int seconds(float s) {
        return Math.round(s * 20);
    }
}

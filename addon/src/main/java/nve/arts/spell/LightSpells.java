package nve.arts.spell;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.entity.LampSpirit;
import nve.arts.registry.ArtsRegistries;

import java.util.ArrayList;
import java.util.List;

import static nve.arts.spell.Spells.*;

/**
 * La Luz (escuela sagrada de Iron's): curación, desintoxicación, barreras y golpe divino.
 * Y la Evocación: convocación por círculo y la perturbación de la magia.
 */
final class LightSpells {
    private LightSpells() {}

    static final ResourceLocation LIGHT = SchoolRegistry.HOLY_RESOURCE;
    static final ResourceLocation EVOCATION = SchoolRegistry.EVOCATION_RESOURCE;

    static List<ArtsSpell.Builder> all() {
        return List.of(
                // Principiante: cierra cortes leves. Apuntando a un aliado lo cura a él.
                ArtsSpell.builder("healing", LIGHT, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.LIGHT)
                        .levels(10).mana(10, 2).power(4, 1).cooldown(2)
                        .anim(SpellAnimations.SELF_CAST_ANIMATION, SpellAnimations.SELF_CAST_ANIMATION)
                        .info((s, l, c) -> List.of(healing(s, l, c, 1f), text("heal_target")))
                        .onCast(c -> heal(c, c.power(), 0)),

                // Intermedio: suelda huesos rotos.
                ArtsSpell.builder("x_healing", LIGHT, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.LIGHT)
                        .levels(8).cast(20).mana(30, 5).power(8, 2).cooldown(8)
                        .info((s, l, c) -> List.of(healing(s, l, c, 1.5f), text("x_healing")))
                        .onCast(c -> heal(c, c.power() * 1.5f, 1)),

                // Avanzado: heridas abiertas y miembros recién cortados.
                ArtsSpell.builder("shine_healing", LIGHT, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.LIGHT)
                        .levels(6).cast(40).mana(70, 10).power(12, 3).cooldown(30)
                        .info((s, l, c) -> List.of(healing(s, l, c, 2.5f), text("shine_healing")))
                        .onCast(c -> heal(c, c.power() * 2.5f, 2)),

                ArtsSpell.builder("detoxification", LIGHT, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.LIGHT)
                        .levels(3).mana(15, 5).power(1, 0).cooldown(4)
                        .anim(SpellAnimations.SELF_CAST_ANIMATION, SpellAnimations.SELF_CAST_ANIMATION)
                        .info((s, l, c) -> List.of(text("detox_" + l)))
                        .onCast(c -> {
                            LivingEntity t = target(c);
                            List<Holder<MobEffect>> cure = new ArrayList<>(List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.HUNGER, MobEffects.CONFUSION));
                            if (c.lvl() >= 2) cure.addAll(List.of(MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN));
                            if (c.lvl() >= 3) cure.addAll(List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS, MobEffects.MOVEMENT_SLOWDOWN));
                            cure.forEach(t::removeEffect);
                            Fx.burst(c.level(), Fx.dust(0x7CFC9A, 1.2f), t.getBoundingBox().getCenter(), 25, 0.5, 0);
                            Fx.sound(c.level(), t.position(), SoundEvents.BREWING_STAND_BREW, 1f, 1.3f);
                        }),

                // Principiante (barrera): escudo que aísla de la magia, del fuego y del frío. Cubre a los tuyos cerca.
                ArtsSpell.builder("magic_shield", LIGHT, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.LIGHT)
                        .levels(6).mana(20, 4).power(1, 0).cooldown(30)
                        .anim(SpellAnimations.SELF_CAST_TWO_HANDS, SpellAnimations.SELF_CAST_TWO_HANDS)
                        .info((s, l, c) -> List.of(duration((15 + 5 * l) * 20), text("magic_shield")))
                        .onCast(c -> {
                            for (LivingEntity e : Fx.allies(c, c.caster().position(), 4))
                                Fx.effect(e, ArtsRegistries.MAGIC_SHIELD, (15 + 5 * c.lvl()) * 20, 0, c.caster());
                            Fx.burst(c.level(), ParticleTypes.END_ROD, c.caster().position().add(0, 1, 0), 30, 0.8, 0.05);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.2f);
                        }),

                // Intermedio (barrera): muro que frena golpes y proyectiles.
                ArtsSpell.builder("physical_shield", LIGHT, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.LIGHT)
                        .levels(6).mana(30, 5).power(1, 0).cooldown(20)
                        .anim(SpellAnimations.SELF_CAST_TWO_HANDS, SpellAnimations.SELF_CAST_TWO_HANDS)
                        .info((s, l, c) -> List.of(duration(120 + 20 * l), text("wall_blocks")))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.caster().position().add(flatLook(c).scale(2.5)));
                            field(c, ArtsField.Kind.BARRIER_WALL, at, 2.5f, 120 + 20 * c.lvl(), 0);
                            Fx.sound(c.level(), at, SoundEvents.BEACON_ACTIVATE, 1f, 1.6f);
                        }),

                // Principiante (golpe divino): luz blanca que daña a espíritus y muertos.
                ArtsSpell.builder("exorcist_light", LIGHT, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.LIGHT)
                        .levels(10).mana(10, 2).power(8, 2).cooldown(1.5)
                        .sounds(null, () -> SoundEvents.AMETHYST_BLOCK_CHIME)
                        .info((s, l, c) -> List.of(damage(s, l, c, 2.4f), text("exorcist")))
                        .onCast(c -> bolt(c, ElementBolt.Kind.LIGHT, c.dmg(0.8f), 0.8f)),

                // Rey (barrera): encierra al blanco; adentro la magia no toma forma.
                ArtsSpell.builder("confinement_barrier", LIGHT, SpellRarity.LEGENDARY, CastType.LONG).element(ArtsSpell.Element.LIGHT).uninterruptible()
                        .levels(3).cast(60).mana(150, 30).power(1, 0).cooldown(120)
                        .info((s, l, c) -> List.of(duration((8 + 2 * l) * 20), distance(24), text("confinement")))
                        .onCast(c -> {
                            LivingEntity t = c.aimed(24);
                            if (t == null || !Fx.hostile(c.caster(), t)) return;
                            int dur = (8 + 2 * c.lvl()) * 20 / (isBoss(t) ? 2 : 1);
                            float r = Math.max(1.6f, t.getBbWidth() * 0.5f + 1.2f) * (c.shape() == nve.arts.law.Shape.EXPANDED ? 1.3f : 1f);
                            ArtsField.spawn(c.level(), c.caster(), c.spell().getSpellId(), ArtsField.Kind.CONFINEMENT, t.position().add(0, r * 0.8, 0), r, dur, 0);
                            Fx.sound(c.level(), t.position(), SoundEvents.BEACON_ACTIVATE, 2f, 0.6f);
                        }),

                // ---------------- Evocación ----------------

                // Círculo de convocación: espíritus farol que dan luz. Gastan casi nada.
                ArtsSpell.builder("lamplight_spirits", EVOCATION, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.MANA)
                        .levels(5).mana(15, 3).power(1, 0).cooldown(10)
                        .anim(SpellAnimations.SELF_CAST_ANIMATION, SpellAnimations.SELF_CAST_ANIMATION)
                        .info((s, l, c) -> List.of(text("lamps", 1 + (l - 1) / 2), duration((3 + 2 * l) * 1200)))
                        .onCast(c -> {
                            LampSpirit.summon(c.level(), c.caster(), 1 + (c.lvl() - 1) / 2, (3 + 2 * c.lvl()) * 1200);
                            Fx.ring(c.level(), ParticleTypes.END_ROD, c.caster().position().add(0, 0.1, 0), 1.2, 16, 0.05);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
                        }),

                // Perturbar la magia: el maná del blanco no toma forma. Destruye hechizos en vuelo en su camino.
                ArtsSpell.builder("disturb_magic", EVOCATION, SpellRarity.RARE, CastType.INSTANT).element(ArtsSpell.Element.MANA)
                        .levels(5).mana(30, 5).power(1, 0).cooldown(10)
                        .info((s, l, c) -> List.of(duration(40 + 20 * l), distance(16), text("disturb")))
                        .onCast(c -> {
                            Vec3 from = c.eye(), to = from.add(c.look().scale(16));
                            for (AbstractMagicProjectile p : c.level().getEntitiesOfClass(AbstractMagicProjectile.class, new AABB(from, to).inflate(1.5))) {
                                if (p.getOwner() == c.caster()) continue;
                                Vec3 q = p.position();
                                Vec3 d = to.subtract(from);
                                double t = Math.max(0, Math.min(1, q.subtract(from).dot(d) / d.lengthSqr()));
                                if (from.add(d.scale(t)).distanceToSqr(q) < 2.25) {
                                    c.level().sendParticles(ParticleTypes.WITCH, q.x, q.y, q.z, 10, .2, .2, .2, .05);
                                    p.discard();
                                }
                            }
                            LivingEntity t = c.aimed(16);
                            Fx.line(c.level(), ParticleTypes.WITCH, c.hand(), t != null ? t.getBoundingBox().getCenter() : to, 0.4, 0.05);
                            if (t != null && Fx.hostile(c.caster(), t)) {
                                if (t instanceof AbstractSpellCastingMob m && m.isCasting()) m.cancelCast();
                                if (t instanceof ServerPlayer sp) io.redspace.ironsspellbooks.api.util.Utils.serverSideCancelCast(sp);
                                Fx.effect(t, ArtsRegistries.DISTURBED, (40 + 20 * c.lvl()) / (isBoss(t) ? 2 : 1), 0, c.caster());
                                for (ArtsField f : c.level().getEntitiesOfClass(ArtsField.class, t.getBoundingBox().inflate(3))) f.discard();
                                Fx.burst(c.level(), ParticleTypes.REVERSE_PORTAL, t.getBoundingBox().getCenter(), 30, 0.4, 0.1);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1f, 0.8f);
                        })
        );
    }

    /** Aliado apuntado (a 12 bloques) o el propio lanzador. */
    private static LivingEntity target(Ctx c) {
        LivingEntity t = c.aimed(12);
        return t != null && !Fx.hostile(c.caster(), t) ? t : c.caster();
    }

    /** tier 0: cortes; 1: huesos (lentitud, debilidad, fatiga); 2: heridas graves (todo lo dañino + regeneración). */
    private static void heal(Ctx c, float amount, int tier) {
        LivingEntity t = target(c);
        t.heal(amount);
        if (tier >= 1) for (Holder<MobEffect> e : List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN)) t.removeEffect(e);
        if (tier >= 2) {
            List<Holder<MobEffect>> bad = t.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(h -> h.value().getCategory() == MobEffectCategory.HARMFUL).toList();
            bad.forEach(t::removeEffect);
            t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1), c.caster());
            t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0), c.caster());
        }
        Vec3 at = t.getBoundingBox().getCenter();
        Fx.burst(c.level(), tier >= 2 ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER, at, 10 + tier * 15, 0.5, 0.05);
        Fx.burst(c.level(), ParticleTypes.HEART, at.add(0, 0.6, 0), 2 + tier, 0.3, 0);
        Fx.sound(c.level(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.2f - tier * 0.15f);
    }
}

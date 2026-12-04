package nve.arts.spell;

import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import nve.arts.NveArts;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.registry.ArtsRegistries;

import java.util.List;

import static nve.arts.spell.Spells.*;

/** Aeromancia: la escuela del Viento (nueva). */
final class WindSpells {
    private WindSpells() {}

    static final ResourceLocation WIND = NveArts.id("wind");

    static List<ArtsSpell.Builder> all() {
        return List.of(
                // Principiante: ráfaga. Mirando al suelo (o agachado) empuja al propio mago: esquivar, frenar una caída.
                ArtsSpell.builder("wind_blast", WIND, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.WIND)
                        .levels(8).mana(10, 2).power(3, 1).cooldown(2)
                        .sounds(null, () -> SoundEvents.BREEZE_SHOOT)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.3f), distance(7), text("wind_blast")))
                        .onCast(c -> {
                            LivingEntity self = c.caster();
                            if (self.isShiftKeyDown() || self.getXRot() > 50) {
                                Vec3 push = c.look().scale(-1.3 * c.shape().damage);
                                self.setDeltaMovement(self.getDeltaMovement().scale(0.3).add(push.x, Math.max(push.y, 0.35), push.z));
                                self.hurtMarked = true;
                                self.fallDistance = 0;
                                c.level().sendParticles(ParticleTypes.GUST_EMITTER_SMALL, self.getX(), self.getY(), self.getZ(), 1, 0, 0, 0, 0);
                            } else {
                                for (LivingEntity e : Fx.cone(c, 7, 0.7)) {
                                    Fx.hurt(c, e, c.dmg(0.3f));
                                    Fx.push(e, c.look().add(0, 0.2, 0), 1.3 * c.shape().area);
                                }
                                Vec3 q = c.eye().add(c.look().scale(2.5));
                                c.level().sendParticles(ParticleTypes.GUST, q.x, q.y, q.z, 1, 0, 0, 0, 0);
                                Fx.line(c.level(), ParticleTypes.CLOUD, c.hand(), c.eye().add(c.look().scale(7)), 0.6, 0.3);
                            }
                            Fx.sound(c.level(), self.position(), SoundEvents.WIND_CHARGE_BURST.value(), 0.8f, 1.2f);
                        }),

                // Intermedio: onda de vacío. Una hoja de aire que corta y arroja lejos.
                ArtsSpell.builder("vacuum_wave", WIND, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.WIND)
                        .levels(8).mana(15, 3).power(8, 2).cooldown(3)
                        .anim(SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION)
                        .sounds(null, () -> SoundEvents.PLAYER_ATTACK_SWEEP)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.8f), text("knockback")))
                        .onCast(c -> {
                            bolt(c, ElementBolt.Kind.VACUUM, c.dmg(0.8f), 1f).setPierceLevel(1);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_SHOOT, 1f, 1.4f);
                        }),

                // Intermedio: látigo de viento que ata al blanco.
                ArtsSpell.builder("wind_bind", WIND, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.WIND)
                        .levels(6).mana(25, 5).power(1, 0).cooldown(12)
                        .info((s, l, c) -> List.of(duration(40 + 10 * l), distance(20), text("binds")))
                        .onCast(c -> {
                            LivingEntity t = c.aimed(20);
                            Vec3 end = t != null ? t.getBoundingBox().getCenter() : c.eye().add(c.look().scale(20));
                            Fx.line(c.level(), ParticleTypes.CLOUD, c.hand(), end, 0.35, 0.05);
                            if (t != null && Fx.hostile(c.caster(), t)) {
                                Fx.effect(t, ArtsRegistries.BOUND, (40 + 10 * c.lvl()) / (isBoss(t) ? 2 : 1), 0, c.caster());
                                Fx.hurt(c, t, 1f);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_JUMP, 1f, 1.5f);
                        }),

                // Intermedio (mixta fuego + viento): viento caliente que enciende.
                ArtsSpell.builder("blast", WIND, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.WIND).mixed("fire")
                        .levels(6).mana(25, 5).power(7, 2).cooldown(6)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.7f), distance(8), text("mixed", Component.translatable("nve.school.fire"))))
                        .onCast(c -> {
                            for (LivingEntity e : Fx.cone(c, 8, 0.75)) {
                                e.igniteForTicks(80);
                                Fx.hurt(c, e, c.dmg(0.7f));
                                Fx.push(e, c.look().add(0, 0.2, 0), 0.9);
                            }
                            for (int i = 1; i <= 8; i++) {
                                Vec3 q = c.eye().add(c.look().scale(i)).subtract(0, 0.3, 0);
                                c.level().sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 6, i * 0.1, i * 0.06, i * 0.1, 0.05);
                                c.level().sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 2, i * 0.1, i * 0.06, i * 0.1, 0.02);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.FIRECHARGE_USE, 1f, 1.3f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_SHOOT, 1f, 0.8f);
                        }),

                // Avanzado: onda de choque estruendosa. Rompe vidrio y hojas si el mundo lo permite.
                ArtsSpell.builder("sonic_blast", WIND, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.WIND)
                        .levels(6).cast(15).mana(45, 8).power(14, 3).cooldown(14)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), distance(14), text("sonic_blast")))
                        .onCast(c -> {
                            double range = 14 * c.shape().area;
                            for (LivingEntity e : Fx.cone(c, range, 0.82)) {
                                Fx.hurt(c, e, c.dmg(1f));
                                Fx.push(e, c.look().add(0, 0.4, 0), 2.0);
                            }
                            for (int i = 2; i <= range; i += 2) {
                                Vec3 q = c.eye().add(c.look().scale(i));
                                c.level().sendParticles(ParticleTypes.SONIC_BOOM, q.x, q.y, q.z, 1, 0, 0, 0, 0);
                            }
                            shatter(c, range);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 1.6f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2f, 0.6f);
                        }),

                // Avanzado: taladro de viento giratorio que atraviesa todo lo que encuentra.
                ArtsSpell.builder("tornado_impact", WIND, SpellRarity.RARE, CastType.INSTANT).element(ArtsSpell.Element.WIND)
                        .levels(8).mana(35, 6).power(12, 3).cooldown(8)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), text("pierce")))
                        .onCast(c -> {
                            bolt(c, ElementBolt.Kind.DRILL, c.dmg(1f), 1f).setInfinitePiercing();
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_SHOOT, 1.2f, 0.6f);
                        }),

                // Avanzado (mixta agua + viento): viento helado que congela lo mojado.
                ArtsSpell.builder("bora_blast", WIND, SpellRarity.RARE, CastType.INSTANT).element(ArtsSpell.Element.WIND).mixed("ice")
                        .levels(6).mana(35, 6).power(6, 2).cooldown(10)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), distance(10), text("mixed", Component.translatable("nve.school.ice"))))
                        .onCast(c -> {
                            for (LivingEntity e : Fx.cone(c, 10, 0.75)) {
                                Fx.soak(e, 40, c.caster());
                                Fx.hurt(c, e, c.dmg(0.6f));
                                Utils.addFreezeTicks(e, 120);
                                Fx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 2, c.caster());
                                Fx.push(e, c.look(), 0.6);
                            }
                            for (int i = 1; i <= 10; i++) {
                                Vec3 q = c.eye().add(c.look().scale(i)).subtract(0, 0.3, 0);
                                c.level().sendParticles(ParticleTypes.SNOWFLAKE, q.x, q.y, q.z, 8, i * 0.09, i * 0.05, i * 0.09, 0.05);
                                c.level().sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 2, i * 0.09, i * 0.05, i * 0.09, 0.02);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.POWDER_SNOW_BREAK, 1.5f, 0.6f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_SHOOT, 1f, 0.7f);
                        }),

                // Santo: viento violento en todas direcciones.
                ArtsSpell.builder("violent_storm", WIND, SpellRarity.EPIC, CastType.LONG).element(ArtsSpell.Element.WIND).uninterruptible()
                        .levels(5).cast(40).mana(100, 15).power(14, 3).cooldown(40)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), radius(10 + l)))
                        .onTick(c -> Fx.wave(c.level(), ParticleTypes.CLOUD, c.caster().position().add(0, 0.3, 0), 8, 0.3))
                        .onCast(c -> {
                            Vec3 at = c.caster().position();
                            double r = (10 + c.lvl()) * c.shape().area;
                            for (LivingEntity e : Fx.hostiles(c, at, r)) {
                                Fx.hurt(c, e, c.dmg(1f));
                                Fx.push(e, e.position().subtract(at).normalize().add(0, 0.6, 0), 2.5);
                            }
                            c.level().sendParticles(ParticleTypes.GUST_EMITTER_LARGE, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
                            Fx.wave(c.level(), ParticleTypes.CLOUD, at.add(0, 0.5, 0), 64, r * 0.1);
                            Fx.wave(c.level(), ParticleTypes.GUST, at.add(0, 1.5, 0), 12, r * 0.06);
                            Fx.sound(c.level(), at, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3f, 0.5f);
                        }),

                // Santo: un tornado que avanza, arrastra y levanta. Despeja las nubes al nacer.
                ArtsSpell.builder("tornado", WIND, SpellRarity.EPIC, CastType.LONG).element(ArtsSpell.Element.WIND).uninterruptible()
                        .levels(5).cast(60).mana(110, 15).power(5, 1).cooldown(60)
                        .anim(SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), duration(200 + 40 * l), text("tornado")))
                        .onTick(c -> {
                            Vec3 at = c.ground(c.aimPoint(24));
                            Fx.burst(c.level(), ParticleTypes.CLOUD, at.add(0, 1, 0), 3, 0.8, 0.05);
                        })
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(24));
                            field(c, ArtsField.Kind.TORNADO, at, 4, 200 + 40 * c.lvl(), c.dmg(0.6f));
                            if (c.level().isRaining()) c.level().setWeatherParameters(12000, 0, false, false);
                            Fx.sound(c.level(), at, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3f, 0.4f);
                        })
        );
    }

    /** Rompe vidrio y hojas en el cono (respeta mobGriefing y la protección del lugar). */
    private static void shatter(Ctx c, double range) {
        var l = c.level();
        if (!l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        Player p = c.player();
        if (p != null && !p.mayBuild()) return;
        for (int i = 1; i <= range; i++) {
            Vec3 q = c.eye().add(c.look().scale(i));
            for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(q).offset(-1, -1, -1), BlockPos.containing(q).offset(1, 1, 1))) {
                BlockState s = l.getBlockState(b);
                if ((s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(BlockTags.LEAVES)) && (p == null || l.mayInteract(p, b)))
                    l.destroyBlock(b, false, c.caster());
            }
        }
    }
}

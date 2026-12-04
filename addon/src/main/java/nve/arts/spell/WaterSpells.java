package nve.arts.spell;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.item.IceBladeItem;
import nve.arts.law.Shape;
import nve.arts.registry.ArtsRegistries;

import java.util.List;

import static nve.arts.spell.Spells.*;

/**
 * Hidromancia (la escuela "ice" de Iron's: en este mundo el hielo es agua quieta) y la Tormenta, que nació
 * de estudiar el agua de las nubes.
 */
final class WaterSpells {
    private WaterSpells() {}

    static final ResourceLocation WATER = SchoolRegistry.ICE_RESOURCE;
    static final ResourceLocation STORM = SchoolRegistry.LIGHTNING_RESOURCE;

    static List<ArtsSpell.Builder> all() {
        return List.of(
                ArtsSpell.builder("water_ball", WATER, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.WATER)
                        .levels(10).mana(8, 2).power(6, 1).cooldown(1)
                        .sounds(null, () -> SoundEvents.BUCKET_EMPTY)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.5f), text("soaks"), text("shapeable")))
                        .onCast(c -> bolt(c, ElementBolt.Kind.WATER, c.dmg(0.5f), 1f).soak(160)),

                ArtsSpell.builder("water_shield", WATER, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.WATER)
                        .levels(6).mana(20, 4).power(1, 0).cooldown(10)
                        .anim(SpellAnimations.SELF_CAST_TWO_HANDS, SpellAnimations.SELF_CAST_TWO_HANDS)
                        .info((s, l, c) -> List.of(duration(100 + 20 * l), text("wall_blocks")))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.caster().position().add(flatLook(c).scale(2.5)));
                            field(c, ArtsField.Kind.WATER_WALL, at, 2.5f, 100 + 20 * c.lvl(), 0);
                            Fx.sound(c.level(), at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, 0.8f);
                        }),

                ArtsSpell.builder("ice_blade", WATER, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.ICE)
                        .levels(5).mana(25, 2).power(1, 0).cooldown(30)
                        .anim(SpellAnimations.SELF_CAST_ANIMATION, SpellAnimations.SELF_CAST_ANIMATION)
                        .info((s, l, c) -> List.of(duration(1200 + 600 * l), text("ice_blade")))
                        .onCast(c -> {
                            if (!(c.caster() instanceof Player p)) return;
                            ItemStack blade = IceBladeItem.conjure(c.level(), 1200 + 600 * c.lvl());
                            if (!p.getInventory().add(blade)) p.drop(blade, false);
                            Fx.sound(c.level(), p.position(), SoundEvents.AMETHYST_BLOCK_PLACE, 1f, 1.4f);
                            Fx.burst(c.level(), ParticleTypes.SNOWFLAKE, c.hand(), 15, .2, .05);
                        }),

                // Utilidad: agua donde haga falta. Agachado deja una fuente de agua.
                ArtsSpell.builder("waterfall", WATER, SpellRarity.COMMON, CastType.CONTINUOUS).element(ArtsSpell.Element.WATER)
                        .levels(3).cast(80).mana(2, 1).power(1, 0).cooldown(2)
                        .info((s, l, c) -> List.of(distance(8), text("waterfall")))
                        .onCast(WaterSpells::waterfall)
                        .onTick(c -> {
                            Vec3 to = c.eye().add(c.look().scale(8));
                            HitResult h = c.level().clip(new ClipContext(c.eye(), to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, c.caster()));
                            Fx.line(c.level(), ParticleTypes.FALLING_WATER, c.hand(), h.getLocation(), 0.5, 0.05);
                            Fx.burst(c.level(), ParticleTypes.SPLASH, h.getLocation(), 3, 0.2, 0.1);
                        }),

                ArtsSpell.builder("water_cannon", WATER, SpellRarity.UNCOMMON, CastType.CONTINUOUS).element(ArtsSpell.Element.WATER)
                        .levels(8).cast(60).mana(6, 2).power(4, 1).cooldown(8)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.5f), text("per_pulse"), distance(14), text("soaks")))
                        .onCast(c -> {
                            double cos = c.shape() == Shape.CONCENTRATED ? 0.97 : c.shape() == Shape.EXPANDED ? 0.85 : 0.93;
                            for (LivingEntity e : Fx.cone(c, 14, cos)) {
                                Fx.hurt(c, e, c.dmg(0.5f));
                                Fx.soak(e, 120, c.caster());
                                Fx.push(e, c.look().add(0, 0.15, 0), 1.0 * c.shape().damage);
                            }
                            Fx.extinguish(c.level(), BlockPos.containing(c.eye().add(c.look().scale(6))), 3);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.8f, 1.2f);
                        })
                        .onTick(c -> {
                            Vec3 a = c.hand();
                            for (int i = 1; i <= 14; i += 1) {
                                Vec3 q = a.add(c.look().scale(i));
                                c.level().sendParticles(i % 3 == 0 ? ParticleTypes.BUBBLE : ParticleTypes.SPLASH, q.x, q.y, q.z, 2, 0.1 + i * 0.02, 0.1 + i * 0.02, 0.1 + i * 0.02, 0.05);
                            }
                        }),

                // Intermedio: columna de hielo que brota del suelo. Sirve para subir y mirar lejos.
                ArtsSpell.builder("ice_pillar", WATER, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.ICE)
                        .levels(8).mana(20, 4).power(8, 2).cooldown(5)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.TOUCH_GROUND_ANIMATION)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.9f), text("pillar_height", Math.min(6, 3 + l / 3)), distance(20)))
                        .onCast(c -> pillar(c, ArtsRegistries.CONJURED_ICE.get().defaultBlockState(), 0.9f, true)),

                ArtsSpell.builder("water_splash", WATER, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.WATER)
                        .levels(6).cast(10).mana(20, 4).power(1, 0).cooldown(6)
                        .info((s, l, c) -> List.of(radius(3.5 + 0.5 * l), text("soaks_area")))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(20));
                            double r = (3.5 + 0.5 * c.lvl()) * c.shape().area;
                            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 3, r))) {
                                if (Fx.hostile(c.caster(), e)) Fx.soak(e, 240, c.caster());
                                else e.clearFire();
                            }
                            Fx.extinguish(c.level(), BlockPos.containing(at), (int) Math.min(6, r));
                            Fx.column(c.level(), ParticleTypes.FALLING_WATER, at.add(0, 3, 0), r, 1, 80, 0);
                            Fx.column(c.level(), ParticleTypes.SPLASH, at, r, 0.3, 60, 0.2);
                            Fx.sound(c.level(), at, SoundEvents.GENERIC_SPLASH, 1.5f, 0.8f);
                        }),

                ArtsSpell.builder("icicle_edge", WATER, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.ICE)
                        .levels(8).mana(18, 3).power(9, 2).cooldown(3)
                        .anim(SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION)
                        .sounds(null, () -> SoundEvents.PLAYER_ATTACK_SWEEP)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.8f), text("pierce")))
                        .onCast(c -> bolt(c, ElementBolt.Kind.ICE_CRESCENT, c.dmg(0.8f), 1f).freeze(60).setInfinitePiercing()),

                ArtsSpell.builder("flood_flush", WATER, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.WATER)
                        .levels(6).mana(25, 5).power(4, 1).cooldown(10)
                        .anim(SpellAnimations.SELF_CAST_TWO_HANDS, SpellAnimations.SELF_CAST_TWO_HANDS)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.3f), distance(10), text("soaks")))
                        .onCast(c -> {
                            for (LivingEntity e : Fx.cone(c, 10, 0.6)) {
                                Fx.hurt(c, e, c.dmg(0.3f));
                                Fx.soak(e, 160, c.caster());
                                Fx.push(e, flatLook(c).add(0, 0.25, 0), 1.6 * c.shape().area);
                            }
                            for (int i = 1; i <= 10; i++) {
                                Vec3 q = c.caster().position().add(flatLook(c).scale(i)).add(0, 0.3, 0);
                                c.level().sendParticles(ParticleTypes.SPLASH, q.x, q.y, q.z, 12, i * 0.12, 0.3, i * 0.12, 0.2);
                                Fx.extinguish(c.level(), BlockPos.containing(q), 1);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5f, 0.6f);
                        }),

                ArtsSpell.builder("icicle_field", WATER, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.ICE)
                        .levels(6).cast(20).mana(45, 8).power(8, 2).cooldown(15)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), radius(4 + 0.5 * l), text("freezes_soaked")))
                        .onCast(c -> field(c, ArtsField.Kind.ICICLE_FIELD, c.ground(c.aimPoint(20)), 4 + 0.5f * c.lvl(), 60, c.dmg(0.6f))),

                ArtsSpell.builder("icicle_break", WATER, SpellRarity.RARE, CastType.INSTANT).element(ArtsSpell.Element.ICE)
                        .levels(8).mana(30, 5).power(6, 1).cooldown(8)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.5f), text("projectiles", 4 + l / 2)))
                        .onCast(c -> {
                            int n = 4 + c.lvl() / 2;
                            for (int i = 0; i < n; i++) {
                                Vec3 dir = c.look().add(Utils.getRandomVec3(0.12));
                                ElementBolt.shoot(c, ElementBolt.Kind.ICICLE, c.dmg(0.5f), c.shape().size, c.hand(), dir).freeze(40);
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.GLASS_BREAK, 1f, 1.5f);
                        }),

                ArtsSpell.builder("blizzard_storm", WATER, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.ICE)
                        .levels(6).cast(20).mana(55, 8).power(7, 1).cooldown(18)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), text("projectiles", 24 + 2 * l), text("all_directions")))
                        .onTick(c -> Fx.burst(c.level(), ParticleTypes.SNOWFLAKE, c.caster().position().add(0, 1, 0), 4, 1.2, 0.02))
                        .onCast(c -> {
                            int n = 24 + 2 * c.lvl();
                            Vec3 from = c.caster().position().add(0, c.caster().getBbHeight() * 0.6, 0);
                            for (int i = 0; i < n; i++) {
                                double a = Math.PI * 2 * i / n, pitch = Math.toRadians(-10 + c.level().random.nextDouble() * 30);
                                Vec3 dir = new Vec3(Math.cos(a) * Math.cos(pitch), Math.sin(pitch), Math.sin(a) * Math.cos(pitch));
                                ElementBolt.shoot(c, ElementBolt.Kind.ICICLE, c.dmg(0.6f), c.shape().size, from.add(dir.scale(0.8)), dir).freeze(80);
                            }
                            Fx.sound(c.level(), from, SoundEvents.POWDER_SNOW_BREAK, 2f, 0.5f);
                            Fx.sound(c.level(), from, SoundEvents.GLASS_BREAK, 1.5f, 0.6f);
                        }),

                // Avanzado, utilidad: llamar a la lluvia. Mal visto por los maestros: tocar el clima tiene consecuencias.
                ArtsSpell.builder("squall", WATER, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.WATER).uninterruptible()
                        .levels(3).cast(60).mana(120, 0).power(1, 0).cooldown(600)
                        .anim(SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(duration(6000 + 3000 * l), text("squall")))
                        .onTick(c -> Fx.burst(c.level(), ParticleTypes.CLOUD, c.caster().position().add(0, 4, 0), 4, 1.5, 0.01))
                        .onCast(c -> {
                            c.level().setWeatherParameters(0, 6000 + 3000 * c.lvl(), true, false);
                            hydrate(c, BlockPos.containing(c.caster().position()), 12);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.WEATHER_RAIN_ABOVE, 2f, 0.8f);
                        }),

                // Avanzado (mixta agua + viento): empapar y congelar en un solo aliento.
                ArtsSpell.builder("frost_nova", WATER, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.ICE).mixed("wind")
                        .levels(6).cast(20).mana(50, 8).power(9, 2).cooldown(20)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.8f), radius(5 + 0.5 * l), text("mixed", Component.translatable("nve.school.wind"))))
                        .onCast(c -> {
                            Vec3 at = c.caster().position();
                            float r = 5 + 0.5f * c.lvl();
                            for (LivingEntity e : Fx.hostiles(c, at, r * c.shape().area)) Fx.soak(e, 60, c.caster());
                            Fx.wave(c.level(), ParticleTypes.SPLASH, at.add(0, 0.5, 0), 40, r * 0.08);
                            field(c, ArtsField.Kind.ICICLE_FIELD, at, r, 40, c.dmg(0.8f));
                        }),

                // Avanzado (mixta agua + fuego): niebla espesa. Los tuyos desaparecen; los demás no ven.
                ArtsSpell.builder("deep_mist", WATER, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.WATER).mixed("fire")
                        .levels(5).cast(30).mana(45, 8).power(1, 0).cooldown(30)
                        .info((s, l, c) -> List.of(radius(7 + l), duration(300 + 60 * l), text("deep_mist"), text("mixed", Component.translatable("nve.school.fire"))))
                        .onCast(c -> {
                            field(c, ArtsField.Kind.DEEP_MIST, c.caster().position(), 7 + c.lvl(), 300 + 60 * c.lvl(), 0);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.FIRE_EXTINGUISH, 1.5f, 0.5f);
                        }),

                // Santo: una nube de tormenta que empapa y castiga con rayos durante medio minuto.
                ArtsSpell.builder("cumulonimbus", WATER, SpellRarity.EPIC, CastType.LONG).element(ArtsSpell.Element.WATER).uninterruptible()
                        .levels(5).cast(80).mana(120, 20).power(10, 3).cooldown(90)
                        .anim(SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1.2f), radius(12 + 2 * l), duration(600 + 100 * l)))
                        .onTick(c -> Fx.burst(c.level(), ParticleTypes.LARGE_SMOKE, c.caster().position().add(0, 8, 0), 6, 3, 0.01))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(32));
                            int dur = 600 + 100 * c.lvl();
                            field(c, ArtsField.Kind.CUMULONIMBUS, at, 12 + 2 * c.lvl(), dur, c.dmg(1.2f));
                            if (!c.level().isThundering()) c.level().setWeatherParameters(0, dur, true, true);
                            Fx.sound(c.level(), at, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.7f);
                        }),

                // Emperador: congela de golpe todo lo que está a la vista.
                ArtsSpell.builder("absolute_zero", WATER, SpellRarity.LEGENDARY, CastType.LONG).element(ArtsSpell.Element.ICE).uninterruptible()
                        .levels(3).cast(100).mana(250, 50).power(20, 5).cooldown(180)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1.5f), radius(20 + 4 * l), text("freezes_all")))
                        .onTick(c -> Fx.wave(c.level(), ParticleTypes.SNOWFLAKE, c.caster().position().add(0, 0.2, 0), 12, 0.6))
                        .onCast(c -> {
                            Vec3 at = c.caster().position();
                            float r = 20 + 4 * c.lvl();
                            for (LivingEntity e : Fx.hostiles(c, at, r)) {
                                Fx.effect(e, ArtsRegistries.FROZEN, isBoss(e) ? 50 : 100, 0, c.caster());
                                Utils.addFreezeTicks(e, 300);
                            }
                            field(c, ArtsField.Kind.ICICLE_FIELD, at, r, 80, c.dmg(1.5f));
                            Fx.sound(c.level(), at, SoundEvents.GLASS_BREAK, 3f, 0.3f);
                        }),

                // ---------------- la Tormenta ----------------

                // Rayo comprimido: paraliza; la electricidad entra por los nervios y no la frena el aura de combate.
                ArtsSpell.builder("electric", STORM, SpellRarity.RARE, CastType.INSTANT).element(ArtsSpell.Element.LIGHTNING)
                        .levels(8).mana(35, 6).power(8, 2).cooldown(6)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.9f), duration(30 + 5 * l), distance(14), text("paralyzes")))
                        .onCast(c -> {
                            LivingEntity t = c.aimed(14);
                            Vec3 end = t != null ? t.getBoundingBox().getCenter() : c.eye().add(c.look().scale(14));
                            Fx.line(c.level(), ParticleTypes.ELECTRIC_SPARK, c.hand(), end, 0.3, 0.08);
                            Fx.burst(c.level(), ParticleTypes.SMOKE, c.hand(), 6, 0.15, 0.01);
                            if (t != null && Fx.hostile(c.caster(), t)) {
                                Fx.hurt(c, t, c.dmg(0.9f));
                                Fx.effect(t, ArtsRegistries.PARALYZED, (30 + 5 * c.lvl()) / (isBoss(t) ? 2 : 1), 0, c.caster());
                                if (t instanceof AbstractSpellCastingMob m && m.isCasting()) m.cancelCast();
                            }
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6f, 1.6f);
                        }),

                // Rey: la nube de tormenta entera condensada en un solo rayo.
                ArtsSpell.builder("lightning", STORM, SpellRarity.LEGENDARY, CastType.LONG).element(ArtsSpell.Element.LIGHTNING).uninterruptible()
                        .levels(3).cast(100).mana(220, 40).power(30, 8).cooldown(120)
                        .anim(SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1.5f), radius(3.5), distance(48)))
                        .onTick(c -> {
                            Vec3 at = c.aimPoint(48).add(0, 12, 0);
                            Fx.burst(c.level(), ParticleTypes.LARGE_SMOKE, at, 8, 2.5, 0.01);
                            if (c.level().random.nextInt(6) == 0) Fx.burst(c.level(), ParticleTypes.ELECTRIC_SPARK, at, 10, 2, 0.1);
                        })
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(48));
                            for (int i = 0; i < 3; i++) {
                                int k = i;
                                Later.run(i * 3, () -> {
                                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(c.level());
                                    if (bolt != null) {
                                        bolt.moveTo(at.add((k - 1) * 0.6, 0, 0));
                                        bolt.setVisualOnly(true);
                                        c.level().addFreshEntity(bolt);
                                    }
                                });
                            }
                            for (LivingEntity e : Fx.hostiles(c, at, 7)) {
                                double d = e.position().distanceTo(at);
                                Fx.hurt(c, e, c.dmg(d <= 3.5 ? 1.5f : 0.5f));
                                Fx.effect(e, ArtsRegistries.PARALYZED, 40, 0, c.caster());
                            }
                            Fx.sound(c.level(), at, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.6f);
                        })
        );
    }

    private static void waterfall(Ctx c) {
        var l = c.level();
        Vec3 to = c.eye().add(c.look().scale(8));
        BlockHitResult h = l.clip(new ClipContext(c.eye(), to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, c.caster()));
        for (LivingEntity e : Fx.cone(c, 8, 0.9)) {
            Fx.soak(e, 100, c.caster());
            Fx.push(e, c.look(), 0.3);
        }
        for (LivingEntity e : Fx.allies(c, h.getLocation(), 2)) e.clearFire();
        if (h.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = h.getBlockPos();
        Fx.extinguish(l, pos, 2);
        BlockState s = l.getBlockState(pos);
        if (s.is(Blocks.CAULDRON)) {
            l.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            return;
        }
        if (s.is(Blocks.WATER_CAULDRON)) {
            l.setBlockAndUpdate(pos, s.setValue(LayeredCauldronBlock.LEVEL, 3));
            return;
        }
        hydrate(c, pos, 2);
        if (c.caster().isShiftKeyDown()) {
            BlockPos place = pos.relative(h.getDirection());
            if (l.dimensionType().ultraWarm()) {
                Fx.burst(l, ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(place), 8, 0.3, 0.02);
                Fx.sound(l, Vec3.atCenterOf(place), SoundEvents.FIRE_EXTINGUISH, 1f, 1f);
            } else if (Fx.replaceable(l, place) && c.caster() instanceof Player p && p.mayBuild() && l.mayInteract(p, place)) {
                l.setBlockAndUpdate(place, Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** Humedece la tierra arada alrededor. */
    static void hydrate(Ctx c, BlockPos center, int r) {
        var l = c.level();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
            BlockState s = l.getBlockState(p);
            if (s.is(Blocks.FARMLAND) && s.getValue(FarmBlock.MOISTURE) < 7) l.setBlock(p, s.setValue(FarmBlock.MOISTURE, 7), 2);
        }
    }

    /**
     * Pilar (hielo o tierra) que brota bajo el blanco y lo lanza. Mirando hacia abajo sin blanco, crece bajo
     * los pies del lanzador y lo sube (atalaya).
     */
    static void pillar(Ctx c, BlockState material, float dmgK, boolean freeze) {
        int h = Math.min(6, 3 + c.lvl() / 3);
        int life = (20 + 5 * c.lvl()) * 20;
        boolean stable = c.silent() && c.shape() == Shape.CONCENTRATED;
        LivingEntity t = c.aimed(20);
        if (t == null && (c.caster().getXRot() > 60 || c.caster().isShiftKeyDown())) {
            LivingEntity self = c.caster();
            BlockPos base = self.blockPosition();
            for (int i = 0; i < h; i++) {
                int k = i;
                Later.run(i * 2, () -> {
                    BlockPos p = base.above(k);
                    if (Fx.replaceable(c.level(), p.above()) && Fx.replaceable(c.level(), p.above(2)) || k == 0) {
                        self.teleportTo(self.getX(), p.getY() + 1.05, self.getZ());
                        self.fallDistance = 0;
                        Fx.place(c, p, material, stable ? 0 : life);
                        Fx.burst(c.level(), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, material), Vec3.atCenterOf(p), 10, 0.4, 0.05);
                    }
                });
            }
            Fx.sound(c.level(), self.position(), material.getSoundType().getPlaceSound(), 1.2f, 0.7f);
            return;
        }
        Vec3 at = t != null ? t.position() : c.ground(c.aimPoint(20));
        BlockPos base = BlockPos.containing(at);
        if (t != null && Fx.hostile(c.caster(), t)) {
            Fx.hurt(c, t, c.dmg(dmgK));
            Fx.push(t, new Vec3(0, 1, 0), 1.1);
            if (freeze) Utils.addFreezeTicks(t, 80);
        }
        for (int i = 0; i < h; i++) {
            int k = i;
            Later.run(i + 1, () -> {
                BlockPos p = base.above(k);
                Fx.place(c, p, material, stable ? 0 : life);
                Fx.burst(c.level(), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, material), Vec3.atCenterOf(p), 8, 0.4, 0.05);
            });
        }
        Fx.sound(c.level(), at, freeze ? SoundEvents.GLASS_PLACE : SoundEvents.ROOTED_DIRT_PLACE, 1.4f, 0.6f);
    }
}

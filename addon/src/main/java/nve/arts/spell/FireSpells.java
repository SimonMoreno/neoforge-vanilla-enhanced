package nve.arts.spell;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.registry.ArtsRegistries;

import java.util.List;

import static nve.arts.spell.Spells.*;

/** Piromancia (escuela de fuego de Iron's). */
final class FireSpells {
    private FireSpells() {}

    static final ResourceLocation FIRE = SchoolRegistry.FIRE_RESOURCE;

    static List<ArtsSpell.Builder> all() {
        return List.of(
                // Principiante: la bala de fuego que todo aprendiz recita primero.
                ArtsSpell.builder("fire_bullet", FIRE, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.FIRE)
                        .levels(10).mana(8, 2).power(8, 1).cooldown(1)
                        .sounds(null, () -> SoundEvents.BLAZE_SHOOT)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), text("shapeable")))
                        .onCast(c -> {
                            ElementBolt b = bolt(c, ElementBolt.Kind.FIRE, c.dmg(0.6f), 0.8f);
                            if (c.shape() == nve.arts.law.Shape.EXPANDED) b.setExplosionRadius(1.8f);
                        }),

                // Principiante: calor en la mano para derretir nieve y hielo y descongelar a los tuyos.
                ArtsSpell.builder("heat_hand", FIRE, SpellRarity.COMMON, CastType.CONTINUOUS).element(ArtsSpell.Element.FIRE)
                        .levels(5).cast(100).mana(3, 1).power(1, 0).cooldown(2)
                        .info((s, l, c) -> List.of(radius(2 + l), text("heat_hand")))
                        .onCast(c -> heatHand(c, 2 + c.lvl()))
                        .onTick(c -> {
                            Vec3 h = c.hand();
                            c.level().sendParticles(ParticleTypes.SMALL_FLAME, h.x, h.y, h.z, 1, .08, .08, .08, 0);
                            if (c.caster().tickCount % 3 == 0) c.level().sendParticles(ParticleTypes.WHITE_ASH, h.x, h.y, h.z, 2, .3, .2, .3, 0);
                        }),

                // Intermedio: una isla de calor alrededor del campamento.
                ArtsSpell.builder("heat_island", FIRE, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.FIRE)
                        .levels(5).cast(20).mana(30, 5).power(1, 0).cooldown(30)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(radius(5), duration(1200 * l), text("heat_island")))
                        .onCast(c -> {
                            heatHand(c, 5);
                            field(c, ArtsField.Kind.HEAT_ISLAND, c.caster().position(), 5, 1200 * c.lvl(), 0);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.CAMPFIRE_CRACKLE, 1.5f, 0.8f);
                        }),

                // Intermedio: corona de llamas alrededor del cuerpo.
                ArtsSpell.builder("burning_place", FIRE, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.FIRE)
                        .levels(6).mana(30, 5).power(8, 2).cooldown(8)
                        .anim(SpellAnimations.SELF_CAST_TWO_HANDS, SpellAnimations.SELF_CAST_TWO_HANDS)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.8f), radius(3 + 0.4 * l)))
                        .onCast(c -> {
                            double r = (3 + 0.4 * c.lvl()) * c.shape().area;
                            Vec3 at = c.caster().position();
                            for (LivingEntity e : Fx.hostiles(c, at, r)) {
                                Fx.hurt(c, e, c.dmg(0.8f));
                                e.igniteForTicks(100);
                                Fx.push(e, e.position().subtract(at).normalize().add(0, 0.3, 0), 0.8);
                            }
                            c.caster().clearFire();
                            Fx.wave(c.level(), ParticleTypes.FLAME, at.add(0, 0.3, 0), 48, r * 0.09);
                            Fx.wave(c.level(), ParticleTypes.FLAME, at.add(0, 1.1, 0), 32, r * 0.08);
                            Fx.burst(c.level(), ParticleTypes.LAVA, at.add(0, 0.5, 0), 12, 0.6, 0.1);
                            Fx.sound(c.level(), at, SoundEvents.FIRECHARGE_USE, 1.4f, 0.7f);
                        }),

                // Intermedio: hoja de llamas en media luna, atraviesa todo.
                ArtsSpell.builder("flame_slice", FIRE, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.FIRE)
                        .levels(8).mana(18, 3).power(9, 2).cooldown(3)
                        .anim(SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION)
                        .sounds(null, () -> SoundEvents.PLAYER_ATTACK_SWEEP)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.8f), text("pierce")))
                        .onCast(c -> {
                            bolt(c, ElementBolt.Kind.FLAME_CRESCENT, c.dmg(0.8f), 1f).setInfinitePiercing();
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BLAZE_SHOOT, 0.8f, 1.3f);
                        }),

                // Intermedio: columna de fuego donde apuntás.
                ArtsSpell.builder("flame_pillar", FIRE, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.FIRE)
                        .levels(8).cast(15).mana(25, 5).power(7, 1).cooldown(6)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.25f), text("per_tick"), distance(24)))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(24));
                            field(c, ArtsField.Kind.FLAME_PILLAR, at, 1.4f, 40, c.dmg(0.25f));
                            Fx.sound(c.level(), at, SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
                        }),

                // Intermedio: la bola grande, de dos metros.
                ArtsSpell.builder("ex_flame", FIRE, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.FIRE)
                        .levels(8).cast(20).mana(35, 6).power(12, 2).cooldown(8)
                        .sounds(() -> SoundEvents.BLAZE_AMBIENT, () -> SoundEvents.GHAST_SHOOT)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), radius(3)))
                        .onTick(c -> gather(c, 0.5))
                        .onCast(c -> bolt(c, ElementBolt.Kind.FIRE, c.dmg(1f), 2.4f).setExplosionRadius(3 * c.shape().area)),

                // Avanzado: la llama del abismo. Recitada cerca del cuerpo, quema también al que la reúne.
                ArtsSpell.builder("exodus_flame", FIRE, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.FIRE)
                        .levels(6).cast(40).mana(60, 10).power(20, 4).cooldown(20)
                        .sounds(() -> SoundEvents.BLAZE_AMBIENT, () -> SoundEvents.GHAST_SHOOT)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1.2f), radius(5), text("exodus")))
                        .onTick(c -> gather(c, 1.1))
                        .onCast(c -> {
                            bolt(c, ElementBolt.Kind.FIRE, c.dmg(1.2f), 3.6f).setExplosionRadius(5 * c.shape().area);
                            if (!c.silent()) {
                                c.caster().igniteForTicks(40);
                                if (c.player() != null) c.player().displayClientMessage(Component.translatable("nve_arts.msg.exodus_burn").withStyle(ChatFormatting.GOLD), true);
                            }
                        }),

                // Avanzado (mixta fuego + tierra): la tierra se abre y escupe lava.
                ArtsSpell.builder("magma_gush", FIRE, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.FIRE).mixed("earth")
                        .levels(6).cast(25).mana(50, 8).power(10, 2).cooldown(15)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), radius(2.5), text("mixed", Component.translatable("nve.school.earth"))))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(20));
                            double r = 2.5 * c.shape().area;
                            BlockState magma = ArtsRegistries.CONJURED_MAGMA.get().defaultBlockState();
                            BlockPos center = BlockPos.containing(at);
                            for (BlockPos p : BlockPos.betweenClosed(center.offset((int) -r, 0, (int) -r), center.offset((int) r, 0, (int) r))) {
                                if (p.distSqr(center) <= r * r && !c.level().getBlockState(p.below()).isAir())
                                    Fx.place(c, p.immutable(), magma, 160);
                            }
                            for (LivingEntity e : Fx.hostiles(c, at, r + 0.5)) {
                                Fx.hurt(c, e, c.dmg(1f));
                                e.igniteForTicks(120);
                                Fx.push(e, new Vec3(0, 1, 0), 0.9);
                            }
                            Fx.column(c.level(), ParticleTypes.LAVA, at, r, 3, 40, 0.3);
                            Fx.column(c.level(), ParticleTypes.FLAME, at, r, 4, 60, 0.2);
                            Fx.sound(c.level(), at, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.7f);
                            Fx.sound(c.level(), at, SoundEvents.LAVA_POP, 2f, 0.6f);
                        }),

                // Santo: las llamas cubren de golpe todo el terreno alrededor.
                ArtsSpell.builder("flash_over", FIRE, SpellRarity.EPIC, CastType.LONG).element(ArtsSpell.Element.FIRE).uninterruptible()
                        .levels(5).cast(40).mana(90, 15).power(14, 3).cooldown(40)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), radius(12)))
                        .onTick(c -> gather(c, 0.8))
                        .onCast(c -> {
                            field(c, ArtsField.Kind.FLASH_OVER, c.caster().position(), 12, 25, c.dmg(1f));
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BLAZE_SHOOT, 2f, 0.4f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.FIRECHARGE_USE, 2f, 0.5f);
                        })
        );
    }

    /** Llamas que se juntan en la mano mientras se reúne el hechizo. */
    static void gather(Ctx c, double size) {
        Vec3 h = c.hand();
        var l = c.level();
        for (int i = 0; i < 3; i++) {
            double a = l.random.nextDouble() * Math.PI * 2, b = l.random.nextDouble() * Math.PI;
            double r = 1.2 * size;
            Vec3 from = h.add(Math.cos(a) * Math.sin(b) * r, Math.cos(b) * r, Math.sin(a) * Math.sin(b) * r);
            Vec3 v = h.subtract(from).scale(0.12);
            l.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
        l.sendParticles(ParticleTypes.LAVA, h.x, h.y, h.z, 0, 0, 0, 0, 0);
    }

    /** Derrite nieve y hielo en un radio y descongela. */
    static void heatHand(Ctx c, int r) {
        var l = c.level();
        BlockPos center = BlockPos.containing(c.caster().position().add(flatLook(c).scale(r * 0.5)));
        boolean hot = l.dimensionType().ultraWarm();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
            if (p.distSqr(center) > r * r) continue;
            BlockState s = l.getBlockState(p);
            if (s.is(Blocks.SNOW) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.SNOW_BLOCK)) {
                l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                l.sendParticles(ParticleTypes.CLOUD, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 1, .2, .2, .2, 0);
            } else if (s.is(Blocks.ICE) || s.is(Blocks.FROSTED_ICE)) {
                l.setBlockAndUpdate(p, hot ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
        }
        for (LivingEntity e : Fx.allies(c, c.caster().position(), r)) {
            e.setTicksFrozen(0);
            e.removeEffect(ArtsRegistries.FROZEN);
        }
    }
}

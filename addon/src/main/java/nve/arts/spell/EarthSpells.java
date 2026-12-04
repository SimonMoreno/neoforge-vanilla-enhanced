package nve.arts.spell;

import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nve.arts.NveArts;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.law.Shape;
import nve.arts.registry.ArtsRegistries;

import java.util.List;

import static nve.arts.spell.Spells.*;

/**
 * Geomancia: la escuela de la Tierra (nueva). Lo que conjura es materia de verdad, pero inestable:
 * se desmorona al terminar, salvo que se moldee en silencio y con firmeza (forma Concentrada).
 */
final class EarthSpells {
    private EarthSpells() {}

    static final ResourceLocation EARTH = NveArts.id("earth");

    static List<ArtsSpell.Builder> all() {
        return List.of(
                ArtsSpell.builder("rock_bullet", EARTH, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.EARTH)
                        .levels(10).mana(8, 2).power(7, 1).cooldown(1)
                        .sounds(null, () -> SoundEvents.STONE_HIT)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.6f), text("shapeable")))
                        .onCast(c -> bolt(c, ElementBolt.Kind.ROCK, c.dmg(0.6f), 0.7f)),

                // Principiante: un muro de tierra. Moldeado firme en silencio, queda para siempre.
                ArtsSpell.builder("earth_wall", EARTH, SpellRarity.COMMON, CastType.INSTANT).element(ArtsSpell.Element.EARTH)
                        .levels(8).mana(20, 4).power(1, 0).cooldown(6)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.TOUCH_GROUND_ANIMATION)
                        .info((s, l, c) -> List.of(text("wall_size", 5, Math.min(4, 2 + l / 3)), duration((20 + 5 * l) * 20), text("conjured")))
                        .onCast(c -> wall(c, ArtsRegistries.CONJURED_EARTH.get().defaultBlockState(), 3)),

                ArtsSpell.builder("sand_cloud", EARTH, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.EARTH)
                        .levels(6).mana(18, 4).power(3, 1).cooldown(8)
                        .sounds(null, () -> SoundEvents.SAND_PLACE)
                        .info((s, l, c) -> List.of(radius(2.5), text("sand_cloud")))
                        .onCast(c -> bolt(c, ElementBolt.Kind.SAND, c.dmg(0.4f), 0.8f)),

                // Intermedio: el cañón de piedra. Concentrado (dureza, giro y velocidad al máximo) atraviesa auras y armaduras.
                ArtsSpell.builder("stone_cannon", EARTH, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.EARTH)
                        .levels(10).mana(15, 3).power(12, 2).cooldown(2.5)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), text("stone_cannon")))
                        .onCast(c -> {
                            ElementBolt b = bolt(c, ElementBolt.Kind.CANNON, c.dmg(1f), 0.9f);
                            if (c.shape() == Shape.CONCENTRATED) b.setPierceLevel(2);
                            if (c.shape() == Shape.EXPANDED) b.knock(1.2f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.BREEZE_SHOOT, 1f, 0.5f);
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.STONE_BREAK, 0.8f, 1.4f);
                        }),

                // Intermedio: lanza de tierra bajo el blanco; mirando abajo, una atalaya bajo tus pies.
                ArtsSpell.builder("earth_lance", EARTH, SpellRarity.UNCOMMON, CastType.INSTANT).element(ArtsSpell.Element.EARTH)
                        .levels(8).mana(20, 4).power(9, 2).cooldown(4)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.TOUCH_GROUND_ANIMATION)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.9f), text("earth_lance")))
                        .onCast(c -> {
                            if (c.aimed(20) == null && (c.caster().getXRot() > 60 || c.caster().isShiftKeyDown())) {
                                WaterSpells.pillar(c, ArtsRegistries.CONJURED_EARTH.get().defaultBlockState(), 0.9f, false);
                            } else {
                                spikes(c, c.aimed(20) != null ? c.aimed(20).position() : c.ground(c.aimPoint(20)), 0.6, 1, c.dmg(0.9f), 80);
                            }
                        }),

                // Intermedio: una roca enorme cae del cielo sobre el blanco.
                ArtsSpell.builder("earth_pillar", EARTH, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.EARTH)
                        .levels(8).cast(15).mana(25, 5).power(12, 2).cooldown(8)
                        .info((s, l, c) -> List.of(damage(s, l, c, 1f), distance(24)))
                        .onCast(c -> {
                            Vec3 at = c.aimPoint(24).add(0, 7, 0);
                            ElementBolt.shoot(c, ElementBolt.Kind.BOULDER, c.dmg(1f), 2f * c.shape().size, at, new Vec3(0, -1, 0));
                            Fx.burst(c.level(), new BlockParticleOption(ParticleTypes.BLOCK, ArtsRegistries.CONJURED_STONE.get().defaultBlockState()), at, 30, 0.8, 0.1);
                        }),

                // Intermedio (mixta agua + tierra): el pantano que dio nombre a más de un mago.
                ArtsSpell.builder("quagmire", EARTH, SpellRarity.UNCOMMON, CastType.LONG).element(ArtsSpell.Element.EARTH).mixed("ice")
                        .levels(8).cast(15).mana(30, 5).power(1, 0).cooldown(14)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(radius(3 + 0.5 * l), duration(200 + 20 * l), text("quagmire"), text("mixed", Component.translatable("nve.school.ice"))))
                        .onCast(c -> {
                            Vec3 at = c.ground(c.aimPoint(24));
                            field(c, ArtsField.Kind.QUAGMIRE, at, 3 + 0.5f * c.lvl(), 200 + 20 * c.lvl(), 0);
                            Fx.sound(c.level(), at, SoundEvents.MUD_PLACE, 1.5f, 0.6f);
                        }),

                // Avanzado: una fortaleza de piedra alrededor del mago. Recitada se sostiene un rato;
                // moldeada en silencio con forma de iglú, se sostiene sola.
                ArtsSpell.builder("earth_fortress", EARTH, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.EARTH)
                        .levels(5).cast(30).mana(60, 10).power(1, 0).cooldown(60)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(radius(3 + l / 3), duration((60 + 20 * l) * 20), text("fortress")))
                        .onCast(EarthSpells::fortress),

                ArtsSpell.builder("earth_hedgehog", EARTH, SpellRarity.RARE, CastType.LONG).element(ArtsSpell.Element.EARTH)
                        .levels(6).cast(20).mana(45, 8).power(10, 2).cooldown(15)
                        .anim(SpellAnimations.TOUCH_GROUND_ANIMATION, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.9f), radius(4 + 0.5 * l)))
                        .onCast(c -> spikes(c, c.ground(c.aimPoint(24)), 4 + 0.5 * c.lvl(), 14 + 2 * c.lvl(), c.dmg(0.9f), 100)),

                // Santo: tormenta de arena sobre una región entera.
                ArtsSpell.builder("sandstorm", EARTH, SpellRarity.EPIC, CastType.LONG).element(ArtsSpell.Element.EARTH).uninterruptible()
                        .levels(5).cast(60).mana(110, 15).power(6, 2).cooldown(60)
                        .anim(SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD, SpellAnimations.ANIMATION_LONG_CAST_FINISH)
                        .info((s, l, c) -> List.of(damage(s, l, c, 0.4f), text("per_pulse"), radius(12 + 2 * l), duration(300)))
                        .onCast(c -> {
                            field(c, ArtsField.Kind.SANDSTORM, c.caster().position(), 12 + 2 * c.lvl(), 300, c.dmg(0.4f));
                            Fx.sound(c.level(), c.caster().position(), SoundEvents.SAND_BREAK, 3f, 0.4f);
                        })
        );
    }

    /** Muro perpendicular a la mirada, alineado a la grilla, que se levanta fila por fila. */
    static void wall(Ctx c, BlockState material, double dist) {
        Direction facing = c.caster().getDirection();
        Direction side = facing.getClockWise();
        int half = 2 + (c.shape() == Shape.EXPANDED ? 1 : 0);
        int height = Math.min(4, 2 + c.lvl() / 3);
        int life = (20 + 5 * c.lvl()) * 20;
        boolean stable = c.silent() && c.shape() == Shape.CONCENTRATED;
        BlockPos base = BlockPos.containing(c.ground(c.caster().position().add(Vec3.atLowerCornerOf(facing.getNormal()).scale(dist))));
        for (int y = 0; y < height; y++) {
            int row = y;
            Later.run(y * 2, () -> {
                for (int i = -half; i <= half; i++) {
                    BlockPos p = base.relative(side, i).above(row);
                    if (Fx.place(c, p, material, stable ? 0 : life + row))
                        c.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, material), p.getX() + .5, p.getY() + .2, p.getZ() + .5, 6, .3, .1, .3, .05);
                }
                Fx.sound(c.level(), Vec3.atCenterOf(base), material.getSoundType().getPlaceSound(), 1.2f, 0.7f + row * 0.1f);
            });
        }
        if (stable && c.player() != null)
            c.player().displayClientMessage(Component.translatable("nve_arts.msg.stable").withStyle(ChatFormatting.GOLD), true);
    }

    /** Púas de tierra que brotan y lanzan a los enemigos. */
    static void spikes(Ctx c, Vec3 center, double r, int count, float dmg, int life) {
        BlockState spike = ArtsRegistries.EARTH_SPIKE.get().defaultBlockState();
        var rnd = c.level().random;
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, rr = count == 1 ? 0 : Math.sqrt(rnd.nextDouble()) * r * c.shape().area;
            Vec3 q = c.ground(center.add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
            BlockPos p = BlockPos.containing(q);
            int h = 1 + rnd.nextInt(2);
            for (int k = 0; k < h; k++) {
                int kk = k;
                Later.run(1 + k + i % 4, () -> Fx.place(c, p.above(kk), spike, life));
            }
            c.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, spike), q.x, q.y + .3, q.z, 8, .3, .2, .3, .1);
        }
        for (LivingEntity e : Fx.hostiles(c, center, r * c.shape().area + 1)) {
            Fx.hurt(c, e, dmg);
            Fx.push(e, new Vec3(0, 1, 0), 0.8);
        }
        Fx.sound(c.level(), center, SoundEvents.POINTED_DRIPSTONE_PLACE, 1.5f, 0.6f);
        Fx.sound(c.level(), center, SoundEvents.ROOTED_DIRT_BREAK, 1.5f, 0.5f);
    }

    /** Cúpula de piedra con una puerta hacia donde mira el mago. */
    static void fortress(Ctx c) {
        int r = 3 + c.lvl() / 3 + (c.shape() == Shape.EXPANDED ? 1 : 0);
        int life = (60 + 20 * c.lvl()) * 20;
        boolean stable = c.silent();
        BlockState stone = ArtsRegistries.CONJURED_STONE.get().defaultBlockState();
        BlockPos center = c.caster().blockPosition();
        Direction door = c.caster().getDirection();
        for (int y = 0; y <= r; y++) {
            int row = y;
            Later.run(y * 3, () -> {
                for (int x = -r; x <= r; x++)
                    for (int z = -r; z <= r; z++) {
                        double d = Math.sqrt(x * x + row * row + z * z);
                        if (d < r - 0.5 || d > r + 0.5) continue;
                        BlockPos p = center.offset(x, row, z);
                        // Puerta de 1x2 en la pared hacia donde miraba.
                        if (row < 2) {
                            int along = x * door.getStepX() + z * door.getStepZ();
                            int across = x * door.getClockWise().getStepX() + z * door.getClockWise().getStepZ();
                            if (along > 0 && across == 0) continue;
                        }
                        Fx.place(c, p, stone, stable ? 0 : life + row * 3);
                    }
                Fx.sound(c.level(), Vec3.atCenterOf(center), SoundEvents.TUFF_PLACE, 1.4f, 0.6f + row * 0.08f);
            });
        }
        if (c.player() != null)
            c.player().displayClientMessage(Component.translatable(stable ? "nve_arts.msg.fortress_stable" : "nve_arts.msg.fortress_temp").withStyle(ChatFormatting.GOLD), true);
    }
}

package nve.arts.effect;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class ArtsEffect extends MobEffect {
    public enum Kind { SOAKED, MIRED, FROZEN, BOUND, PARALYZED, DISTURBED, MAGIC_SHIELD }

    private final Kind kind;

    public ArtsEffect(MobEffectCategory category, int color, Kind kind) {
        super(category, color);
        this.kind = kind;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity e, int amp) {
        var level = e.level();
        var r = e.getRandom();
        double x = e.getX(), y = e.getY(), z = e.getZ(), w = e.getBbWidth(), h = e.getBbHeight();
        switch (kind) {
            case SOAKED -> {
                if (e.isOnFire()) e.clearFire();
                if (level.isClientSide && r.nextInt(3) == 0)
                    level.addParticle(ParticleTypes.DRIPPING_WATER, x + (r.nextDouble() - .5) * w, y + r.nextDouble() * h, z + (r.nextDouble() - .5) * w, 0, 0, 0);
            }
            case MIRED -> {
                Vec3 m = e.getDeltaMovement();
                if (m.y > 0 && e.onGround()) e.setDeltaMovement(m.x, 0, m.z);
                if (level.isClientSide && r.nextInt(2) == 0)
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), x + (r.nextDouble() - .5) * w, y + .1, z + (r.nextDouble() - .5) * w, 0, .1, 0);
            }
            case FROZEN -> {
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 20));
                Vec3 m = e.getDeltaMovement();
                e.setDeltaMovement(0, Math.min(m.y, 0), 0);
                if (level.isClientSide && r.nextInt(3) == 0)
                    level.addParticle(ParticleTypes.SNOWFLAKE, x + (r.nextDouble() - .5) * w, y + r.nextDouble() * h, z + (r.nextDouble() - .5) * w, 0, 0, 0);
            }
            case BOUND -> {
                Vec3 m = e.getDeltaMovement();
                e.setDeltaMovement(m.x * 0.2, Math.min(m.y, 0.05), m.z * 0.2);
                if (level.isClientSide) {
                    double a = (e.tickCount * 0.6) % (Math.PI * 2);
                    for (int i = 0; i < 2; i++) {
                        double aa = a + i * Math.PI;
                        level.addParticle(ParticleTypes.CLOUD, x + Math.cos(aa) * w, y + (e.tickCount % 20) / 20.0 * h, z + Math.sin(aa) * w, 0, 0, 0);
                    }
                }
            }
            case PARALYZED -> {
                if (level.isClientSide && r.nextInt(2) == 0)
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + (r.nextDouble() - .5) * w, y + r.nextDouble() * h, z + (r.nextDouble() - .5) * w, 0, 0, 0);
            }
            case DISTURBED -> {
                if (!level.isClientSide) {
                    if (e instanceof AbstractSpellCastingMob mob && mob.isCasting()) mob.cancelCast();
                    if (e instanceof ServerPlayer sp && MagicData.getPlayerMagicData(sp).isCasting()) Utils.serverSideCancelCast(sp);
                } else if (r.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.WITCH, x + (r.nextDouble() - .5) * w, y + h * .6 + r.nextDouble() * .5, z + (r.nextDouble() - .5) * w, 0, 0, 0);
                }
            }
            case MAGIC_SHIELD -> {
                if (level.isClientSide && r.nextInt(6) == 0)
                    level.addParticle(ParticleTypes.END_ROD, x + (r.nextDouble() - .5) * w * 1.6, y + r.nextDouble() * h, z + (r.nextDouble() - .5) * w * 1.6, 0, 0.01, 0);
            }
        }
        return true;
    }
}

package nve.arts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Materia conjurada. Ley de la conjuración: lo que el maná crea es inestable y vuelve al maná cuando se termina
 * el tiempo que el mago lo sostuvo. Solo una forma moldeada en silencio y con firmeza (STABLE) se sostiene sola.
 * No suelta nada al romperse: no se puede minar maná.
 */
public class ConjuredBlock extends Block {
    public static final BooleanProperty STABLE = BooleanProperty.create("stable");
    private final boolean hot;

    public ConjuredBlock(Properties p) {
        this(p, false);
    }

    public ConjuredBlock(Properties p, boolean hot) {
        super(p);
        this.hot = hot;
        registerDefaultState(stateDefinition.any().setValue(STABLE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STABLE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STABLE)) return;
        crumble(level, pos, state);
    }

    public static void crumble(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 12, .3, .3, .3, .05);
        if (level.random.nextInt(3) == 0)
            level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, .5f, .8f);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (hot && !entity.isSteppingCarefully() && entity instanceof LivingEntity && !entity.fireImmune()) {
            entity.hurt(level.damageSources().hotFloor(), 1.0F);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (hot && r.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.LAVA, pos.getX() + r.nextDouble(), pos.getY() + 1.0, pos.getZ() + r.nextDouble(), 0, 0, 0);
        }
        if (!hot && !state.getValue(STABLE) && r.nextInt(40) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + r.nextDouble(), pos.getY() + 1.0, pos.getZ() + r.nextDouble(), 0, 0, 0);
        }
        if (hot && r.nextInt(30) == 0) {
            level.playLocalSound(pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, .3f, 1f, false);
        }
    }
}

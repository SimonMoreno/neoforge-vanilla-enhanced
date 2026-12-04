package nve.arts.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nve.arts.registry.ArtsRegistries;

import java.util.UUID;

/**
 * Espíritu farol (convocación por círculo): un espíritu de maná que orbita al lanzador y da luz.
 * La luz es un bloque de luz invisible que lo sigue; se borra al desvanecerse.
 */
public class LampSpirit extends Entity {
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(LampSpirit.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private int life = 6000;
    private BlockPos lit;

    public LampSpirit(EntityType<? extends LampSpirit> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void summon(ServerLevel level, LivingEntity owner, int count, int lifeTicks) {
        // Un mago sostiene a la vez solo los espíritus de su último círculo.
        for (LampSpirit old : level.getEntitiesOfClass(LampSpirit.class, owner.getBoundingBox().inflate(64), s -> owner.getUUID().equals(s.ownerId))) old.discard();
        for (int i = 0; i < count; i++) {
            LampSpirit s = new LampSpirit(ArtsRegistries.LAMP_SPIRIT.get(), level);
            s.ownerId = owner.getUUID();
            s.life = lifeTicks;
            s.entityData.set(INDEX, i * 1000 + count);
            s.moveTo(owner.getX(), owner.getEyeY() + 0.5, owner.getZ());
            level.addFreshEntity(s);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(INDEX, 1);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        int packed = entityData.get(INDEX);
        int idx = packed / 1000, count = Math.max(1, packed % 1000);
        if (level().isClientSide) {
            if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), (random.nextDouble() - .5) * .02, -0.01, (random.nextDouble() - .5) * .02);
            if (random.nextInt(9) == 0) level().addParticle(ParticleTypes.GLOW, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        Entity owner = ownerId == null ? null : sl.getEntity(ownerId);
        if (owner == null || !owner.isAlive() || owner.level() != level() || owner.distanceToSqr(this) > 48 * 48 || --life <= 0) {
            discard();
            return;
        }
        double a = tickCount * 0.05 + idx * (Math.PI * 2 / count);
        Vec3 want = owner.position().add(Math.cos(a) * 1.6, owner.getBbHeight() + 0.4 + Math.sin(tickCount * 0.1 + idx) * 0.25, Math.sin(a) * 1.6);
        Vec3 now = position();
        setPos(now.add(want.subtract(now).scale(0.25)));
        BlockPos here = blockPosition();
        if (!here.equals(lit)) {
            clearLight();
            BlockState s = sl.getBlockState(here);
            if (s.isAir()) {
                sl.setBlock(here, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 3);
                lit = here.immutable();
            }
        }
    }

    private void clearLight() {
        if (lit != null && level().getBlockState(lit).is(Blocks.LIGHT)) level().setBlock(lit, Blocks.AIR.defaultBlockState(), 3);
        lit = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) clearLight();
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

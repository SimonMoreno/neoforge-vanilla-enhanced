package nve.arts.law;

import io.redspace.ironsspellbooks.api.events.ChangeManaEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nve.arts.NveArts;
import nve.arts.registry.ArtsRegistries;
import nve.arts.spell.ArtsSpell;
import nve.arts.spell.Fx;
import nve.arts.spell.Spells;
import org.joml.Vector3f;

import java.util.List;

/**
 * Las leyes de la magia. Todo lo que no depende de un hechizo en particular sino de cómo funciona el maná:
 * 1. Encantamiento y silencio (y el círculo que deja ver quién recita).
 * 2. El recipiente: el maná máximo crece al vaciarlo, sobre todo de joven.
 * 3. Magia mixta: los elementos reaccionan entre sí (agua + frío, agua + rayo, agua + fuego, agua + tierra, viento + fuego).
 * 4. Perturbación: un mago perturbado no puede dar forma a ningún hechizo.
 * 5. El escudo mágico aísla de la magia, del fuego y del frío.
 */
public final class Laws {
    private Laws() {}

    private static final net.minecraft.resources.ResourceLocation SILENT = NveArts.id("silent");
    private static final net.minecraft.resources.ResourceLocation VESSEL = NveArts.id("vessel");
    /** Tope del maná que se puede ganar ensanchando el recipiente. */
    public static final float VESSEL_CAP = 300f;

    private static boolean mastery(CastSource s) {
        return s == CastSource.SPELLBOOK || s == CastSource.SWORD;
    }

    // ------------------------------------------------------------------ 1. encantamiento y silencio

    @SubscribeEvent
    public static void preCast(SpellPreCastEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || !(p instanceof ServerPlayer sp)) return;
        if (sp.hasEffect(ArtsRegistries.DISTURBED)) {
            e.setCanceled(true);
            sp.displayClientMessage(Component.translatable("nve_arts.msg.disturbed").withStyle(ChatFormatting.DARK_PURPLE), true);
            return;
        }
        AbstractSpell spell = SpellRegistry.getSpell(e.getSpellId());
        SchoolType school = e.getSchoolType();
        if (spell instanceof ArtsSpell as && as.secondSchool != null && mastery(e.getCastSource()) && Knowledge.rank(sp, as.secondSchool) < 1) {
            e.setCanceled(true);
            sp.displayClientMessage(Component.translatable("nve_arts.msg.mixed_needs", spell.getDisplayName(sp),
                    Component.translatable("nve.school." + as.secondSchool)).withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean silent = Knowledge.silent(sp, school);
        AttributeInstance cast = sp.getAttribute(AttributeRegistry.CAST_TIME_REDUCTION);
        if (cast != null) {
            cast.removeModifier(SILENT);
            if (silent) cast.addTransientModifier(new AttributeModifier(SILENT, 0.35, AttributeModifier.Operation.ADD_VALUE));
        }
        if (!silent) chant(sp, spell, school);
    }

    /** El encantamiento se oye: el lanzador lo ve en su barra y los que están cerca también. */
    private static void chant(ServerPlayer sp, AbstractSpell spell, SchoolType school) {
        CompoundTag t = Knowledge.arts(sp);
        long now = sp.level().getGameTime();
        if (now - t.getLong("chant_t") < 30) return;
        t.putLong("chant_t", now);
        String key = spell instanceof ArtsSpell ? "spell." + NveArts.MODID + "." + spell.getSpellResource().getPath() + ".chant"
                : "nve_arts.chant." + school.getId().getPath();
        Style style = school.getDisplayName().getStyle().withItalic(true);
        Component words = Component.translatable(key).withStyle(style);
        sp.displayClientMessage(Component.translatable("nve_arts.msg.chant_self", words), true);
        for (ServerPlayer other : ((ServerLevel) sp.level()).players()) {
            if (other != sp && other.distanceToSqr(sp) < 16 * 16)
                other.displayClientMessage(Component.translatable("nve_arts.msg.chant_other", sp.getDisplayName(), words), true);
        }
    }

    @SubscribeEvent
    public static void onCast(SpellOnCastEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide) return;
        AbstractSpell spell = SpellRegistry.getSpell(e.getSpellId());
        if (spell instanceof ArtsSpell && Knowledge.silent(p, e.getSchoolType()) && Shape.chosen(p) != Shape.NORMAL && e.getCastSource().consumesMana()) {
            e.setManaCost(Math.round(e.getManaCost() * 1.25f));
        }
    }

    /** Círculo de lanzamiento: el que recita dibuja un círculo con el color de su escuela; el silencioso apenas brilla. */
    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 3 != 0) return;
        MagicData md = MagicData.getPlayerMagicData(sp);
        if (!md.isCasting() || md.getCastType() == CastType.INSTANT || md.getCastingSpell() == null) return;
        AbstractSpell spell = md.getCastingSpell().getSpell();
        SchoolType school = spell.getSchoolType();
        ServerLevel sl = sp.serverLevel();
        Vector3f col = school.getTargetingColor();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(Math.min(1, col.x), Math.min(1, col.y), Math.min(1, col.z)), 1.0f);
        Vec3 base = sp.position().add(0, 0.05, 0);
        if (Knowledge.silent(sp, school)) {
            Vec3 hand = sp.getEyePosition().add(sp.getLookAngle().scale(0.7)).subtract(0, 0.3, 0);
            sl.sendParticles(dust, hand.x, hand.y, hand.z, 2, 0.12, 0.12, 0.12, 0);
            return;
        }
        double spin = sp.tickCount * 0.08;
        for (int i = 0; i < 16; i++) {
            double a = spin + Math.PI * 2 * i / 16;
            sl.sendParticles(dust, base.x + Math.cos(a) * 1.4, base.y, base.z + Math.sin(a) * 1.4, 1, 0, 0, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = -spin * 1.5 + Math.PI * 2 * i / 6;
            sl.sendParticles(dust, base.x + Math.cos(a) * 0.8, base.y, base.z + Math.sin(a) * 0.8, 1, 0, 0, 0, 0);
            double b = a + Math.PI / 3;
            Vec3 m = base.add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4).add(base.add(Math.cos(b) * 1.4, 0, Math.sin(b) * 1.4)).scale(0.5);
            sl.sendParticles(dust, m.x, m.y, m.z, 1, 0, 0, 0, 0);
        }
        sl.sendParticles(ParticleTypes.ENCHANT, base.x, base.y + 0.3, base.z, 3, 0.8, 0.1, 0.8, 0.4);
    }

    // ------------------------------------------------------------------ 2. el recipiente (maná máximo)

    @SubscribeEvent
    public static void manaChanged(ChangeManaEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        float max = (float) sp.getAttributeValue(AttributeRegistry.MAX_MANA);
        if (max <= 0) return;
        CompoundTag t = Knowledge.arts(sp);
        float now = e.getNewMana();
        if (now >= max * 0.9f) {
            if (!t.getBoolean("armed")) t.putBoolean("armed", true);
            return;
        }
        if (now < e.getOldMana() && now <= max * 0.1f && t.getBoolean("armed")) {
            t.putBoolean("armed", false);
            float bonus = t.getFloat("vessel");
            int hours = sp.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 72000;
            double youth = Math.max(0.25, 1 - hours / 30.0);
            double room = Math.max(0, 1 - bonus / VESSEL_CAP);
            int gain = (int) Math.round(6 * youth * room);
            if (gain < 1 && room > 0.02) gain = 1;
            if (gain <= 0) return;
            bonus = Math.min(VESSEL_CAP, bonus + gain);
            t.putFloat("vessel", bonus);
            applyVessel(sp);
            sp.displayClientMessage(Component.translatable(youth > 0.6 ? "nve_arts.msg.vessel_young" : "nve_arts.msg.vessel", gain, (int) bonus)
                    .withStyle(ChatFormatting.AQUA), false);
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.7f);
        }
    }

    public static void applyVessel(Player p) {
        AttributeInstance inst = p.getAttribute(AttributeRegistry.MAX_MANA);
        if (inst == null) return;
        float bonus = Knowledge.arts(p).getFloat("vessel");
        inst.removeModifier(VESSEL);
        if (bonus > 0) inst.addPermanentModifier(new AttributeModifier(VESSEL, bonus, AttributeModifier.Operation.ADD_VALUE));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        applyVessel(e.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        applyVessel(e.getEntity());
    }

    // ------------------------------------------------------------------ 3. magia mixta y 5. escudo mágico

    private static boolean reacting = false;

    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent e) {
        LivingEntity t = e.getEntity();
        if (!(t.level() instanceof ServerLevel sl)) return;
        DamageSource src = e.getSource();
        float amount = e.getAmount();
        if (t.hasEffect(ArtsRegistries.MAGIC_SHIELD)) {
            if (src instanceof SpellDamageSource || src.is(Tags.DamageTypes.IS_MAGIC)) amount *= 0.6f;
            else if (src.is(DamageTypeTags.IS_FIRE) || src.is(DamageTypeTags.IS_FREEZING)) amount *= 0.5f;
        }
        if (src instanceof SpellDamageSource sds && !reacting) {
            amount = react(sl, t, sds, amount);
        }
        e.setAmount(amount);
    }

    private static float react(ServerLevel sl, LivingEntity t, SpellDamageSource src, float amount) {
        AbstractSpell spell = src.spell();
        if (spell == null) return amount;
        SchoolType school = spell.getSchoolType();
        LivingEntity attacker = src.getEntity() instanceof LivingEntity le ? le : null;
        boolean soaked = t.hasEffect(ArtsRegistries.SOAKED);
        Vec3 at = t.getBoundingBox().getCenter();
        if (school == SchoolRegistry.ICE.get() && !Spells.isWater(spell)) {
            // Agua + frío: lo empapado se congela hasta el centro (Nova de Escarcha).
            if (soaked || t.isInWater()) {
                t.removeEffect(ArtsRegistries.SOAKED);
                Fx.effect(t, ArtsRegistries.FROZEN, 50, 0, attacker);
                sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 25, .4, .5, .4, .1);
                Fx.sound(sl, at, SoundEvents.GLASS_BREAK, 1f, 0.7f);
                return amount * 1.4f;
            }
        } else if (school == SchoolRegistry.LIGHTNING.get()) {
            // Agua + rayo: el agua conduce. Salta a los demás empapados.
            if (soaked || t.isInWaterOrRain()) {
                if (attacker != null) {
                    reacting = true;
                    try {
                        List<LivingEntity> chain = sl.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(6),
                                o -> o != t && o.hasEffect(ArtsRegistries.SOAKED) && Fx.hostile(attacker, o));
                        for (LivingEntity o : chain) {
                            Fx.line(sl, ParticleTypes.ELECTRIC_SPARK, at, o.getBoundingBox().getCenter(), 0.4, 0.05);
                            DamageSources.applyDamage(o, amount * 0.5f, src);
                        }
                    } finally {
                        reacting = false;
                    }
                }
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 20, .4, .5, .4, .2);
                return amount * 1.5f;
            }
        } else if (school == SchoolRegistry.FIRE.get()) {
            if (soaked) {
                // Agua + fuego: vapor. El fuego se apaga a medias y el vapor ciega a los que están cerca.
                t.removeEffect(ArtsRegistries.SOAKED);
                sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 40, 1.2, .8, 1.2, .02);
                Fx.sound(sl, at, SoundEvents.FIRE_EXTINGUISH, 1f, 0.8f);
                for (LivingEntity o : sl.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(2.5), o -> o != attacker))
                    Fx.effect(o, MobEffects.BLINDNESS, 30, 0, attacker);
                return amount * 0.5f;
            }
            if (t.hasEffect(ArtsRegistries.FROZEN)) {
                // Choque térmico: lo congelado se quiebra.
                t.removeEffect(ArtsRegistries.FROZEN);
                sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 20, .4, .5, .4, .2);
                return amount * 1.25f;
            }
        } else if (school == ArtsRegistries.EARTH.get()) {
            if (soaked) {
                // Agua + tierra: barro.
                Fx.effect(t, ArtsRegistries.MIRED, 60, 0, attacker);
                return amount * 1.2f;
            }
        } else if (school == ArtsRegistries.WIND.get()) {
            if (t.isOnFire() && attacker != null) {
                // Viento + fuego: el viento aviva y esparce las llamas (Ráfaga Ardiente).
                for (LivingEntity o : Fx.hostiles(sl, attacker, t.position(), 3)) o.igniteForTicks(80);
                sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 30, 1.5, .5, 1.5, .05);
                return amount * 1.2f;
            }
            if (soaked) {
                // Viento + agua: viento helado (Bora).
                io.redspace.ironsspellbooks.api.util.Utils.addFreezeTicks(t, 100);
                Fx.effect(t, MobEffects.MOVEMENT_SLOWDOWN, 60, 1, attacker);
            }
        }
        return amount;
    }
}

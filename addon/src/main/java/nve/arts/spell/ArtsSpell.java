package nve.arts.spell;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nve.arts.NveArts;
import nve.arts.law.Knowledge;
import nve.arts.law.Shape;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Hechizo de las Seis Escuelas. Cada uno se define con un Builder en {@link Spells}: escuela, rango (rareza mínima),
 * costo, poder y lo que hace al lanzarse. La forma (moldeo) y el silencio se resuelven acá para todos.
 */
public class ArtsSpell extends AbstractSpell {
    public enum Element { FIRE, WATER, ICE, WIND, EARTH, LIGHTNING, LIGHT, MANA }

    private final ResourceLocation id;
    private final DefaultConfig config;
    private final CastType castType;
    private final Consumer<Ctx> onCast;
    private final Consumer<Ctx> onTick;
    private final Info info;
    private final AnimationHolder startAnim, finishAnim;
    private final Supplier<SoundEvent> startSound, finishSound;
    public final Element element;
    /** Magia mixta: segunda escuela que hay que conocer (Intermedio) para lanzarla con dominio. */
    public final String secondSchool;
    public final boolean interruptible;
    public final float aiRange;

    private ArtsSpell(Builder b) {
        this.id = NveArts.id(b.name);
        this.config = new DefaultConfig().setMinRarity(b.rarity).setSchoolResource(b.school).setMaxLevel(b.maxLevel).setCooldownSeconds(b.cooldown).build();
        this.castType = b.castType;
        this.castTime = b.castTime;
        this.baseManaCost = b.mana;
        this.manaCostPerLevel = b.manaPerLevel;
        this.baseSpellPower = b.power;
        this.spellPowerPerLevel = b.powerPerLevel;
        this.onCast = b.onCast;
        this.onTick = b.onTick;
        this.info = b.info;
        this.startAnim = b.startAnim;
        this.finishAnim = b.finishAnim;
        this.startSound = b.startSound;
        this.finishSound = b.finishSound;
        this.element = b.element;
        this.secondSchool = b.secondSchool;
        this.interruptible = b.interruptible;
        this.aiRange = b.aiRange;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return id;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return castType;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info == null ? List.of() : info.apply(this, spellLevel, caster);
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return startSound == null ? Optional.empty() : Optional.ofNullable(startSound.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return finishSound == null ? Optional.empty() : Optional.ofNullable(finishSound.get());
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return startAnim != null ? startAnim : super.getCastStartAnimation();
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return finishAnim != null ? finishAnim : super.getCastFinishAnimation();
    }

    @Override
    public boolean canBeInterrupted(Player player) {
        return interruptible;
    }

    @Override
    public boolean shouldAIStopCasting(int spellLevel, Mob mob, LivingEntity target) {
        return aiRange > 0 && mob.distanceToSqr(target) > aiRange * aiRange * 1.4;
    }

    public Ctx context(ServerLevel level, int lvl, LivingEntity caster, CastSource source) {
        boolean silent = Knowledge.silent(caster, getSchoolType());
        Shape shape = silent && caster instanceof Player p ? Shape.chosen(p) : Shape.NORMAL;
        return new Ctx(level, caster, lvl, this, shape, silent, source);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData data) {
        if (level instanceof ServerLevel sl && onCast != null) {
            try {
                onCast.accept(context(sl, spellLevel, entity, castSource));
            } catch (Exception ex) {
                NveArts.LOG.error("Spell {} failed", id, ex);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, data);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData data) {
        super.onServerCastTick(level, spellLevel, entity, data);
        if (onTick != null && level instanceof ServerLevel sl) {
            try {
                onTick.accept(context(sl, spellLevel, entity, data == null ? CastSource.NONE : data.getCastSource()));
            } catch (Exception ex) {
                NveArts.LOG.error("Spell tick {} failed", id, ex);
            }
        }
    }

    @FunctionalInterface
    public interface Info {
        List<MutableComponent> apply(ArtsSpell spell, int level, LivingEntity caster);
    }

    public static Builder builder(String name, ResourceLocation school, SpellRarity rarity, CastType type) {
        return new Builder(name, school, rarity, type);
    }

    public static final class Builder {
        final String name;
        final ResourceLocation school;
        final SpellRarity rarity;
        final CastType castType;
        int maxLevel = 5, castTime = 0, mana = 20, manaPerLevel = 4, power = 6, powerPerLevel = 1;
        double cooldown = 2;
        Consumer<Ctx> onCast, onTick;
        Info info;
        AnimationHolder startAnim, finishAnim;
        Supplier<SoundEvent> startSound, finishSound;
        Element element = Element.MANA;
        String secondSchool;
        boolean interruptible = true;
        float aiRange = 0;

        Builder(String name, ResourceLocation school, SpellRarity rarity, CastType type) {
            this.name = name;
            this.school = school;
            this.rarity = rarity;
            this.castType = type;
            if (type == CastType.LONG) {
                startAnim = SpellAnimations.ANIMATION_LONG_CAST;
                finishAnim = SpellAnimations.ANIMATION_LONG_CAST_FINISH;
            } else if (type == CastType.CONTINUOUS) {
                startAnim = SpellAnimations.ANIMATION_CONTINUOUS_CAST;
                finishAnim = AnimationHolder.pass();
            }
        }

        public Builder levels(int max) { this.maxLevel = max; return this; }
        public Builder cast(int ticks) { this.castTime = ticks; return this; }
        public Builder mana(int base, int perLevel) { this.mana = base; this.manaPerLevel = perLevel; return this; }
        public Builder power(int base, int perLevel) { this.power = base; this.powerPerLevel = perLevel; return this; }
        public Builder cooldown(double s) { this.cooldown = s; return this; }
        public Builder element(Element e) { this.element = e; return this; }
        public Builder mixed(String school) { this.secondSchool = school; return this; }
        public Builder uninterruptible() { this.interruptible = false; return this; }
        public Builder ai(float range) { this.aiRange = range; return this; }
        public Builder anim(AnimationHolder start, AnimationHolder finish) { this.startAnim = start; this.finishAnim = finish; return this; }
        public Builder sounds(Supplier<SoundEvent> start, Supplier<SoundEvent> finish) { this.startSound = start; this.finishSound = finish; return this; }
        public Builder info(Info f) { this.info = f; return this; }
        public Builder onCast(Consumer<Ctx> f) { this.onCast = f; return this; }
        public Builder onTick(Consumer<Ctx> f) { this.onTick = f; return this; }

        public ArtsSpell build() {
            return new ArtsSpell(this);
        }

        public String name() { return name; }
    }
}

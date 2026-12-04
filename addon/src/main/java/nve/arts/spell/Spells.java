package nve.arts.spell;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;
import nve.arts.NveArts;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Registro de los hechizos y ayudas compartidas por las escuelas. */
public final class Spells {
    private Spells() {}

    /** Hechizos de la escuela de agua que mojan en vez de enfriar (no congelan lo empapado). */
    private static final Set<String> WATER = Set.of("water_ball", "water_shield", "waterfall", "water_cannon", "water_splash",
            "flood_flush", "squall", "cumulonimbus", "quagmire");

    public static boolean isWater(AbstractSpell s) {
        return s.getSpellResource().getNamespace().equals(NveArts.MODID) && WATER.contains(s.getSpellResource().getPath());
    }

    public static final List<String> IDS = new ArrayList<>();

    public static void registerAll(DeferredRegister<AbstractSpell> reg) {
        List<ArtsSpell.Builder> all = new ArrayList<>();
        all.addAll(FireSpells.all());
        all.addAll(WaterSpells.all());
        all.addAll(WindSpells.all());
        all.addAll(EarthSpells.all());
        all.addAll(LightSpells.all());
        for (ArtsSpell.Builder b : all) {
            IDS.add(b.name());
            reg.register(b.name(), b::build);
        }
    }

    // ---------------- textos de la ficha del hechizo ----------------

    static String n(double v) {
        return Utils.stringTruncation(v, 1);
    }

    static MutableComponent damage(ArtsSpell s, int l, LivingEntity c, float k) {
        return Component.translatable("ui.irons_spellbooks.damage", n(s.getSpellPower(l, c) * k));
    }

    static MutableComponent healing(ArtsSpell s, int l, LivingEntity c, float k) {
        return Component.translatable("ui.irons_spellbooks.healing", n(s.getSpellPower(l, c) * k));
    }

    static MutableComponent radius(double r) {
        return Component.translatable("ui.irons_spellbooks.radius", n(r));
    }

    static MutableComponent distance(double r) {
        return Component.translatable("ui.irons_spellbooks.distance", n(r));
    }

    static MutableComponent duration(int ticks) {
        return Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(ticks, 1));
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable("nve_arts.info." + key, args);
    }

    // ---------------- atajos para lanzar ----------------

    static ElementBolt bolt(Ctx c, ElementBolt.Kind k, float dmg, float scale) {
        return ElementBolt.shoot(c, k, dmg, scale * c.shape().size, c.hand(), c.look());
    }

    static ArtsField field(Ctx c, ArtsField.Kind k, Vec3 at, float radius, int ticks, float dmg) {
        return ArtsField.spawn(c.level(), c.caster(), c.spell().getSpellId(), k, at, radius * c.shape().area, ticks, dmg);
    }

    /** Dirección horizontal de la mirada. */
    static Vec3 flatLook(Ctx c) {
        Vec3 l = c.look();
        Vec3 f = new Vec3(l.x, 0, l.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static boolean isBoss(LivingEntity e) {
        return e.getMaxHealth() > 150;
    }
}

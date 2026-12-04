package nve.arts.law;

import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Puente con Saberes (KubeJS, kubejs/*_scripts/nve_saberes.js): los rangos por escuela viven en
 * PlayerPersisted.nve.r_&lt;escuela&gt; (0 Principiante … 4 Rey). Los datos propios del addon viven en
 * PlayerPersisted.nve_arts y, como todo PlayerPersisted, sobreviven a la muerte.
 */
public final class Knowledge {
    private Knowledge() {}

    public static final int ADVANCED = 2;

    private static CompoundTag persisted(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains("PlayerPersisted")) root.put("PlayerPersisted", new CompoundTag());
        return root.getCompound("PlayerPersisted");
    }

    /** Datos del addon (moldeo, maná ganado, tratado del silencio). */
    public static CompoundTag arts(Player p) {
        CompoundTag pp = persisted(p);
        if (!pp.contains("nve_arts")) pp.put("nve_arts", new CompoundTag());
        return pp.getCompound("nve_arts");
    }

    /** Rango de Saberes en la escuela (por id corto: fire, ice, earth, wind…). */
    public static int rank(Player p, String school) {
        if (p.isCreative()) return 4;
        CompoundTag pp = persisted(p);
        return pp.getCompound("nve").getInt("r_" + school);
    }

    public static String key(SchoolType s) {
        return s.getId().getPath();
    }

    /**
     * Ley del silencio: el lanzamiento sin encantamiento exige comprender la forma del hechizo.
     * Se domina al llegar a Avanzado en la escuela, o desde Intermedio si se estudió el tratado del silencio.
     * Las criaturas mágicas lanzan siempre en silencio (no tienen escuela).
     */
    public static boolean silent(LivingEntity e, SchoolType s) {
        if (!(e instanceof Player p)) return true;
        if (p.isCreative()) return true;
        int r = rank(p, key(s));
        return r >= ADVANCED || (r >= 1 && arts(p).getBoolean("wordless"));
    }
}

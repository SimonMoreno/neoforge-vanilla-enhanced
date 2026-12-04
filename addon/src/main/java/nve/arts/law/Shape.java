package nve.arts.law;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Moldeo (solo en silencio): quien lanza sin palabras decide la forma antes de soltar el hechizo.
 * Concentrado: más rápido, más duro, más penetrante, área menor. Expandido: más grande y amplio, menos daño por blanco.
 * Moldear cuesta: +25 % de maná. Un encantamiento recitado tiene siempre la forma Normal.
 */
public enum Shape {
    NORMAL(1f, 1f, 1f, 1f),
    CONCENTRATED(1.6f, 0.75f, 1.3f, 0.7f),
    EXPANDED(0.8f, 1.7f, 0.85f, 1.6f);

    public final float speed, size, damage, area;

    Shape(float speed, float size, float damage, float area) {
        this.speed = speed;
        this.size = size;
        this.damage = damage;
        this.area = area;
    }

    public Component label() {
        return Component.translatable("nve_arts.shape." + name().toLowerCase());
    }

    public static Shape chosen(Player p) {
        int i = Knowledge.arts(p).getInt("shape");
        return values()[Math.floorMod(i, values().length)];
    }

    public static Shape cycle(Player p) {
        Shape next = values()[(chosen(p).ordinal() + 1) % values().length];
        Knowledge.arts(p).putInt("shape", next.ordinal());
        return next;
    }
}

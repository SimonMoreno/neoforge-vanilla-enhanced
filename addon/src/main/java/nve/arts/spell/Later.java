package nve.arts.spell;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import nve.arts.NveArts;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tareas diferidas unos ticks (muros que se levantan, pilares que crecen, rayos que caen). */
public final class Later {
    private Later() {}

    private record Task(long at, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    public static void run(int delayTicks, Runnable r) {
        if (delayTicks <= 0) {
            r.run();
            return;
        }
        TASKS.add(new Task(now + delayTicks, r));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        now++;
        if (TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.at() <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Exception ex) {
                NveArts.LOG.error("Delayed spell task failed", ex);
            }
        }
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent e) {
        TASKS.clear();
    }
}

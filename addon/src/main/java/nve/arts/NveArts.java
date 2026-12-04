package nve.arts;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import nve.arts.law.Laws;
import nve.arts.net.ShapePayload;
import nve.arts.registry.ArtsRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NVE Arts: las Seis Escuelas.
 * Hechizos de ataque (fuego, agua, viento, tierra), curación, barrera y convocación al estilo de Mushoku Tensei,
 * sobre Iron's Spells 'n Spellbooks, con leyes explícitas: encantamiento contra lanzamiento silencioso, moldeo,
 * crecimiento del maná por agotamiento, magia mixta y perturbación. Ver docs/ARTES.md del modpack.
 */
@Mod(NveArts.MODID)
public class NveArts {
    public static final String MODID = "nve_arts";
    public static final Logger LOG = LoggerFactory.getLogger(MODID);

    public NveArts(IEventBus modBus, ModContainer container) {
        ArtsRegistries.register(modBus);
        modBus.addListener(ShapePayload::register);
        NeoForge.EVENT_BUS.register(Laws.class);
        NeoForge.EVENT_BUS.register(nve.arts.spell.Later.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}

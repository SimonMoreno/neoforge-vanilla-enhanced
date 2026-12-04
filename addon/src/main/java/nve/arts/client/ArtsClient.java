package nve.arts.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import nve.arts.NveArts;
import nve.arts.net.ShapePayload;
import nve.arts.registry.ArtsRegistries;
import org.lwjgl.glfw.GLFW;

public final class ArtsClient {
    private ArtsClient() {}

    public static final KeyMapping SHAPE = new KeyMapping("key.nve_arts.shape", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_MINUS, "key.categories.nve_arts");

    @EventBusSubscriber(modid = NveArts.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(ArtsRegistries.ELEMENT_BOLT.get(), ElementBoltRenderer::new);
            e.registerEntityRenderer(ArtsRegistries.FIELD.get(), FieldRenderer::new);
            e.registerEntityRenderer(ArtsRegistries.LAMP_SPIRIT.get(), LampSpiritRenderer::new);
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(SHAPE);
        }
    }

    @EventBusSubscriber(modid = NveArts.MODID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post e) {
            if (Minecraft.getInstance().player == null) return;
            while (SHAPE.consumeClick()) PacketDistributor.sendToServer(new ShapePayload());
        }
    }
}

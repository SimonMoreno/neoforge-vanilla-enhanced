package nve.arts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import nve.arts.entity.LampSpirit;
import nve.arts.registry.ArtsRegistries;

public class LampSpiritRenderer extends EntityRenderer<LampSpirit> {
    private final ItemRenderer items;

    public LampSpiritRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.items = ctx.getItemRenderer();
        this.shadowRadius = 0;
    }

    @Override
    public void render(LampSpirit e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.15, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180));
        float s = 0.7f + 0.06f * Mth.sin((e.tickCount + partial) * 0.3f);
        pose.scale(s, s, s);
        items.renderStatic(new ItemStack(ArtsRegistries.FX_LAMP.get()), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LampSpirit e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

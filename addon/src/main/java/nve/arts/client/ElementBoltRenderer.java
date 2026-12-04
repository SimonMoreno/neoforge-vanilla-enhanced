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
import nve.arts.entity.ElementBolt;
import nve.arts.registry.ArtsRegistries;

/** Dibuja los proyectiles: orbes siempre de frente a la cámara, piedras y carámbanos girando en su vuelo. */
public class ElementBoltRenderer extends EntityRenderer<ElementBolt> {
    private final ItemRenderer items;

    public ElementBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.items = ctx.getItemRenderer();
        this.shadowRadius = 0;
    }

    private static ItemStack stack(ElementBolt.Kind k) {
        return switch (k) {
            case FIRE -> new ItemStack(ArtsRegistries.FX_FIRE.get());
            case WATER -> new ItemStack(ArtsRegistries.FX_WATER.get());
            case ROCK, BOULDER -> new ItemStack(ArtsRegistries.FX_ROCK.get());
            case CANNON -> new ItemStack(ArtsRegistries.FX_CANNON.get());
            case SAND -> new ItemStack(ArtsRegistries.FX_SAND.get());
            case LIGHT -> new ItemStack(ArtsRegistries.FX_LIGHT.get());
            case ICICLE -> new ItemStack(ArtsRegistries.FX_ICICLE.get());
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public void render(ElementBolt e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        ElementBolt.Kind k = e.kind();
        ItemStack s = stack(k);
        if (s.isEmpty()) return;
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        float scale = 1.5f * e.scale();
        boolean glow = k == ElementBolt.Kind.FIRE || k == ElementBolt.Kind.LIGHT;
        if (k == ElementBolt.Kind.ROCK || k == ElementBolt.Kind.CANNON || k == ElementBolt.Kind.BOULDER || k == ElementBolt.Kind.ICICLE) {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.yRotO, e.getYRot()) - 90));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, e.xRotO, e.getXRot()) - 45));
            if (k != ElementBolt.Kind.ICICLE) pose.mulPose(Axis.XP.rotationDegrees((e.tickCount + partial) * 45));
        } else {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.YP.rotationDegrees(180));
            float pulse = 1 + 0.08f * Mth.sin((e.tickCount + partial) * 0.6f);
            scale *= pulse;
            pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + partial) * (k == ElementBolt.Kind.FIRE ? 12 : 4)));
        }
        pose.scale(scale, scale, scale);
        items.renderStatic(s, ItemDisplayContext.FIXED, glow ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ElementBolt e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

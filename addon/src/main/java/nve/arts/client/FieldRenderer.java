package nve.arts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import nve.arts.NveArts;
import nve.arts.entity.ArtsField;

/** Dibuja los muros (agua, barrera) y el cubo de la barrera de confinamiento como superficies translúcidas. */
public class FieldRenderer extends EntityRenderer<ArtsField> {
    private static final ResourceLocation BARRIER = NveArts.id("textures/entity/barrier.png");
    private static final ResourceLocation WATER = NveArts.id("textures/entity/water_wall.png");

    public FieldRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public void render(ArtsField f, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        ArtsField.Kind k = f.kind();
        if (k != ArtsField.Kind.WATER_WALL && k != ArtsField.Kind.BARRIER_WALL && k != ArtsField.Kind.CONFINEMENT) return;
        float t = f.tickCount + partial;
        float life = Math.min(1f, t / 6f) * Math.min(1f, (f.duration() - t) / 10f);
        if (life <= 0) return;
        boolean water = k == ArtsField.Kind.WATER_WALL;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(water ? WATER : BARRIER));
        float r = f.radius();
        float scroll = water ? -t * 0.03f : t * 0.004f;
        int a = (int) ((water ? 150 : 90) * life);
        int col = water ? 0xA0D8FF : 0xD8F0FF;
        pose.pushPose();
        if (k == ArtsField.Kind.CONFINEMENT) {
            float pulse = 1 + 0.01f * (float) Math.sin(t * 0.2);
            pose.scale(pulse, pulse, pulse);
            for (int face = 0; face < 6; face++) {
                pose.pushPose();
                switch (face) {
                    case 1 -> pose.mulPose(Axis.YP.rotationDegrees(90));
                    case 2 -> pose.mulPose(Axis.YP.rotationDegrees(180));
                    case 3 -> pose.mulPose(Axis.YP.rotationDegrees(270));
                    case 4 -> pose.mulPose(Axis.XP.rotationDegrees(90));
                    case 5 -> pose.mulPose(Axis.XP.rotationDegrees(-90));
                    default -> {
                    }
                }
                pose.translate(0, 0, r);
                quad(pose, vc, -r, -r, r, r, scroll, r, a, col);
                pose.popPose();
            }
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-f.yaw()));
            quad(pose, vc, -r, 0, r, ArtsField.WALL_HEIGHT, scroll, r, a, col);
        }
        pose.popPose();
    }

    /** Cuadrado de dos caras en el plano XY. */
    private static void quad(PoseStack pose, VertexConsumer vc, float x0, float y0, float x1, float y1, float scroll, float r, int a, int rgb) {
        PoseStack.Pose p = pose.last();
        float u1 = (x1 - x0) / 2f, v1 = (y1 - y0) / 2f;
        int cr = (rgb >> 16) & 255, cg = (rgb >> 8) & 255, cb = rgb & 255;
        int light = LightTexture.FULL_BRIGHT;
        vc.addVertex(p, x0, y0, 0).setColor(cr, cg, cb, a).setUv(0, v1 + scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
        vc.addVertex(p, x1, y0, 0).setColor(cr, cg, cb, a).setUv(u1, v1 + scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
        vc.addVertex(p, x1, y1, 0).setColor(cr, cg, cb, a).setUv(u1, scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
        vc.addVertex(p, x0, y1, 0).setColor(cr, cg, cb, a).setUv(0, scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
        vc.addVertex(p, x0, y1, 0).setColor(cr, cg, cb, a).setUv(0, scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, -1);
        vc.addVertex(p, x1, y1, 0).setColor(cr, cg, cb, a).setUv(u1, scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, -1);
        vc.addVertex(p, x1, y0, 0).setColor(cr, cg, cb, a).setUv(u1, v1 + scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, -1);
        vc.addVertex(p, x0, y0, 0).setColor(cr, cg, cb, a).setUv(0, v1 + scroll).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, -1);
    }

    @Override
    public ResourceLocation getTextureLocation(ArtsField f) {
        return BARRIER;
    }

    @Override
    public boolean shouldRender(ArtsField f, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}

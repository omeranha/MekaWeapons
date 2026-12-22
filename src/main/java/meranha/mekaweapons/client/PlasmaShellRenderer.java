package meranha.mekaweapons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.PlasmaShellEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class PlasmaShellRenderer extends EntityRenderer<PlasmaShellEntity> {
    private static final ResourceLocation TEXTURE = MekaWeapons.rl("textures/entity/plasma_shell.png");
    private static final RenderType RENDER_TYPE = RenderType.entityTranslucentEmissive(TEXTURE);
    private static final float BASE_SIZE = 0.7F;
    private static final double MIN_CAMERA_DISTANCE_SQR = 4.0D;
    private static final float SCALE_SIZE = 1.1F;

    public PlasmaShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@NotNull PlasmaShellEntity shell, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        if (this.entityRenderDispatcher.distanceToSqr(shell) < MIN_CAMERA_DISTANCE_SQR) {
            return;
        }

        float size = BASE_SIZE + SCALE_SIZE * shell.getScale();
        float pulse = 1.0F + 0.08F * (float) Math.sin((shell.tickCount + partialTick) * 1.4F);
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(size * pulse, size * pulse, size * pulse);
        poseStack.mulPose(Axis.ZP.rotationDegrees((shell.tickCount + partialTick) * 12.0F));

        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(RENDER_TYPE);
        vertex(consumer, pose, -0.5F, -0.5F, 0, 1);
        vertex(consumer, pose, 0.5F, -0.5F, 1, 1);
        vertex(consumer, pose, 0.5F, 0.5F, 1, 0);
        vertex(consumer, pose, -0.5F, 0.5F, 0, 0);
        poseStack.popPose();
        super.render(shell, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @NotNull
    @Override
    public ResourceLocation getTextureLocation(@NotNull PlasmaShellEntity shell) {
        return TEXTURE;
    }
}

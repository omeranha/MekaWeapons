package meranha.mekaweapons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.PlasmaShellEntity;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class PlasmaShellRenderer extends EntityRenderer<PlasmaShellEntity, PlasmaShellRenderer.PlasmaShellRenderState> {
	private static final Identifier TEXTURE = MekaWeapons.rl("textures/entity/plasma_shell.png");
	private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentEmissive(TEXTURE);
	private static final float BASE_SIZE = 0.7F;
	private static final double MIN_CAMERA_DISTANCE_SQR = 4.0D;
	private static final float SCALE_SIZE = 1.1F;

	public PlasmaShellRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public PlasmaShellRenderState createRenderState() {
		return new PlasmaShellRenderState();
	}

	@Override
	public void extractRenderState(PlasmaShellEntity shell, PlasmaShellRenderState state, float partialTick) {
		super.extractRenderState(shell, state, partialTick);
		state.scale = shell.getScale();
	}

	@Override
	public void submit(PlasmaShellRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
		if (state.distanceToCameraSq < MIN_CAMERA_DISTANCE_SQR) {
			return;
		}

		float size = BASE_SIZE + SCALE_SIZE * state.scale;
		float pulse = 1.0F + 0.08F * (float) Math.sin(state.ageInTicks * 1.4F);
		poseStack.pushPose();
		poseStack.rotate(camera.orientation);
		poseStack.rotateDegrees(Axis.YP, 180.0F);
		poseStack.scale(size * pulse, size * pulse, size * pulse);
		poseStack.rotateDegrees(Axis.ZP, state.ageInTicks * 12.0F);
		submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) -> {
			vertex(consumer, pose, -0.5F, -0.5F, 0, 1);
			vertex(consumer, pose, 0.5F, -0.5F, 1, 1);
			vertex(consumer, pose, 0.5F, 0.5F, 1, 0);
			vertex(consumer, pose, -0.5F, 0.5F, 0, 0);
		});
		poseStack.popPose();
		super.submit(state, poseStack, submitNodeCollector, camera);
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
		consumer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	public static class PlasmaShellRenderState extends EntityRenderState {
		public float scale = 1.0F;
	}
}

package meranha.mekaweapons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Consumer;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.WeaponsItems;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public class WeaponsRenderer implements ICurioRenderer {
	private static final Item MEKA_TANA = WeaponsItems.MEKA_TANA.get();
	private static final Item MEKA_BOW = WeaponsItems.MEKA_BOW.get();
	private static final Item MEKA_GUN = WeaponsItems.MEKA_GUN.get();
	private static final Item MEKA_RIFLE = WeaponsItems.MEKA_RIFLE.get();

	@Override
	public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext slotContext, PoseStack poseStack, SubmitNodeCollector collector, int light, S renderState,
			RenderLayerParent<S, M> renderLayerParent, EntityRendererProvider.Context context, float yRotation, float xRotation) {
		if (!(slotContext.entity() instanceof Player player)) {
			return;
		}

		ItemModelResolver resolver = context.getItemModelResolver();
		renderItem(resolver, stack, poseStack, collector, player, 0, 0, 180, 0, 0.25, 0.15, 0.5F, light);
		if (stack.getOrDefault(MekaWeapons.TOGGLE_RENDER_MEKATANA.get(), true)) {
			renderIfPresent(player, MEKA_TANA, tana -> renderItem(resolver, tana, poseStack, collector, player, 0, 0, 45, 0.4, 0.7, 0.2, 1.15F, light));
		}

		if (stack.getOrDefault(MekaWeapons.TOGGLE_RENDER_MEKABOW.get(), true)) {
			renderIfPresent(player, MEKA_BOW, bow -> renderItem(resolver, bow, poseStack, collector, player, 0, -50, 25, -0.15, 0, 0, 1.15F, light));
		}

		if (stack.getOrDefault(MekaWeapons.TOGGLE_RENDER_MEKAGUN.get(), true)) {
			renderIfPresent(player, MEKA_GUN, gun -> renderItem(resolver, gun, poseStack, collector, player, 90, 0, 0, 0.15, 0.4, 0.7, 1.6F, light));
		}

		if (stack.getOrDefault(MekaWeapons.TOGGLE_RENDER_MEKARIFLE.get(), true)) {
			renderIfPresent(player, MEKA_RIFLE, rifle -> renderItem(resolver, rifle, poseStack, collector, player, 90, 0, 0, -0.20, 0.4, 0.2, 0.8F, light));
		}
	}

	private void renderItem(ItemModelResolver resolver, ItemStack stack, PoseStack poseStack, SubmitNodeCollector collector, LivingEntity owner, float rotationX, float rotationY, float rotationZ,
			double translateX, double translateY, double translateZ, float scale, int light) {
		ItemStackRenderState itemState = new ItemStackRenderState();
		resolver.updateForLiving(itemState, stack, ItemDisplayContext.NONE, owner);
		if (itemState.isEmpty()) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(translateX, translateY, translateZ);
		poseStack.rotateDegrees(Axis.YP, rotationY);
		poseStack.rotateDegrees(Axis.ZN, rotationZ);
		poseStack.rotateDegrees(Axis.XP, rotationX);
		poseStack.scale(scale, scale, scale);
		itemState.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	private void renderIfPresent(Player player, Item item, Consumer<ItemStack> renderer) {
		if (player.getMainHandItem().is(item) || player.getOffhandItem().is(item)) {
			return;
		}

		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack candidate = inventory.getItem(slot);
			if (candidate.is(item)) {
				renderer.accept(candidate);
				return;
			}
		}
	}
}

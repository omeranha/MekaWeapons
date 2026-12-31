package meranha.mekaweapons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.content.gear.shared.ModuleColorModulationUnit;
import mekanism.common.lib.Color;
import mekanism.common.registries.MekanismModules;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.ItemMekaGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = MekaWeapons.MODID, value = Dist.CLIENT)
public class BeamManager {
	private static final Color DEFAULT_BEAM_COLOR = Color.rgbai(70, 242, 149, 128);

	@SubscribeEvent
	public static void renderLevel(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}

		float partialTick = event.getPartialTick();
		PoseStack poseStack = event.getPoseStack();
		MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
		boolean rendered = false;
		for (Player player : level.players()) {
			BeamData beam = getActiveBeam(level, player, partialTick);
			if (beam == null) {
				continue;
			}

			BeamRenderer.renderBeam(bufferSource, poseStack, event.getCamera(), beam);
			rendered = true;
		}

		if (rendered) {
			bufferSource.endBatch(RenderType.lightning());
		}
	}

	private static BeamData getActiveBeam(ClientLevel level, Player player, float partialTick) {
		if (!ItemMekaGun.isFiring(player)) {
			return null;
		}

		ItemStack stack = player.getUseItem();
		Vec3 from = ItemMekaGun.getMuzzlePosition(player, partialTick);
		Vec3 to = ItemMekaGun.traceLaser(level, player, partialTick).hitPosition();
		Color color = getBeamColor(stack);
		return new BeamData(from, to, color.rf(), color.gf(), color.bf(), DEFAULT_BEAM_COLOR.af());
	}

	private static Color getBeamColor(ItemStack stack) {
		IModule<ModuleColorModulationUnit> colorUnit = IModuleHelper.INSTANCE.load(stack, MekanismModules.COLOR_MODULATION_UNIT);
		return colorUnit != null && colorUnit.isEnabled() ? colorUnit.getCustomInstance().getColor() : DEFAULT_BEAM_COLOR;
	}
}
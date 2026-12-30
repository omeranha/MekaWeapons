package meranha.mekaweapons.client;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.content.gear.shared.ModuleColorModulationUnit;
import mekanism.common.lib.Color;
import mekanism.common.registries.MekanismModules;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.ItemMekaGun;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

@EventBusSubscriber(modid = MekaWeapons.MODID, value = Dist.CLIENT)
public class BeamManager {
	private static final Color DEFAULT_BEAM_COLOR = Color.rgbai(70, 242, 149, 128);
	private static final ContextKey<List<BeamData>> BEAMS = new ContextKey<>(MekaWeapons.rl("laser_beams"));

	@SubscribeEvent
	public static void extractBeams(ExtractLevelRenderStateEvent event) {
		ClientLevel level = event.getLevel();
		float partialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		List<BeamData> beams = new ArrayList<>();
		for (Player player : level.players()) {
			BeamData beam = getActiveBeam(level, player, partialTick);
			if (beam != null) {
				beams.add(beam);
			}
		}
		event.getRenderState().setRenderData(BEAMS, beams.isEmpty() ? null : beams);
	}

	@SubscribeEvent
	public static void submitBeams(SubmitCustomGeometryEvent event) {
		List<BeamData> beams = event.getLevelRenderState().getRenderData(BEAMS);
		if (beams == null) {
			return;
		}

		Vec3 cameraPos = event.getLevelRenderState().cameraRenderState.pos;
		for (BeamData beam : beams) {
			event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.lightning(), (_, buffer) -> BeamRenderer.renderBeam(buffer, cameraPos, beam));
		}
	}

	/**
	 * Rebuilds the beam of a player currently firing a Meka-Gun. The use state is synced to every client, so no extra
	 * packets are needed and the beam disappears on its own as soon as the player stops firing.
	 */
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
		IModule<ModuleColorModulationUnit> colorUnit = IModuleHelper.INSTANCE.getModule(stack, MekanismModules.COLOR_MODULATION_UNIT);
		return colorUnit != null ? Color.argb(colorUnit.getCustomInstance().color()) : DEFAULT_BEAM_COLOR;
	}
}

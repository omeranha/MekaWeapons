package meranha.mekaweapons.client;

import mekanism.client.gui.GuiMekanism;
import mekanism.client.gui.element.GuiDigitalSwitch;
import mekanism.client.gui.element.custom.GuiFrequencySelector;
import mekanism.client.gui.element.custom.GuiFrequencySelector.IItemGuiFrequencySelector;
import mekanism.common.Mekanism;
import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.network.PacketUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.PacketWeaponItemGuiInteract.ItemGuiInteraction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class GuiMagnetizer extends GuiMekanism<MagnetizerContainer> implements IItemGuiFrequencySelector<InventoryFrequency, MagnetizerContainer> {
	private static final Identifier SILK = Mekanism.rl("switch/silk");

	public GuiMagnetizer(MagnetizerContainer container, Inventory inv, Component title) {
		super(container, inv, title, DEFAULT_IMAGE_WIDTH, 182);
		titleLabelY = 4;
	}

	@Override
	protected void addGuiElements() {
		super.addGuiElements();
		addRenderableWidget(new GuiFrequencySelector<>(this, 14));

		int buttonsX = 51;
		int buttonsY = 150;
		addRenderSwitch(buttonsX, buttonsY, MekaWeapons.TOGGLE_RENDER_MEKATANA.get(), ItemGuiInteraction.TOGGLE_MEKATANA_RENDER, "gui.mekaweapons.render_tana");
		addRenderSwitch(buttonsX + 20, buttonsY, MekaWeapons.TOGGLE_RENDER_MEKABOW.get(), ItemGuiInteraction.TOGGLE_MEKABOW_RENDER, "gui.mekaweapons.render_bow");
		addRenderSwitch(buttonsX + 40, buttonsY, MekaWeapons.TOGGLE_RENDER_MEKAGUN.get(), ItemGuiInteraction.TOGGLE_MEKAGUN_RENDER, "gui.mekaweapons.render_gun");
		addRenderSwitch(buttonsX + 60, buttonsY, MekaWeapons.TOGGLE_RENDER_MEKARIFLE.get(), ItemGuiInteraction.TOGGLE_MEKARIFLE_RENDER, "gui.mekaweapons.render_rifle");
	}

	private void addRenderSwitch(int x, int y, net.minecraft.core.component.DataComponentType<Boolean> toggle, ItemGuiInteraction interaction, String tooltipKey) {
		addRenderableWidget(new GuiDigitalSwitch(this, x, y, SILK, () -> menu.getMagnetizerStack().getOrDefault(toggle, true), _ -> PacketUtils.sendToServer(new PacketWeaponItemGuiInteract(interaction, menu.getHand())), GuiDigitalSwitch.SwitchType.LOWER_ICON))
				.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		renderTitleText(graphics);
	}

	@Override
	public MagnetizerContainer getFrequencyContainer() {
		return menu;
	}

	@Override
	public FrequencyType<InventoryFrequency> getFrequencyType() {
		return FrequencyTypes.INVENTORY;
	}
}

package meranha.mekaweapons.client;

import mekanism.client.gui.GuiMekanism;
import mekanism.client.gui.element.GuiDigitalSwitch;
import mekanism.client.gui.element.custom.GuiFrequencySelector;
import mekanism.client.gui.element.custom.GuiFrequencySelector.IItemGuiFrequencySelector;
import mekanism.common.Mekanism;
import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.util.MekanismUtils;
import meranha.mekaweapons.items.ItemMagnetizer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;

public class GuiMagnetizer extends GuiMekanism<MagnetizerContainer> implements IItemGuiFrequencySelector<InventoryFrequency, MagnetizerContainer> {
	private static final ResourceLocation SILK = MekanismUtils.getResource(MekanismUtils.ResourceType.GUI, "switch/silk.png");

	public GuiMagnetizer(MagnetizerContainer container, Inventory inv, Component title) {
		super(container, inv, title);
		imageHeight = 182;
		titleLabelY = 4;
	}

	@Override
	protected void addGuiElements() {
		super.addGuiElements();
		addRenderableWidget(new GuiFrequencySelector<>(this, 14));

		int buttonsX = 51;
		int buttonsY = 150;
		Item item = menu.getMagnetizerStack().getItem();
		if (!(item instanceof ItemMagnetizer magnetizer)) {
			return;
		}

		addRenderToggle(magnetizer, buttonsX, buttonsY, ItemMagnetizer.RENDER_KATANA, WeaponsLang.MEKATANA_TOGGLE_RENDER.translate());
		buttonsX += 20;
		addRenderToggle(magnetizer, buttonsX, buttonsY, ItemMagnetizer.RENDER_BOW, WeaponsLang.MEKABOW_TOGGLE_RENDER.translate());
		buttonsX += 20;
		addRenderToggle(magnetizer, buttonsX, buttonsY, ItemMagnetizer.RENDER_GUN, WeaponsLang.MEKAGUN_TOGGLE_RENDER.translate());
		buttonsX += 20;
		addRenderToggle(magnetizer, buttonsX, buttonsY, ItemMagnetizer.RENDER_RIFLE, WeaponsLang.MEKARIFLE_TOGGLE_RENDER.translate());
	}

	private void addRenderToggle(ItemMagnetizer magnetizer, int x, int y, String setting, Component tooltip) {
		addRenderableWidget(new GuiDigitalSwitch(this, x, y, SILK, () -> magnetizer.getRenderValue(menu.getMagnetizerStack(), setting), tooltip, () -> {
			Mekanism.packetHandler().sendToServer(new PacketWeaponItemGuiInteract(menu.getHand(), setting, !magnetizer.getRenderValue(menu.getMagnetizerStack(), setting)));
			menu.broadcastChanges();
		}, GuiDigitalSwitch.SwitchType.LOWER_ICON));
	}

	@Override
	protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
		renderTitleText(guiGraphics);
		super.drawForegroundText(guiGraphics, mouseX, mouseY);
	}

	@Override
	public MagnetizerContainer getFrequencyContainer() {
		return menu;
	}

	@Override
	public FrequencyType<InventoryFrequency> getFrequencyType() {
		return FrequencyType.INVENTORY;
	}
}

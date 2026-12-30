package meranha.mekaweapons.client;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.GuiMekanism;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.button.MekanismButton;
import mekanism.common.Mekanism;
import mekanism.common.network.PacketUtils;
import meranha.mekaweapons.client.EnchantmentInfuserContainer.StoredEnchantment;
import meranha.mekaweapons.items.modules.EnchantmentUnit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.Enchantment;

public class GuiEnchantmentInfuser extends GuiMekanism<EnchantmentInfuserContainer> {

	private static final int LIST_TOP = 66;
	private static final int ROW_HEIGHT = 10;
	private static final int TEXT_X = 12;
	private static final int REMOVE_X = 152;

	private final List<MekanismButton> removeButtons = new ArrayList<>();
	private MekanismButton infuseButton;

	public GuiEnchantmentInfuser(EnchantmentInfuserContainer container, Inventory inv, Component title) {
		super(container, inv, title, DEFAULT_IMAGE_WIDTH, 210);
		inventoryLabelY = imageHeight - 94;
		titleLabelY = 4;
		dynamicSlots = true;
	}

	@Override
	protected void addGuiElements() {
		super.addGuiElements();
		addRenderableWidget(new GuiInnerScreen(this, 52, 15, 75, 12, this::getStatusText));
		addRenderableWidget(new GuiInnerScreen(this, 8, 52, 160, 58));
		infuseButton = addRenderableWidget(MekanismButton.builder(this, WeaponsLang.BUTTON_INFUSE, _ -> PacketUtils.sendToServer(PacketInfuseEnchantments.INSTANCE))
				.bounds(62, 32, 52, 16)
				.build());

		removeButtons.clear();
		for (int i = 0; i < EnchantmentUnit.MAX_ENCHANTMENTS; i++) {
			int row = i;
			removeButtons.add(addRenderableWidget(MekanismButton.iconBuilder(this, _ -> {
						List<StoredEnchantment> stored = menu.getStored();
						if (row < stored.size()) {
							PacketUtils.sendToServer(new PacketRemoveEnchantment(stored.get(row).id()));
						}
					})
					.bounds(REMOVE_X, LIST_TOP + row * ROW_HEIGHT, 8, 12)
					.icon(Mekanism.rl("button/close"))
					.tooltip(WeaponsLang.INFUSER_REMOVE)
					.build()));
		}
		updateButtons();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		updateButtons();
	}

	private void updateButtons() {
		if (infuseButton != null) {
			infuseButton.active = menu.canInfuse();
		}
		int stored = menu.getStored().size();
		for (int i = 0; i < removeButtons.size(); i++) {
			MekanismButton button = removeButtons.get(i);
			button.setVisible(i < stored);
			button.active = i < stored;
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);

		List<StoredEnchantment> stored = menu.getStored();
		drawScaledScrollingString(graphics, WeaponsLang.INFUSER_STORED.translateColored(EnumColor.WHITE, EnumColor.AQUA, stored.size(), EnchantmentUnit.MAX_ENCHANTMENTS), TEXT_X, 55, TextAlignment.LEFT, screenTextColor(), 148, 0, false, 0.8F);
		for (int i = 0; i < stored.size(); i++) {
			StoredEnchantment entry = stored.get(i);
			drawScaledScrollingString(graphics, Enchantment.getFullname(entry.enchantment(), entry.level()), TEXT_X, LIST_TOP + i * ROW_HEIGHT, TextAlignment.LEFT, screenTextColor(), REMOVE_X - TEXT_X - 4, 0, false, 0.8F);
		}
	}

	private List<Component> getStatusText() {
		List<Component> text = new ArrayList<>();
		text.add(switch (menu.getStatus()) {
			case NOT_SUPPORTED -> WeaponsLang.INFUSER_NOT_SUPPORTED.translateColored(EnumColor.RED);
			case INCOMPATIBLE -> WeaponsLang.INFUSER_INCOMPATIBLE.translateColored(EnumColor.RED);
			case FULL -> WeaponsLang.INFUSER_FULL.translateColored(EnumColor.YELLOW, EnumColor.AQUA, EnchantmentUnit.MAX_ENCHANTMENTS);
			case NOTHING_NEW -> WeaponsLang.ALREADY_INFUSED.translateColored(EnumColor.YELLOW);
			default -> WeaponsLang.INFUSER_READY.translateColored(EnumColor.BRIGHT_GREEN);
		});
		return text;
	}
}

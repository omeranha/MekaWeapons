package meranha.mekaweapons.client;

import mekanism.api.chemical.gas.IGasTank;
import mekanism.api.math.MathUtils;
import mekanism.client.gui.GuiUtils;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IItemDecorator;

public class WeaponsBarDecorator implements IItemDecorator {
	public static final WeaponsBarDecorator INSTANCE = new WeaponsBarDecorator();

	private WeaponsBarDecorator() {
	}

	@Override
	public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
		if (stack.isEmpty() || !(stack.getItem() instanceof ItemMekaBow bow) || !bow.hasModule(stack, WeaponsModules.CHEMICALARROW_UNIT)) {
			return false;
		}

		IGasTank tank = ItemMekaBow.getGasTank(stack);
		if (tank == null) {
			renderBar(guiGraphics, xOffset, yOffset + 12, 0, 1, 0xFFFFFFFF);
		} else {
			renderBar(guiGraphics, xOffset, yOffset + 12, tank.getStored(), tank.getCapacity(), tank.getStack().getChemicalColorRepresentation());
		}
		return true;
	}

	private static void renderBar(GuiGraphics guiGraphics, int stackXPos, int yPos, long amount, long capacity, int color) {
		int pixelWidth = MathUtils.clampToInt(Math.round(13.0F * StorageUtils.getRatio(amount, capacity)));
		GuiUtils.fill(guiGraphics, RenderType.guiOverlay(), stackXPos + 2 + pixelWidth, yPos, 13 - pixelWidth, 1, 0xFF000000);
		GuiUtils.fill(guiGraphics, RenderType.guiOverlay(), stackXPos + 2, yPos, pixelWidth, 1, color | 0xFF000000);
	}
}

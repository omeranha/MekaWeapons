package meranha.mekaweapons.client;

import mekanism.api.chemical.IChemicalTank;
import mekanism.api.math.MathUtils;
import mekanism.common.component.containers.type.ContainerType;
import mekanism.common.util.ItemAccessUtils;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.MekaWeaponsUtils;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;

public class WeaponsBarDecorator implements IItemDecorator {

	public static final WeaponsBarDecorator INSTANCE = new WeaponsBarDecorator();

	private WeaponsBarDecorator() {
	}

	@Override
	public void extractMainDecorations(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y) {
		if (stack.isEmpty() || !(stack.getItem() instanceof ItemMekaBow) || !MekaWeaponsUtils.isModuleInstalled(stack, WeaponsModules.CHEMICALARROW_UNIT) || ContainerType.CHEMICAL.getContainerCount(stack.getItem()) == 0) {
			return;
		}

		IChemicalTank tank = ContainerType.CHEMICAL.createContainer(ItemAccessUtils.sideEffectFreeAccess(stack, 1), 0);
		if (tank.isEmpty()) {
			renderBar(graphics, x, y + 12, 0, 1, 0xFFFFFFFF);
		} else {
			renderBar(graphics, x, y + 12, tank.amountAsLong(), tank.capacityAsLong(tank.resource()), ContainerType.CHEMICAL.getRGBDurabilityForDisplay(tank.resource()));
		}
	}

	private static void renderBar(GuiGraphicsExtractor graphics, int stackXPos, int yPos, long amount, long capacity, int color) {
		int pixelWidth = convertWidth(amount, capacity);
		graphics.fill(stackXPos + 2 + pixelWidth, yPos, stackXPos + 15, yPos + 1, 0xFF000000);
		graphics.fill(stackXPos + 2, yPos, stackXPos + 2 + pixelWidth, yPos + 1, color | 0xFF000000);
	}

	private static int convertWidth(long amount, long capacity) {
		return capacity <= 0 ? 0 : StorageUtils.getBarWidth(MathUtils.divideToLevel(amount, capacity));
	}
}

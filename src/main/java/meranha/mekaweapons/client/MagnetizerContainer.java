package meranha.mekaweapons.client;

import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.inventory.container.IEmptyContainer;
import mekanism.common.inventory.container.item.FrequencyItemContainer;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.lib.frequency.FrequencyTypes;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.WeaponsItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;

public class MagnetizerContainer extends FrequencyItemContainer<InventoryFrequency> implements IEmptyContainer {
	public MagnetizerContainer(int id, Inventory inv, InteractionHand hand, ItemAccess itemAccess) {
		super(MekaWeapons.MAGNETIZER_CONTAINER, id, inv, hand, itemAccess);
	}

	@Override
	protected boolean isValidType(ItemResource itemType) {
		return super.isValidType(itemType) && WeaponsItems.MAGNETIZER.is(itemType);
	}

	@Override
	protected FrequencyType<InventoryFrequency> getFrequencyType() {
		return FrequencyTypes.INVENTORY;
	}

	public ItemStack getMagnetizerStack() {
		return itemAccess.getResource().toStack(1);
	}
}

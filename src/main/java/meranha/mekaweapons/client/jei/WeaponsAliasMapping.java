package meranha.mekaweapons.client.jei;

import mekanism.client.recipe_viewer.alias.IAliasMapping;
import mekanism.client.recipe_viewer.alias.RVAliasHelper;
import mekanism.common.content.gear.IModuleItem;
import meranha.mekaweapons.WeaponsItems;

public class WeaponsAliasMapping implements IAliasMapping {

	@Override
	public <ITEM, FLUID, CHEMICAL> void addAliases(RVAliasHelper<ITEM, FLUID, CHEMICAL> rv) {
		WeaponsItems.ITEMS.getEntries().stream().filter(item -> item.value() instanceof IModuleItem).forEach(item -> rv.addItemAliases(item, WeaponsAliases.WEAPON));
	}
}
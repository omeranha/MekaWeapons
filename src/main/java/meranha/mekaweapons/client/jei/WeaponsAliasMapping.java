package meranha.mekaweapons.client.jei;

import mekanism.api.gear.IModuleHelper;
import mekanism.client.recipe_viewer.alias.IAliasMapping;
import mekanism.client.recipe_viewer.alias.RVAliasHelper;
import meranha.mekaweapons.items.modules.WeaponsModules;

public class WeaponsAliasMapping implements IAliasMapping {

	@Override
	public <ITEM, FLUID, CHEMICAL> void addAliases(RVAliasHelper<ITEM, FLUID, CHEMICAL> rv) {
		WeaponsModules.MODULES.getEntries().forEach(module -> rv.addAliases(IModuleHelper.INSTANCE.asStack(module), WeaponsAliases.WEAPON));
	}
}

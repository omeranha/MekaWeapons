package meranha.mekaweapons.client.jei;

import mekanism.client.recipe_viewer.alias.IAliasedTranslation;
import meranha.mekaweapons.MekaWeapons;
import net.minecraft.Util;

public enum WeaponsAliases implements IAliasedTranslation {
	WEAPON("weapon", "Weapon");

	private final String key;
	private final String alias;

	WeaponsAliases(String path, String alias) {
		this.key = Util.makeDescriptionId("alias", MekaWeapons.rl(path));
		this.alias = alias;
	}

	@Override
	public String getTranslationKey() {
		return key;
	}

	@Override
	public String getAlias() {
		return alias;
	}
}
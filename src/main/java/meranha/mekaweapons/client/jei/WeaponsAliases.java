package meranha.mekaweapons.client.jei;

import meranha.mekaweapons.MekaWeapons;
import mekanism.client.recipe_viewer.alias.IAliasedTranslation;

public enum WeaponsAliases implements IAliasedTranslation {
	WEAPON("weapon", "Weapon");

	private final String key;
	private final String alias;

	WeaponsAliases(String path, String alias) {
		this.key = MekaWeapons.rl(path).toLanguageKey("alias");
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

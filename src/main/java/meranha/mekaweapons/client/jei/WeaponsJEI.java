package meranha.mekaweapons.client.jei;

import mekanism.client.recipe_viewer.jei.JEIAliasHelper;
import meranha.mekaweapons.MekaWeapons;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class WeaponsJEI implements IModPlugin {

	@Override
	public ResourceLocation getPluginUid() {
		return MekaWeapons.rl("jei_plugin");
	}

	@Override
	public void registerIngredientAliases(IIngredientAliasRegistration registration) {
		new WeaponsAliasMapping().addAliases(new JEIAliasHelper(registration));
	}
}
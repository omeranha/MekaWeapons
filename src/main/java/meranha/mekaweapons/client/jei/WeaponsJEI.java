package meranha.mekaweapons.client.jei;

import java.util.List;
import mekanism.common.item.ItemModule;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.WeaponsItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public class WeaponsJEI implements IModPlugin {
	private static final String WEAPON_ALIAS = "alias.mekaweapons.weapon";

	@Override
	public ResourceLocation getPluginUid() {
		return MekaWeapons.rl("jei_plugin");
	}

	@Override
	public void registerIngredientAliases(IIngredientAliasRegistration registration) {
		List<ItemStack> modules = WeaponsItems.ITEMS.getAllItems().stream().map(provider -> provider.asItem()).filter(item -> item instanceof ItemModule).map(ItemStack::new).toList();
		registration.addAliases(VanillaTypes.ITEM_STACK, modules, List.of(WEAPON_ALIAS));
	}
}

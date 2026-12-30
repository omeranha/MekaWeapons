package meranha.mekaweapons.items.modules;

import mekanism.api.gear.EnchantmentAwareModule;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class LootingUnit implements EnchantmentAwareModule<LootingUnit> {

	@Override
	public ResourceKey<Enchantment> enchantment() {
		return Enchantments.LOOTING;
	}
}

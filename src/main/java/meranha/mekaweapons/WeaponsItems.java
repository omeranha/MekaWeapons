package meranha.mekaweapons;

import mekanism.common.item.ItemModule;
import mekanism.common.registration.impl.ItemDeferredRegister;
import mekanism.common.registration.impl.ItemRegistryObject;
import meranha.mekaweapons.items.ItemEnchantmentInfuser;
import meranha.mekaweapons.items.ItemMagnetizer;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.ItemMekaTana;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.world.item.Item;

public class WeaponsItems {
	public static final ItemDeferredRegister ITEMS = new ItemDeferredRegister(MekaWeapons.MODID);

	public static final ItemRegistryObject<ItemMekaTana> MEKA_TANA = ITEMS.registerUnburnable("mekatana", ItemMekaTana::new);
	public static final ItemRegistryObject<ItemMekaBow> MEKA_BOW = ITEMS.registerUnburnable("mekabow", ItemMekaBow::new);
	public static final ItemRegistryObject<ItemMekaGun> MEKA_GUN = ITEMS.registerUnburnable("meka_gun", ItemMekaGun::new);
	public static final ItemRegistryObject<ItemMekaRifle> MEKA_RIFLE = ITEMS.registerUnburnable("meka_rifle", ItemMekaRifle::new);
	public static final ItemRegistryObject<ItemMagnetizer> MAGNETIZER = ITEMS.registerUnburnable("magnetizer", ItemMagnetizer::new);
	public static final ItemRegistryObject<ItemEnchantmentInfuser> ENCHANTMENT_INFUSER = ITEMS.registerUnburnable("enchantment_infuser", ItemEnchantmentInfuser::new);
	public static final ItemRegistryObject<Item> KATANA_BLADE = ITEMS.register("katana_blade");
	public static final ItemRegistryObject<Item> BOW_RISER = ITEMS.register("bow_riser");
	public static final ItemRegistryObject<Item> BOW_LIMB = ITEMS.register("bow_limb");
	public static final ItemRegistryObject<Item> FIBER_OPTIC_GLASS = ITEMS.register("fiber_optic_glass");
	public static final ItemRegistryObject<ItemModule> MODULE_ARROWENERGY = ITEMS.registerModule(WeaponsModules.ARROWENERGY_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_AUTOFIRE = ITEMS.registerModule(WeaponsModules.AUTOFIRE_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_DRAWSPEED = ITEMS.registerModule(WeaponsModules.DRAWSPEED_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_GRAVITYDAMPENER = ITEMS.registerModule(WeaponsModules.GRAVITYDAMPENER_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_ATTACKAMPLIFICATION = ITEMS.registerModule(WeaponsModules.ATTACKAMPLIFICATION_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_SWEEPING = ITEMS.registerModule(WeaponsModules.SWEEPING_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_LOOTING = ITEMS.registerModule(WeaponsModules.LOOTING_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_PUNCH = ITEMS.registerModule(WeaponsModules.PUNCH_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_FIREASPECT = ITEMS.registerModule(WeaponsModules.FIREASPECT_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_KNOCKBACK = ITEMS.registerModule(WeaponsModules.KNOCKBACK_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_COOLING = ITEMS.registerModule(WeaponsModules.COOLING_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_PLASMABLAST = ITEMS.registerModule(WeaponsModules.PLASMABLAST_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_CHEMICALARROW = ITEMS.registerModule(WeaponsModules.CHEMICALARROW_UNIT);
	public static final ItemRegistryObject<ItemModule> MODULE_ENCHANTMENT = ITEMS.registerModule(WeaponsModules.ENCHANTMENT_UNIT);
}

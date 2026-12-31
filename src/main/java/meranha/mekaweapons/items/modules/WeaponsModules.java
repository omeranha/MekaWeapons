package meranha.mekaweapons.items.modules;

import mekanism.common.registration.impl.ModuleDeferredRegister;
import mekanism.common.registration.impl.ModuleRegistryObject;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.WeaponsItems;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantments;

public class WeaponsModules {
	private WeaponsModules() {
	}

	public static final ModuleDeferredRegister MODULES = new ModuleDeferredRegister(MekaWeapons.MODID);

	public static final ModuleRegistryObject<AdvancedAttackAmplificationUnit> ATTACKAMPLIFICATION_UNIT = MODULES.register("attackamplification_unit", AdvancedAttackAmplificationUnit::new, () -> WeaponsItems.MODULE_ATTACKAMPLIFICATION.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxAttackAmplificationUnits.getOrDefault()).rarity(Rarity.UNCOMMON).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<?> LOOTING_UNIT = MODULES.registerEnchantBased("looting_unit", () -> Enchantments.MOB_LOOTING, () -> WeaponsItems.MODULE_LOOTING.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxLootingUnits.getOrDefault()).rarity(Rarity.UNCOMMON));

	public static final ModuleRegistryObject<?> ARROWENERGY_UNIT = MODULES.registerMarker("arrowenergy_unit", () -> WeaponsItems.MODULE_ARROWENERGY.asItem(),
			builder -> builder.rarity(Rarity.RARE).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<?> AUTOFIRE_UNIT = MODULES.registerMarker("autofire_unit", () -> WeaponsItems.MODULE_AUTOFIRE.asItem(),
			builder -> builder.rarity(Rarity.RARE).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<DrawSpeedUnit> DRAWSPEED_UNIT = MODULES.register("drawspeed_unit", DrawSpeedUnit::new, () -> WeaponsItems.MODULE_DRAWSPEED.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxDrawSpeedUnits.getOrDefault()).rarity(Rarity.RARE).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<?> GRAVITYDAMPENER_UNIT = MODULES.registerMarker("gravitydampener_unit", () -> WeaponsItems.MODULE_GRAVITYDAMPENER.asItem(),
			builder -> builder.rarity(Rarity.EPIC));

	public static final ModuleRegistryObject<?> SWEEPING_UNIT = MODULES.registerMarker("sweeping_unit", () -> WeaponsItems.MODULE_SWEEPING.asItem(),
			builder -> builder.rarity(Rarity.UNCOMMON));

	public static final ModuleRegistryObject<?> PUNCH_UNIT = MODULES.registerEnchantBased("punch_unit", () -> Enchantments.PUNCH_ARROWS, () -> WeaponsItems.MODULE_PUNCH.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxPunchUnits.getOrDefault()).rarity(Rarity.UNCOMMON));
	public static final ModuleRegistryObject<?> FIREASPECT_UNIT = MODULES.registerEnchantBased("fireaspect_unit", () -> Enchantments.FIRE_ASPECT, () -> WeaponsItems.MODULE_FIREASPECT.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxFireAspectUnits.getOrDefault()).rarity(Rarity.UNCOMMON));
	public static final ModuleRegistryObject<?> KNOCKBACK_UNIT = MODULES.registerEnchantBased("knockback_unit", () -> Enchantments.KNOCKBACK, () -> WeaponsItems.MODULE_KNOCKBACK.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxKnockbackUnits.getOrDefault()).rarity(Rarity.UNCOMMON));

	public static final ModuleRegistryObject<?> COOLING_UNIT = MODULES.registerMarker("cooling_unit", () -> WeaponsItems.MODULE_COOLING.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxCoolingUnits.getOrDefault()).rarity(Rarity.RARE));
	public static final ModuleRegistryObject<?> PLASMABLAST_UNIT = MODULES.registerMarker("plasmablast_unit", () -> WeaponsItems.MODULE_PLASMABLAST.asItem(),
			builder -> builder.maxStackSize(MekaWeapons.startup.maxPlasmaBlastUnits.getOrDefault()).rarity(Rarity.EPIC));
	public static final ModuleRegistryObject<ChemicalArrowUnit> CHEMICALARROW_UNIT = MODULES.register("chemicalarrow_unit", ChemicalArrowUnit::new, () -> WeaponsItems.MODULE_CHEMICALARROW.asItem(),
			builder -> builder.rarity(Rarity.EPIC));

	public static final ModuleRegistryObject<EnchantmentUnit> ENCHANTMENT_UNIT = MODULES.register("enchantment_unit", EnchantmentUnit::new, () -> WeaponsItems.MODULE_ENCHANTMENT.asItem(),
			builder -> builder.rarity(Rarity.EPIC));
}

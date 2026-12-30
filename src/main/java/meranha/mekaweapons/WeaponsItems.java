package meranha.mekaweapons;

import mekanism.api.energy.IEnergyContainer;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.math.MathUtils;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.component.containers.chemical.ChemicalTanksBuilder;
import mekanism.common.component.containers.chemical.ComponentBackedChemicalTank;
import mekanism.common.component.containers.creator.IContainerCreator;
import mekanism.common.component.containers.energy.ComponentBackedEnergyContainer;
import mekanism.common.component.containers.energy.EnergyContainerBuilder;
import mekanism.common.component.containers.type.ContainerType;
import mekanism.common.config.value.CachedLongValue;
import mekanism.common.content.gear.shared.ModuleEnergyUnit;
import mekanism.common.registration.impl.ItemDeferredRegister;
import mekanism.common.registration.impl.ItemRegistryObject;
import meranha.mekaweapons.items.ItemEnchantmentInfuser;
import meranha.mekaweapons.items.ItemMagnetizer;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.ItemMekaTana;
import meranha.mekaweapons.items.modules.ChemicalArrowEffect;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.world.item.Item;

import static meranha.mekaweapons.MekaWeaponsUtils.isModuleInstalled;

public class WeaponsItems {
	public static final ItemDeferredRegister ITEMS = new ItemDeferredRegister(MekaWeapons.MODID);

	public static final ItemRegistryObject<ItemMekaTana> MEKA_TANA = ITEMS.registerItem("meka_tana", ItemMekaTana::new)
			.addAttachedContainerCapabilities(ContainerType.ENERGY, () -> weaponEnergy(MekaWeapons.general.mekaTanaBaseChargeRate, MekaWeapons.general.mekaTanaBaseEnergyCapacity), MekaWeapons.general);

	public static final ItemRegistryObject<ItemMekaBow> MEKA_BOW = ITEMS.registerItem("meka_bow", ItemMekaBow::new)
			.addAttachedContainerCapabilities(ContainerType.ENERGY, () -> weaponEnergy(MekaWeapons.general.mekaBowBaseChargeRate, MekaWeapons.general.mekaBowBaseEnergyCapacity), MekaWeapons.general)
			.addAttachedContainerCapabilities(ContainerType.CHEMICAL, () -> ChemicalTanksBuilder.builder()
					.addContainer((attachedAccess, containerIndex) -> new ComponentBackedChemicalTank(attachedAccess, containerIndex,
							ConstantPredicates.notExternal(),
							(resource, automationType) -> isModuleInstalled(attachedAccess.getResource().toStack(), WeaponsModules.CHEMICALARROW_UNIT) && ChemicalArrowEffect.isSupported(resource),
							ChemicalArrowEffect::isSupported,
							MekaWeapons.general.chemicalArrowsCapacity,
							() -> MathUtils.clampToInt(MekaWeapons.general.chemicalArrowsTransferRate.get())))
					.build(), MekaWeapons.general);

	public static final ItemRegistryObject<ItemMekaGun> MEKA_GUN = ITEMS.registerItem("meka_gun", ItemMekaGun::new)
			.addAttachedContainerCapabilities(ContainerType.ENERGY, () -> weaponEnergy(MekaWeapons.general.mekaGunBaseChargeRate, MekaWeapons.general.mekaGunBaseEnergyCapacity), MekaWeapons.general);

	public static final ItemRegistryObject<ItemMekaRifle> MEKA_RIFLE = ITEMS.registerItem("meka_rifle", ItemMekaRifle::new)
			.addAttachedContainerCapabilities(ContainerType.ENERGY, () -> weaponEnergy(MekaWeapons.general.mekaRifleBaseChargeRate, MekaWeapons.general.mekaRifleBaseEnergyCapacity), MekaWeapons.general);

	public static final ItemRegistryObject<ItemMagnetizer> MAGNETIZER = ITEMS.registerItem("magnetizer", ItemMagnetizer::new);
	public static final ItemRegistryObject<ItemEnchantmentInfuser> ENCHANTMENT_INFUSER = ITEMS.registerItem("enchantment_infuser", ItemEnchantmentInfuser::new);
	public static final ItemRegistryObject<Item> KATANA_BLADE = ITEMS.register("katana_blade");
	public static final ItemRegistryObject<Item> BOW_RISER = ITEMS.register("bow_riser");
	public static final ItemRegistryObject<Item> BOW_LIMB = ITEMS.register("bow_limb");
	public static final ItemRegistryObject<Item> FIBER_OPTIC_GLASS = ITEMS.register("fiber_optic_glass");

	private static IContainerCreator<IEnergyContainer, Long> weaponEnergy(CachedLongValue chargeRate, CachedLongValue capacity) {
		return EnergyContainerBuilder.creator(attachedAccess -> new ComponentBackedEnergyContainer(attachedAccess, BasicEnergyContainer.manualOnly, ConstantPredicates.alwaysTrue(),
				() -> ModuleEnergyUnit.getEnergyCapacity(attachedAccess, capacity), () -> MathUtils.clampToInt(ModuleEnergyUnit.getEnergyCapacity(attachedAccess, chargeRate))));
	}
}

package meranha.mekaweapons;

import java.util.Map;
import mekanism.api.NBTConstants;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.providers.IModuleDataProvider;
import mekanism.common.config.MekanismConfig;
import mekanism.common.config.value.CachedIntValue;
import mekanism.common.config.value.CachedLongValue;
import mekanism.common.util.ItemDataUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.ItemMekaTana;
import meranha.mekaweapons.items.modules.AdvancedAttackAmplificationUnit;
import meranha.mekaweapons.items.modules.EnchantmentUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MekaWeaponsUtils {
	private static final long OUT_OF_ENERGY_DAMAGE = 20;

	public static long getBaseEnergyUsage(@NotNull ItemStack stack) {
		Item weapon = stack.getItem();
		CachedLongValue energy = null;

		if (weapon instanceof ItemMekaBow) {
			energy = MekaWeapons.general.mekaBowEnergyUsage;
		} else if (weapon instanceof ItemMekaTana) {
			energy = MekaWeapons.general.mekaTanaEnergyUsage;
		} else if (weapon instanceof ItemMekaGun) {
			energy = MekaWeapons.general.mekaGunEnergyUsage;
		} else if (weapon instanceof ItemMekaRifle) {
			energy = MekaWeapons.general.mekaRifleEnergyUsage;
		}

		return energy != null ? energy.get() : 0L;
	}

	public static long getEnergyNeeded(@Nullable ItemStack weaponStack) {
		if (weaponStack == null) {
			return -1;
		}

		long energy = getBaseEnergyUsage(weaponStack);
		if (weaponStack.getItem() instanceof ItemMekaBow) {
			if (isModuleEnabled(weaponStack, WeaponsModules.ARROWENERGY_UNIT)) {
				energy += MekaWeapons.general.mekaBowEnergyArrowUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.AUTOFIRE_UNIT)) {
				energy += MekaWeapons.general.mekabowAutoFireEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.GRAVITYDAMPENER_UNIT)) {
				energy += MekaWeapons.general.mekabowGravityDampenerUsage.get();
			}

			energy += getEnabledModuleCount(weaponStack, WeaponsModules.DRAWSPEED_UNIT) * MekaWeapons.general.mekabowDrawSpeedUsage.get();

			if (isModuleEnabled(weaponStack, WeaponsModules.LOOTING_UNIT)) {
				energy += MekaWeapons.general.mekaBowLootingEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.PUNCH_UNIT)) {
				energy += MekaWeapons.general.mekaBowPunchEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.CHEMICALARROW_UNIT)) {
				energy += MekaWeapons.general.chemicalArrowsEnergyUsage.get();
			}
		} else if (weaponStack.getItem() instanceof ItemMekaTana) {
			if (isModuleEnabled(weaponStack, WeaponsModules.SWEEPING_UNIT)) {
				energy += MekaWeapons.general.mekaTanaSweepingEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.LOOTING_UNIT)) {
				energy += MekaWeapons.general.mekaTanaLootingEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.FIREASPECT_UNIT)) {
				energy += MekaWeapons.general.mekaTanaFireAspectEnergyUsage.get();
			}

			if (isModuleEnabled(weaponStack, WeaponsModules.KNOCKBACK_UNIT)) {
				energy += MekaWeapons.general.mekaTanaKnockbackEnergyUsage.get();
			}
		} else if (weaponStack.getItem() instanceof ItemMekaGun) {
			if (isModuleEnabled(weaponStack, WeaponsModules.LOOTING_UNIT)) {
				energy += MekaWeapons.general.mekaGunLootingEnergyUsage.get();
			}

			energy += getEnabledModuleCount(weaponStack, WeaponsModules.COOLING_UNIT) * MekaWeapons.general.mekaGunCoolingEnergyUsage.get();
		} else if (weaponStack.getItem() instanceof ItemMekaRifle) {
			if (isModuleEnabled(weaponStack, WeaponsModules.LOOTING_UNIT)) {
				energy += MekaWeapons.general.mekaRifleLootingEnergyUsage.get();
			}

			energy += getEnabledModuleCount(weaponStack, WeaponsModules.PLASMABLAST_UNIT) * MekaWeapons.general.mekaRifleBlastEnergyUsage.get();
		}

		IModule<AdvancedAttackAmplificationUnit> attackAmplificationUnit = getEnabledModule(weaponStack, WeaponsModules.ATTACKAMPLIFICATION_UNIT);
		if (attackAmplificationUnit != null) {
			energy *= Math.max(1, attackAmplificationUnit.getCustomInstance().attackDamage().ordinal());
		}
		return energy;
	}

	public static int getBarCustomColor(@NotNull ItemStack stack) {
		if (isEnergyInsufficient(stack)) {
			return MekanismConfig.client.hudDangerColor.get();
		}

		return MekanismConfig.client.energyColor.get();
	}

	public static int getBaseDamage(@NotNull ItemStack stack) {
		Item weapon = stack.getItem();
		CachedIntValue damage = null;

		if (weapon instanceof ItemMekaBow) {
			damage = MekaWeapons.general.mekaBowBaseDamage;
		} else if (weapon instanceof ItemMekaTana) {
			damage = MekaWeapons.general.mekaTanaBaseDamage;
		} else if (weapon instanceof ItemMekaGun) {
			damage = MekaWeapons.general.mekaGunBaseDamage;
		} else if (weapon instanceof ItemMekaRifle) {
			damage = MekaWeapons.general.mekaRifleBaseDamage;
		}

		return damage != null ? damage.get() : 0;
	}

	public static long getTotalDamage(@NotNull ItemStack weapon) {
		if (isEnergyInsufficient(weapon)) {
			return Math.min(OUT_OF_ENERGY_DAMAGE, getBaseDamage(weapon));
		}
		return getFullDamage(weapon);
	}

	public static long getFullDamage(@NotNull ItemStack weapon) {
		long damage = getBaseDamage(weapon);
		IModule<AdvancedAttackAmplificationUnit> attackAmplificationUnit = getEnabledModule(weapon, WeaponsModules.ATTACKAMPLIFICATION_UNIT);
		if (attackAmplificationUnit != null) {
			damage = attackAmplificationUnit.getCustomInstance().getCurrentMaxDamage(weapon);
		}
		return damage;
	}

	public static int getModuleAdditionalDamage(int baseDamage) {
		return switch (MekaWeapons.general.moduleDamageMode.get()) {
			case BASE_DAMAGE -> baseDamage;
			case HALF_BASE_DAMAGE -> baseDamage / 2;
			case CUSTOM -> MekaWeapons.general.moduleCustomDamage.get();
		};
	}

	public static boolean isEnergyInsufficient(@Nullable IEnergyContainer energyContainer, long energyNeeded) {
		return energyContainer == null || energyContainer.getEnergy().longValue() < energyNeeded;
	}

	public static boolean isEnergyBarVisible(@NotNull ItemStack stack) {
		if (stack.getCount() > 1) {
			return false;
		}

		IEnergyContainer energyContainer = StorageUtils.getEnergyContainer(stack, 0);
		return energyContainer != null && !energyContainer.getEnergy().isZero();
	}

	public static boolean isEnergyInsufficient(@NotNull ItemStack weapon) {
		return isEnergyInsufficient(StorageUtils.getEnergyContainer(weapon, 0), getEnergyNeeded(weapon));
	}

	@Nullable
	public static <MODULE extends ICustomModule<MODULE>> IModule<MODULE> getEnabledModule(ItemStack stack, IModuleDataProvider<MODULE> type) {
		IModule<MODULE> module = IModuleHelper.INSTANCE.load(stack, type);
		return module != null && module.isEnabled() ? module : null;
	}

	public static boolean isModuleEnabled(ItemStack stack, IModuleDataProvider<?> type) {
		return IModuleHelper.INSTANCE.isEnabled(stack, type);
	}

	public static boolean isModuleInstalled(ItemStack stack, IModuleDataProvider<?> type) {
		return IModuleHelper.INSTANCE.load(stack, type) != null;
	}

	public static int getEnabledModuleCount(ItemStack stack, IModuleDataProvider<?> type) {
		IModule<?> module = IModuleHelper.INSTANCE.load(stack, type);
		return module != null && module.isEnabled() ? module.getInstalledCount() : 0;
	}

	public static int getEnchantmentLevel(ItemStack stack, Enchantment enchantment, int baseLevel) {
		int level = Math.max(baseLevel, MekanismUtils.getEnchantmentLevel(ItemDataUtils.getList(stack, NBTConstants.ENCHANTMENTS), enchantment));
		return Math.max(level, EnchantmentUnit.getInfused(stack).getOrDefault(enchantment, 0));
	}

	public static Map<Enchantment, Integer> getAllEnchantments(ItemStack stack, Map<Enchantment, Integer> baseEnchantments) {
		Map<Enchantment, Integer> enchantments = EnchantmentHelper.deserializeEnchantments(ItemDataUtils.getList(stack, NBTConstants.ENCHANTMENTS));
		baseEnchantments.forEach((enchantment, level) -> enchantments.merge(enchantment, level, Math::max));
		EnchantmentUnit.getInfused(stack).forEach((enchantment, level) -> enchantments.merge(enchantment, level, Math::max));
		return enchantments;
	}
}
package meranha.mekaweapons.items.modules;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import mekanism.api.NBTConstants;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.util.ItemDataUtils;
import meranha.mekaweapons.items.ItemMekaBow;
import meranha.mekaweapons.items.ItemMekaGun;
import meranha.mekaweapons.items.ItemMekaRifle;
import meranha.mekaweapons.items.ItemMekaTana;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class EnchantmentUnit implements ICustomModule<EnchantmentUnit> {

	public static final int MAX_ENCHANTMENTS = 4;
	// Stored next to Mekanism's own module keys, so the data is dropped together with the module and survives Module#save
	private static final String ENCHANTMENTS_KEY = "enchantments";

	@NotNull
	public static Map<Enchantment, Integer> getInfused(ItemStack stack) {
		IModule<EnchantmentUnit> module = getModule(stack);
		if (module == null || !module.isEnabled()) {
			return Collections.emptyMap();
		}
		CompoundTag moduleTag = getModuleTag(stack, module);
		return EnchantmentHelper.deserializeEnchantments(moduleTag.getList(ENCHANTMENTS_KEY, Tag.TAG_COMPOUND));
	}

	public static boolean setInfused(ItemStack stack, Map<Enchantment, Integer> enchantments) {
		IModule<EnchantmentUnit> module = getModule(stack);
		if (module == null) {
			return false;
		}
		CompoundTag moduleTag = getModuleTag(stack, module);
		ListTag list = new ListTag();
		enchantments.forEach((enchantment, level) -> list.add(EnchantmentHelper.storeEnchantment(BuiltInRegistries.ENCHANTMENT.getKey(enchantment), level)));
		if (list.isEmpty()) {
			moduleTag.remove(ENCHANTMENTS_KEY);
		} else {
			moduleTag.put(ENCHANTMENTS_KEY, list);
		}
		return true;
	}

	private static CompoundTag getModuleTag(ItemStack stack, IModule<EnchantmentUnit> module) {
		return ItemDataUtils.getCompound(stack, NBTConstants.MODULES).getCompound(module.getData().getRegistryName().toString());
	}

	@Nullable
	public static IModule<EnchantmentUnit> getModule(ItemStack stack) {
		return IModuleHelper.INSTANCE.load(stack, WeaponsModules.ENCHANTMENT_UNIT);
	}

	// Books keep theirs in a separate tag from regular enchanted gear, the same way the anvil reads them
	@NotNull
	public static Map<Enchantment, Integer> readEnchantments(ItemStack stack) {
		ListTag list = stack.is(Items.ENCHANTED_BOOK) ? EnchantedBookItem.getEnchantments(stack) : stack.getEnchantmentTags();
		Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
		EnchantmentHelper.deserializeEnchantments(list).forEach((enchantment, level) -> {
			if (level > 0) {
				enchantments.put(enchantment, level);
			}
		});
		return enchantments;
	}

	public static boolean isEnchantmentSource(ItemStack stack) {
		return !readEnchantments(stack).isEmpty();
	}

	public static boolean canReceiveEnchantments(ItemStack stack) {
		return getModule(stack) != null;
	}

	public static boolean isFull(ItemStack target) {
		return getInfused(target).size() >= MAX_ENCHANTMENTS;
	}

	// Follows the anvil: the enchantment has to apply to the target, not conflict with anything present, equal levels combine into the next one and the result is clamped to the max level
	@NotNull
	public static Map<Enchantment, Integer> merge(ItemStack target, Map<Enchantment, Integer> current, Map<Enchantment, Integer> incoming) {
		Map<Enchantment, Integer> merged = new LinkedHashMap<>(current);
		int distinct = current.size();
		for (Map.Entry<Enchantment, Integer> entry : incoming.entrySet()) {
			Enchantment enchantment = entry.getKey();
			if (!canApply(target, enchantment) || !isCompatible(merged.keySet(), enchantment)) {
				continue;
			}

			int existing = merged.getOrDefault(enchantment, 0);
			int incomingLevel = entry.getValue();
			int level = existing == incomingLevel ? incomingLevel + 1 : Math.max(incomingLevel, existing);
			level = Math.min(level, enchantment.getMaxLevel());
			if (level <= existing) {
				continue;
			} else if (existing == 0) {
				if (distinct >= MAX_ENCHANTMENTS) {
					continue;
				}
				distinct++;
			}
			merged.put(enchantment, level);
		}
		return merged;
	}

	public static boolean isCompatible(Iterable<Enchantment> present, Enchantment enchantment) {
		for (Enchantment other : present) {
			if (other != enchantment && !enchantment.isCompatibleWith(other)) {
				return false;
			}
		}
		return true;
	}

	public static boolean canApply(ItemStack target, Enchantment enchantment) {
		Item item = target.getItem();
		if (item instanceof ItemMekaTana) {
			return AllowedEnchantments.TANA.contains(enchantment);
		} else if (item instanceof ItemMekaBow) {
			return AllowedEnchantments.BOW.contains(enchantment);
		} else if (item instanceof ItemMekaGun || item instanceof ItemMekaRifle) {
			return AllowedEnchantments.MELEE.contains(enchantment);
		}
		return false;
	}

	// Mirrors the 1.21.1 enchantable item tags: all weapons count as swords, the tana also as a sharp weapon and fire aspect target, the bow as a bow and crossbow
	private static final class AllowedEnchantments {
		private static final Set<Enchantment> MELEE = Set.of(Enchantments.KNOCKBACK, Enchantments.MOB_LOOTING, Enchantments.SWEEPING_EDGE);
		private static final Set<Enchantment> TANA = union(MELEE, Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS, Enchantments.FIRE_ASPECT);
		private static final Set<Enchantment> BOW = union(MELEE, Enchantments.POWER_ARROWS, Enchantments.PUNCH_ARROWS, Enchantments.FLAMING_ARROWS, Enchantments.INFINITY_ARROWS,
				Enchantments.MULTISHOT, Enchantments.PIERCING, Enchantments.QUICK_CHARGE);

		private static Set<Enchantment> union(Set<Enchantment> base, Enchantment... extra) {
			Set<Enchantment> result = new HashSet<>(base);
			Collections.addAll(result, extra);
			return Set.copyOf(result);
		}
	}
}

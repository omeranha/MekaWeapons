package meranha.mekaweapons.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.item.MekanismItemContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.ItemEnchantmentInfuser;
import meranha.mekaweapons.items.modules.EnchantmentUnit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.jetbrains.annotations.NotNull;

// The two slots only live while the GUI is open and are handed back on close. Their contents are mirrored onto the infuser stack to recover them after a crash.
public class EnchantmentInfuserContainer extends MekanismItemContainer {

	public static final int BOOK_SLOT_X = 26;
	public static final int WEAPON_SLOT_X = 134;
	public static final int SLOT_Y = 31;

	private InfuserSlot bookSlot;
	private InfuserSlot weaponSlot;
	private boolean loading;

	public EnchantmentInfuserContainer(int id, Inventory inv, InteractionHand hand, ItemStack stack) {
		super(MekaWeapons.ENCHANTMENT_INFUSER_CONTAINER, id, inv, hand, stack);
	}

	@Override
	protected void addSlots() {
		super.addSlots();
		bookSlot = new InfuserSlot(EnchantmentUnit::isEnchantmentSource, this::persist, BOOK_SLOT_X, SLOT_Y);
		bookSlot.setSlotType(ContainerSlotType.INPUT);
		weaponSlot = new InfuserSlot(EnchantmentUnit::canReceiveEnchantments, this::persist, WEAPON_SLOT_X, SLOT_Y);
		weaponSlot.setSlotType(ContainerSlotType.INPUT);
		addSlot(bookSlot.createContainerSlot());
		addSlot(weaponSlot.createContainerSlot());
		restore();
	}

	private void restore() {
		InfuserContents contents = InfuserContents.get(getInfuserStack());
		if (contents.isEmpty()) {
			return;
		}
		loading = true;
		bookSlot.restore(contents.book().copy());
		weaponSlot.restore(contents.weapon().copy());
		loading = false;
	}

	private void persist() {
		if (loading || bookSlot == null || weaponSlot == null || inv.player.level().isClientSide()) {
			return;
		}
		ItemStack infuser = getInfuserStack();
		if (infuser.isEmpty()) {
			return;
		}
		InfuserContents.set(infuser, new InfuserContents(bookSlot.getStack().copy(), weaponSlot.getStack().copy()));
	}

	private ItemStack getInfuserStack() {
		ItemStack held = inv.player.getItemInHand(hand);
		return held.getItem() instanceof ItemEnchantmentInfuser ? held : stack;
	}

	@Override
	protected int getInventoryYOffset() {
		return 128;
	}

	public InteractionHand getHand() {
		return hand;
	}

	public ItemStack getBookStack() {
		return bookSlot == null ? ItemStack.EMPTY : bookSlot.getStack();
	}

	public ItemStack getWeaponStack() {
		return weaponSlot == null ? ItemStack.EMPTY : weaponSlot.getStack();
	}

	// Sorted so a row in the GUI refers to the same entry on both sides
	public List<StoredEnchantment> getStored() {
		Map<Enchantment, Integer> stored = EnchantmentUnit.getInfused(getWeaponStack());
		List<StoredEnchantment> list = new ArrayList<>(stored.size());
		stored.forEach((enchantment, level) -> {
			ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
			if (id != null) {
				list.add(new StoredEnchantment(enchantment, level, id));
			}
		});
		list.sort(Comparator.comparing(entry -> entry.id().toString()));
		return list;
	}

	public InfuseStatus getStatus() {
		ItemStack weapon = getWeaponStack();
		if (weapon.isEmpty()) {
			return InfuseStatus.NO_WEAPON;
		}
		ItemStack book = getBookStack();
		if (book.isEmpty()) {
			return InfuseStatus.NO_BOOK;
		}

		Map<Enchantment, Integer> incoming = EnchantmentUnit.readEnchantments(book);
		Map<Enchantment, Integer> current = EnchantmentUnit.getInfused(weapon);
		boolean anyApplicable = false;
		boolean anyCompatible = false;
		boolean anyNew = false;
		for (Enchantment enchantment : incoming.keySet()) {
			if (!EnchantmentUnit.canApply(weapon, enchantment)) {
				continue;
			}
			anyApplicable = true;
			if (!EnchantmentUnit.isCompatible(current.keySet(), enchantment)) {
				continue;
			}
			anyCompatible = true;
			if (!current.containsKey(enchantment)) {
				anyNew = true;
			}
		}

		if (!anyApplicable) {
			return InfuseStatus.NOT_SUPPORTED;
		} else if (!anyCompatible) {
			return InfuseStatus.INCOMPATIBLE;
		} else if (!EnchantmentUnit.merge(weapon, current, incoming).equals(current)) {
			return InfuseStatus.READY;
		} else if (anyNew && EnchantmentUnit.isFull(weapon)) {
			return InfuseStatus.FULL;
		}
		return InfuseStatus.NOTHING_NEW;
	}

	public boolean canInfuse() {
		return getStatus() == InfuseStatus.READY;
	}

	public void infuse() {
		if (!canInfuse()) {
			return;
		}

		ItemStack weapon = weaponSlot.getStack();
		Map<Enchantment, Integer> result = EnchantmentUnit.merge(weapon, EnchantmentUnit.getInfused(weapon), EnchantmentUnit.readEnchantments(bookSlot.getStack()));
		if (apply(weapon, result)) {
			bookSlot.shrinkStack(1, Action.EXECUTE);
		}
	}

	public void removeEnchantment(Player player, ResourceLocation id) {
		ItemStack weapon = getWeaponStack();
		if (weapon.isEmpty()) {
			return;
		}

		Map<Enchantment, Integer> current = EnchantmentUnit.getInfused(weapon);
		Enchantment enchantment = BuiltInRegistries.ENCHANTMENT.get(id);
		Integer level = enchantment == null ? null : current.get(enchantment);
		if (level == null) {
			return;
		}

		Map<Enchantment, Integer> remaining = new LinkedHashMap<>(current);
		remaining.remove(enchantment);
		if (!apply(weapon, remaining)) {
			return;
		}

		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(enchantment, level));
		giveToPlayer(player, book);
	}

	private boolean apply(ItemStack weapon, Map<Enchantment, Integer> enchantments) {
		if (!EnchantmentUnit.setInfused(weapon, enchantments)) {
			return false;
		}
		weaponSlot.setStack(weapon);
		return true;
	}

	@Override
	public void removed(@NotNull Player player) {
		super.removed(player);
		if (!player.level().isClientSide()) {
			returnToPlayer(player, bookSlot);
			returnToPlayer(player, weaponSlot);
			persist();
		}
	}

	private void returnToPlayer(Player player, BasicInventorySlot slot) {
		if (slot == null) {
			return;
		}
		ItemStack contents = slot.getStack().copy();
		if (!contents.isEmpty()) {
			slot.setEmpty();
			giveToPlayer(player, contents);
		}
	}

	private void giveToPlayer(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false);
		}
	}

	public record StoredEnchantment(Enchantment enchantment, int level, ResourceLocation id) {
	}

	public enum InfuseStatus {
		NO_WEAPON,
		NO_BOOK,
		NOT_SUPPORTED,
		INCOMPATIBLE,
		FULL,
		NOTHING_NEW,
		READY
	}

	private static class InfuserSlot extends BasicInventorySlot {

		InfuserSlot(Predicate<ItemStack> validator, IContentsListener listener, int x, int y) {
			super(BasicInventorySlot.alwaysTrueBi, BasicInventorySlot.alwaysTrueBi, validator, listener, x, y);
		}

		// Unchecked so the items come back even if the slot would no longer accept them
		void restore(ItemStack stack) {
			setStackUnchecked(stack);
		}
	}
}

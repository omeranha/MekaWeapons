package meranha.mekaweapons.client;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mekanism.api.gear.IModule;
import mekanism.api.gear.config.ModuleConfig;
import mekanism.common.inventory.container.item.MekanismItemContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.ItemEnchantmentInfuser;
import meranha.mekaweapons.items.modules.EnchantmentUnit;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

/**
 * Container for the Enchantment Infuser. The two slots are intentionally transient: they only live as long as the GUI is
 * open and their contents are handed back to the player on close, so nothing has to be persisted onto the item.
 */
public class EnchantmentInfuserContainer extends MekanismItemContainer {

	public static final int BOOK_SLOT_X = 26;
	public static final int WEAPON_SLOT_X = 134;
	public static final int SLOT_Y = 31;

	private BasicInventorySlot bookSlot;
	private BasicInventorySlot weaponSlot;
	private boolean loading;

	public EnchantmentInfuserContainer(int id, Inventory inv, InteractionHand hand, ItemAccess itemAccess) {
		super(MekaWeapons.ENCHANTMENT_INFUSER_CONTAINER, id, inv, hand, itemAccess);
	}

	@Override
	protected void addSlots(Player player) {
		super.addSlots(player);
		bookSlot = BasicInventorySlot.at(resource -> EnchantmentUnit.isEnchantmentSource(resource.toStack(1)), this::persist, BOOK_SLOT_X, SLOT_Y, Slot.Section.CONTAINER);
		bookSlot.setSlotType(ContainerSlotType.INPUT);
		weaponSlot = BasicInventorySlot.at(resource -> EnchantmentUnit.canReceiveEnchantments(resource.toStack(1)), this::persist, WEAPON_SLOT_X, SLOT_Y, Slot.Section.CONTAINER);
		weaponSlot.setSlotType(ContainerSlotType.INPUT);
		addSlot(bookSlot.createContainerSlot(player));
		addSlot(weaponSlot.createContainerSlot(player));
		restore();
	}

	/**
	 * Pulls anything the infuser was holding back into the slots. This is what recovers items after a crash, where
	 * {@link #removed(Player)} never ran.
	 */
	private void restore() {
		InfuserContents contents = getInfuserStack().get(MekaWeapons.INFUSER_CONTENTS.get());
		if (contents == null || contents.isEmpty()) {
			return;
		}
		loading = true;
		setContents(bookSlot, contents.book().copy());
		setContents(weaponSlot, contents.weapon().copy());
		loading = false;
	}

	/**
	 * Mirrors the slot contents onto the infuser stack, so they are saved with the player's inventory.
	 */
	private void persist() {
		if (loading || bookSlot == null || weaponSlot == null || inv.player.level().isClientSide()) {
			return;
		}
		ItemStack infuser = getInfuserStack();
		if (infuser.isEmpty()) {
			return;
		}

		InfuserContents contents = new InfuserContents(getBookStack().copy(), getWeaponStack().copy());
		if (contents.isEmpty()) {
			infuser.remove(MekaWeapons.INFUSER_CONTENTS.get());
		} else {
			infuser.set(MekaWeapons.INFUSER_CONTENTS.get(), contents);
		}
	}

	private ItemStack getInfuserStack() {
		ItemStack held = inv.player.getItemInHand(hand);
		return held.getItem() instanceof ItemEnchantmentInfuser ? held : ItemStack.EMPTY;
	}

	private static void setContents(BasicInventorySlot slot, ItemStack stack) {
		if (stack.isEmpty()) {
			slot.setContents(ItemResource.EMPTY, 0, null);
		} else {
			slot.setContents(ItemResource.of(stack), stack.getCount(), null);
		}
	}

	@Override
	protected int getInventoryYOffset() {
		return 128;
	}

	public InteractionHand getHand() {
		return hand;
	}

	public ItemStack getBookStack() {
		return bookSlot == null ? ItemStack.EMPTY : bookSlot.asItemStack();
	}

	public ItemStack getWeaponStack() {
		return weaponSlot == null ? ItemStack.EMPTY : weaponSlot.asItemStack();
	}

	/**
	 * Stored enchantments in a stable order, so a row in the GUI always refers to the same entry on both sides.
	 */
	public List<StoredEnchantment> getStored() {
		ItemEnchantments stored = EnchantmentUnit.getInfused(getWeaponStack());
		List<StoredEnchantment> list = new ArrayList<>(stored.size());
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : stored.entrySet()) {
			int level = entry.getIntValue();
			entry.getKey().unwrapKey().ifPresent(key -> list.add(new StoredEnchantment(entry.getKey(), level, key.identifier())));
		}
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

		ItemEnchantments incoming = EnchantmentUnit.readEnchantments(book);
		ItemEnchantments current = EnchantmentUnit.getInfused(weapon);
		boolean anyApplicable = false;
		boolean anyCompatible = false;
		boolean anyNew = false;
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : incoming.entrySet()) {
			Holder<Enchantment> enchantment = entry.getKey();
			if (!EnchantmentUnit.canApply(weapon, enchantment)) {
				continue;
			}
			anyApplicable = true;
			if (!EnchantmentUnit.isCompatible(current.keySet(), enchantment)) {
				continue;
			}
			anyCompatible = true;
			if (current.getLevel(enchantment) == 0) {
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

	/**
	 * Server side: moves the book's applicable enchantments into the weapon's Enchantment Unit and consumes the book.
	 */
	public void infuse(Player player) {
		if (!canInfuse()) {
			return;
		}

		ItemStack weapon = getWeaponStack();
		ModuleTarget target = resolve(weapon);
		if (target == null) {
			return;
		}

		ItemEnchantments result = EnchantmentUnit.merge(weapon, target.config().get(), EnchantmentUnit.readEnchantments(getBookStack()));
		apply(player, target, result);
		ItemStack book = getBookStack();
		book.shrink(1);
		setContents(bookSlot, book);
	}

	/**
	 * Server side: strips a single enchantment off the unit and hands it back to the player as an enchanted book.
	 */
	public void removeEnchantment(Player player, Identifier id) {
		ItemStack weapon = getWeaponStack();
		if (weapon.isEmpty()) {
			return;
		}
		ModuleTarget target = resolve(weapon);
		if (target == null) {
			return;
		}

		ItemEnchantments current = target.config().get();
		Holder<Enchantment> enchantment = null;
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : current.entrySet()) {
			if (entry.getKey().unwrapKey().filter(key -> key.identifier().equals(id)).isPresent()) {
				enchantment = entry.getKey();
				break;
			}
		}
		if (enchantment == null) {
			return;
		}

		int level = current.getLevel(enchantment);
		ItemEnchantments.Mutable remaining = new ItemEnchantments.Mutable(current);
		remaining.set(enchantment, 0);
		apply(player, target, remaining.toImmutable());

		ItemEnchantments.Mutable onBook = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		onBook.set(enchantment, level);
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		book.set(DataComponents.STORED_ENCHANTMENTS, onBook.toImmutable());
		giveToPlayer(player, book);
	}

	@Nullable
	private ModuleTarget resolve(ItemStack weapon) {
		IModule<EnchantmentUnit> module = EnchantmentUnit.getModule(weapon);
		if (module == null) {
			return null;
		}
		ModuleConfig<ItemEnchantments> config = module.getConfig(EnchantmentUnit.ENCHANTMENTS);
		return config == null ? null : new ModuleTarget(module, config);
	}

	private void apply(Player player, ModuleTarget target, ItemEnchantments enchantments) {
		target.module().replaceModuleConfig(player.registryAccess(), weaponSlot.asItemAccess(), null, target.config().with(enchantments));
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (!player.level().isClientSide()) {
			returnToPlayer(player, bookSlot);
			returnToPlayer(player, weaponSlot);
			//Slots are empty now, so this clears the persisted copy
			persist();
		}
	}

	private void returnToPlayer(Player player, @Nullable BasicInventorySlot slot) {
		if (slot == null) {
			return;
		}
		ItemStack contents = slot.asItemStack();
		if (!contents.isEmpty()) {
			setContents(slot, ItemStack.EMPTY);
			giveToPlayer(player, contents);
		}
	}

	private void giveToPlayer(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack) && player.level() instanceof ServerLevel level) {
			player.spawnAtLocation(level, stack);
		}
	}

	public record StoredEnchantment(Holder<Enchantment> enchantment, int level, Identifier id) {
	}

	private record ModuleTarget(IModule<EnchantmentUnit> module, ModuleConfig<ItemEnchantments> config) {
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
}

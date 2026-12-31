package meranha.mekaweapons.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.energy.IStrictEnergyHandler;
import mekanism.api.math.FloatingLong;
import mekanism.api.security.ISecurityUtils;
import mekanism.api.text.EnumColor;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.ItemCapabilityWrapper.ItemCapability;
import mekanism.common.capabilities.security.item.ItemStackOwnerObject;
import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.integration.curios.CuriosIntegration;
import mekanism.common.integration.energy.EnergyCompatUtils;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.item.MekanismItemContainer;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.item.CapabilityItem;
import mekanism.common.item.interfaces.IGuiItem;
import mekanism.common.lib.frequency.Frequency;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.lib.frequency.IFrequencyItem;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.SecurityUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

public class ItemMagnetizer extends CapabilityItem implements IFrequencyItem, IGuiItem, MekanismItemContainer.IItemContainerTracker, IModuleContainerItem {
	public static final String SETTINGS_TAG = "Settings";
	public static final String RENDER_GUN = "RenderGun";
	public static final String RENDER_BOW = "RenderBow";
	public static final String RENDER_KATANA = "RenderKatana";
	public static final String RENDER_RIFLE = "RenderRifle";

	private record ChargeTarget(IStrictEnergyHandler handler, long wanted) {
	}

	public ItemMagnetizer(Properties properties) {
		super(properties.rarity(Rarity.RARE).stacksTo(1));
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, Level world, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
		ISecurityUtils.INSTANCE.addSecurityTooltip(stack, tooltip);
		MekanismUtils.addFrequencyItemTooltip(stack, tooltip);
		tooltip.add(WeaponsLang.MAGNETIZER.translateColored(EnumColor.WHITE));
	}

	@Override
	public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
		if (level.isClientSide() || !(entity instanceof Player player)) {
			return;
		}

		Frequency frequency = getFrequency(stack);
		if (frequency == null || frequency.getType() != FrequencyType.INVENTORY) {
			return;
		}

		IEnergyContainer frequencyContainer = ((InventoryFrequency) frequency).storedEnergy;
		long available = Math.min(MekaWeapons.general.wirelessChargerEnergyRate.get().longValue(), frequencyContainer.getEnergy().longValue());
		if (available <= 0) {
			return;
		}

		List<ChargeTarget> targets = new ArrayList<>();
		for (List<ItemStack> compartment : List.of(player.getInventory().items, player.getInventory().armor, player.getInventory().offhand)) {
			for (ItemStack inventorySlot : compartment) {
				collectChargeTarget(targets, inventorySlot, available);
			}
		}

		if (Mekanism.hooks.CuriosLoaded) {
			Optional<? extends IItemHandler> curiosInventory = CuriosIntegration.getCuriosInventory(player);
			if (curiosInventory.isPresent()) {
				IItemHandler handler = curiosInventory.get();
				for (int slot = 0, slots = handler.getSlots(); slot < slots; slot++) {
					collectChargeTarget(targets, handler.getStackInSlot(slot), available);
				}
			}
		}

		if (targets.isEmpty()) {
			return;
		}

		double totalWanted = 0;
		for (ChargeTarget target : targets) {
			totalWanted += target.wanted();
		}

		if (totalWanted <= 0) {
			return;
		}

		long remainingBudget = available;
		for (int i = 0; i < targets.size() && remainingBudget > 0; i++) {
			ChargeTarget target = targets.get(i);
			long allocation;
			if (i == targets.size() - 1) {
				allocation = remainingBudget;
			} else {
				allocation = Math.min(target.wanted(), (long) (available * (target.wanted() / totalWanted)));
			}
			long unused = charge(frequencyContainer, target.handler(), allocation);
			remainingBudget = remainingBudget - allocation + unused;
		}
	}

	private void collectChargeTarget(List<ChargeTarget> targets, ItemStack stack, long maxTransfer) {
		if (stack.isEmpty()) {
			return;
		}

		IStrictEnergyHandler handler = EnergyCompatUtils.getStrictEnergyHandler(stack);
		if (handler == null) {
			return;
		}

		long remainder = handler.insertEnergy(FloatingLong.create(maxTransfer), Action.SIMULATE).longValue();
		long wanted = maxTransfer - remainder;
		if (wanted > 0) {
			targets.add(new ChargeTarget(handler, wanted));
		}
	}

	private long charge(IEnergyContainer energyContainer, IStrictEnergyHandler handler, long amount) {
		if (amount <= 0) {
			return amount;
		}

		long remaining = handler.insertEnergy(FloatingLong.create(amount), Action.SIMULATE).longValue();
		if (remaining == amount) {
			return amount;
		}

		FloatingLong extracted = energyContainer.extract(FloatingLong.create(amount - remaining), Action.EXECUTE, AutomationType.MANUAL);
		long leftover = handler.insertEnergy(extracted, Action.EXECUTE).longValue();
		return remaining + leftover;
	}

	@Override
	public FrequencyType<?> getFrequencyType() {
		return FrequencyType.INVENTORY;
	}

	@NotNull
	@Override
	public InteractionResultHolder<ItemStack> use(@NotNull Level world, @NotNull Player player, @NotNull InteractionHand hand) {
		return SecurityUtils.get().claimOrOpenGui(world, player, hand, getContainerType()::tryOpenGui);
	}

	@Override
	public ContainerTypeRegistryObject<?> getContainerType() {
		return MekaWeapons.MAGNETIZER_CONTAINER;
	}

	@Override
	protected void gatherCapabilities(List<ItemCapability> capabilities, ItemStack stack, CompoundTag nbt) {
		capabilities.add(new ItemStackOwnerObject());
		super.gatherCapabilities(capabilities, stack, nbt);
	}

	public boolean getRenderValue(ItemStack stack, String tag) {
		CompoundTag settings = stack.getTagElement(SETTINGS_TAG);
		return settings == null || !settings.contains(tag) || settings.getBoolean(tag);
	}

	@Override
	public void addContainerTrackers(MekanismContainer container, ItemStack stack) {
		container.track(SyncableBoolean.create(() -> getRenderValue(stack, RENDER_KATANA), value -> stack.getOrCreateTagElement(SETTINGS_TAG).putBoolean(RENDER_KATANA, value)));
		container.track(SyncableBoolean.create(() -> getRenderValue(stack, RENDER_BOW), value -> stack.getOrCreateTagElement(SETTINGS_TAG).putBoolean(RENDER_BOW, value)));
		container.track(SyncableBoolean.create(() -> getRenderValue(stack, RENDER_GUN), value -> stack.getOrCreateTagElement(SETTINGS_TAG).putBoolean(RENDER_GUN, value)));
		container.track(SyncableBoolean.create(() -> getRenderValue(stack, RENDER_RIFLE), value -> stack.getOrCreateTagElement(SETTINGS_TAG).putBoolean(RENDER_RIFLE, value)));
	}
}

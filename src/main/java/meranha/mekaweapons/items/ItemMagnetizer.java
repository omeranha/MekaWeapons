package meranha.mekaweapons.items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.math.MathUtils;
import mekanism.api.security.IItemSecurityUtils;
import mekanism.api.text.EnumColor;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.ICapabilityAware;
import mekanism.common.capabilities.proxy.AutomatedEnergyHandler;
import mekanism.common.capabilities.security.OwnerObject;
import mekanism.common.component.FrequencyAware;
import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.item.interfaces.IGuiItem;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.lib.frequency.IFrequencyItem;
import mekanism.common.lib.security.ItemSecurityUtils;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.util.EnergyUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

public class ItemMagnetizer extends Item implements IFrequencyItem, IGuiItem, ICapabilityAware, IModuleContainerItem {
	private record ChargeTarget(EnergyHandler handler, int wanted) {}

	public ItemMagnetizer(Properties properties) {
		super(IModuleHelper.INSTANCE.applyModuleContainerProperties(properties.rarity(Rarity.RARE).fireResistant().stacksTo(1)
				.component(MekaWeapons.TOGGLE_RENDER_MEKATANA, true)
				.component(MekaWeapons.TOGGLE_RENDER_MEKABOW, true)
				.component(MekaWeapons.TOGGLE_RENDER_MEKAGUN, true)
				.component(MekaWeapons.TOGGLE_RENDER_MEKARIFLE, true)));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		builder.accept(WeaponsLang.MAGNETIZER.translateColored(EnumColor.WHITE));
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (!(entity instanceof Player player)) {
			return;
		}

		FrequencyAware<InventoryFrequency> frequencyAware = stack.get(MekanismDataComponents.INVENTORY_FREQUENCY.get());
		InventoryFrequency frequency = frequencyAware == null ? null : frequencyAware.frequency().orElse(null);
		if (frequency == null) {
			return;
		}

		EnergyHandler source = AutomatedEnergyHandler.manual(frequency.getEnergyContainer());
		int available = Math.min(MathUtils.clampToInt(MekaWeapons.general.wirelessChargerEnergyRate.get()), source.getAmountAsInt());
		if (available <= 0) {
			return;
		}

		List<ChargeTarget> targets = new ArrayList<>();
		collectChargeTargets(targets, PlayerInventoryWrapper.of(player), available);
		if (Mekanism.hooks.curios.isLoaded()) {
			ResourceHandler<ItemResource> curios = Mekanism.hooks.getCuriosInventory(player);
			if (curios != null) {
				collectChargeTargets(targets, curios, available);
			}
		}

		long totalWanted = 0;
		for (ChargeTarget target : targets) {
			totalWanted += target.wanted();
		}
		if (totalWanted <= 0) {
			return;
		}

		try (Transaction transaction = Transaction.openRoot()) {
			int remainingBudget = available;
			for (int i = 0; i < targets.size() && remainingBudget > 0; i++) {
				ChargeTarget target = targets.get(i);
				int allocation = i == targets.size() - 1 ? remainingBudget : (int) Math.min(target.wanted(), available * ((double) target.wanted() / totalWanted));
				remainingBudget -= EnergyUtils.charge(source, target.handler(), Math.min(allocation, remainingBudget), transaction);
			}
			transaction.commit();
		}
	}

	private void collectChargeTargets(List<ChargeTarget> targets, ResourceHandler<ItemResource> inventory, int maxTransfer) {
		for (int slot = 0, slots = inventory.size(); slot < slots; slot++) {
			if (inventory.getResource(slot).isEmpty()) {
				continue;
			}

			EnergyHandler handler = Capabilities.ENERGY.getCapability(ItemAccess.forHandlerIndex(inventory, slot));
			if (handler == null) {
				continue;
			}

			try (Transaction simulation = Transaction.openRoot()) {
				int wanted = handler.insert(maxTransfer, simulation);
				if (wanted > 0) {
					targets.add(new ChargeTarget(handler, wanted));
				}
			}
		}
	}

	@Override
	public FrequencyType<?> getFrequencyType() {
		return FrequencyTypes.INVENTORY;
	}

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		return ItemSecurityUtils.get().claimOrOpenGui(world, player, hand, getContainerType()::tryOpenGui);
	}

	@Override
	public ContainerTypeRegistryObject<?> getContainerType() {
		return MekaWeapons.MAGNETIZER_CONTAINER;
	}

	@Override
	public void attachCapabilities(RegisterCapabilitiesEvent event) {
		event.registerItem(IItemSecurityUtils.INSTANCE.ownerCapability(), (_, itemAccess) -> new OwnerObject(itemAccess), this);
	}
}

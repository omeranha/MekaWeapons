package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import java.util.List;
import java.util.function.Consumer;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.component.containers.resource.AttachedResources;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.math.MathUtils;
import mekanism.api.text.EnumColor;
import mekanism.common.MekanismLang;
import mekanism.common.component.containers.type.ContainerType;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.ModuleContainer;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.lib.transaction.TransactionHelper;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import meranha.mekaweapons.items.modules.ChemicalArrowEffect;
import meranha.mekaweapons.items.modules.DrawSpeedUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

public class ItemMekaBow extends BowItem implements IRadialModuleContainerItem {
	private static final Identifier RADIAL_ID = MekaWeapons.rl("meka_bow");
	private static final float VANILLA_DRAW_TICKS = 20.0F;

	public ItemMekaBow(Properties properties) {
		super(IModuleHelper.INSTANCE.applyModuleContainerProperties(properties.rarity(Rarity.EPIC).fireResistant().stacksTo(1).enchantable(1)
				// The chemical tank only exists while the Chemical Arrows Unit is installed, so its tooltip is added by appendHoverText instead
				.delayedComponent(DataComponents.TOOLTIP_DISPLAY, _ -> TooltipDisplay.DEFAULT.withHidden(MekanismDataComponents.ATTACHED_CHEMICALS.get(), true))));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		AttachedResources<ChemicalResource> chemicals = stack.get(MekanismDataComponents.ATTACHED_CHEMICALS);
		if (chemicals != null && isModuleInstalled(stack, WeaponsModules.CHEMICALARROW_UNIT)) {
			ContainerType.CHEMICAL.addStoredResource(chemicals, builder, MekanismLang.NO_CHEMICAL, EnumColor.ORANGE, null, null, false, MekanismLang.STORED_CHEMICALS);
		}
	}

	@Override
	public void onDestroyed(ItemEntity item, DamageSource damageSource) {
		ModuleHelper.INSTANCE.dropModuleContainerContents(item, damageSource);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		super.inventoryTick(stack, level, entity, slot);
		if (entity instanceof Player player) {
			ModuleContainer container = ModuleHelper.get().getModuleContainer(stack);
			if (container != null) {
				try (Transaction transaction = Transaction.openRoot()) {
					ItemAccess itemAccess = ItemAccess.forStack(stack);
					for (Module<?> module : container.modules()) {
						module.tickServer(itemAccess, player, transaction);
					}
					transaction.commit();
				}
			}
		}
	}

	@Override
	public void adjustAttributes(ItemAttributeModifierEvent event) {
		long totalDamage = getTotalDamage(event.getItemStack());
		event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, totalDamage, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		IRadialModuleContainerItem.super.adjustAttributes(event);
	}

	@Override
	public void onUseTick(Level world, LivingEntity player, ItemStack stack, int timeLeft) {
		// ">=" instead of "==" because anything shortening the use duration can make the elapsed time skip over the draw time
		if (player.isAlive() && isModuleEnabled(stack, WeaponsModules.AUTOFIRE_UNIT) && getUseDuration(stack, player) - timeLeft >= getUseTick(stack)) {
			player.stopUsingItem();
			stack.releaseUsing(world, player, 0);
			player.startUsingItem(player.getUsedItemHand());
		}
	}

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		ItemStack bow = player.getItemInHand(hand);
		if (world.isClientSide() && !player.isCreative() && isEnergyInsufficient(bow)) {
			player.sendOverlayMessage(WeaponsLang.OUT_OF_ENERGY.translateColored(EnumColor.RED));
			return InteractionResult.FAIL;
		}

		boolean hasAmmo = !player.getProjectile(bow).isEmpty() || isModuleEnabled(bow, WeaponsModules.ARROWENERGY_UNIT);
		InteractionResult ret = EventHooks.onArrowNock(bow, world, player, hand, hasAmmo);
		if (ret != null) {
			return ret;
		} else if (!player.hasInfiniteMaterials() && !hasAmmo) {
			return InteractionResult.FAIL;
		}

		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean releaseUsing(ItemStack bow, Level world, LivingEntity entity, int timeLeft) {
		if (!(entity instanceof Player player) || (!player.isCreative() && isEnergyInsufficient(bow))) {
			return false;
		}

		ItemStack ammoStack = findAmmo(bow, player);
		if (ammoStack.isEmpty()) {
			return false;
		}

		int charge = EventHooks.onArrowLoose(bow, world, player, this.getUseDuration(bow, entity) - timeLeft);
		if (charge < 0) {
			return false;
		}

		// the Draw Speed Unit shortens the draw time, so the charge has to be scaled back to the vanilla draw time to keep full power shots
		float power = getPowerForTime(Math.round(charge * VANILLA_DRAW_TICKS / getUseTick(bow)));
		if (power < 0.1) {
			return false;
		}

		List<ItemStack> list = draw(bow, ammoStack, player);
		if (world instanceof ServerLevel serverLevel && !list.isEmpty()) {
			this.shoot(serverLevel, player, player.getUsedItemHand(), bow, list, power * 3.0F, 1.0F, power == 1.0F, null);
		}

		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F / (world.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
		player.awardStat(Stats.ITEM_USED.get(this));
		return true;
	}

	private ItemStack findAmmo(ItemStack bow, Player player) {
		ItemStack inventoryAmmo = player.getProjectile(bow);
		if (isModuleEnabled(bow, WeaponsModules.ARROWENERGY_UNIT)) {
			// A copy is drawn from, so the arrows in the inventory are kept while the arrow type is still respected.
			return inventoryAmmo.isEmpty() ? getDefaultCreativeAmmo(player, bow) : inventoryAmmo.copy();
		}
		return inventoryAmmo.isEmpty() && player.hasInfiniteMaterials() ? getDefaultCreativeAmmo(player, bow) : inventoryAmmo;
	}

	@Override
	protected void shoot(ServerLevel world, LivingEntity entity, InteractionHand hand, ItemStack bow, List<ItemStack> potentialAmmo, float velocity, float inaccuracy, boolean critical, @Nullable LivingEntity target) {
		if (!(entity instanceof Player player)) {
			return;
		}

		if (!player.isCreative()) {
			useEnergy(bow, getEnergyNeeded(bow));
		}
		super.shoot(world, entity, hand, bow, potentialAmmo, velocity, inaccuracy, critical, target);
	}

	@Override
	public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack) {
		long totalDamage = getFullDamage(weaponStack);
		MekaArrowEntity mekaArrow = new MekaArrowEntity(arrow.level(), arrow, projectileStack, weaponStack, MathUtils.clampToInt(totalDamage));
		mekaArrow.setChemicalEffect(consumeChemical(arrow.level(), weaponStack));
		return mekaArrow;
	}

	/**
	 * Drains one shot worth of chemical from the bow and returns the effect the arrow should apply, or null when the
	 * Chemical Arrows Unit is missing, disabled or out of chemical.
	 */
	@Nullable
	private ChemicalArrowEffect consumeChemical(Level level, ItemStack bow) {
		if (level.isClientSide() || !isModuleEnabled(bow, WeaponsModules.CHEMICALARROW_UNIT)) {
			return null;
		}

		IChemicalTank tank = getChemicalTank(bow);
		if (tank == null || tank.isEmpty()) {
			return null;
		}

		ChemicalArrowEffect effect = ChemicalArrowEffect.byResource(tank.resource());
		if (effect == null) {
			return null;
		}

		int usage = MathUtils.clampToInt(MekaWeapons.general.chemicalArrowsUsage.get());
		try (Transaction transaction = TransactionHelper.openTransactionSafe()) {
			if (tank.extract(tank.resource(), usage, transaction, AutomationType.MANUAL) < usage) {
				return null;
			}
			transaction.commit();
		}
		return effect;
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addHUDStrings(List<Component> list, Player player, ITEM instance, EquipmentSlot slotType) {
		IRadialModuleContainerItem.super.addHUDStrings(list, player, instance, slotType);
		if (!IModuleHelper.INSTANCE.isEnabled(instance, WeaponsModules.CHEMICALARROW_UNIT) || ContainerType.CHEMICAL.getContainerCount(instance.typeHolder().value()) == 0) {
			return;
		}

		IChemicalTank tank = ContainerType.CHEMICAL.createContainer(mekanism.common.util.ItemAccessUtils.sideEffectFreeAccess(instance, 1), 0);
		if (tank.isEmpty()) {
			list.add(WeaponsLang.CHEMICAL_ARROWS_EMPTY.translateColored(EnumColor.DARK_GRAY, EnumColor.RED, MekanismLang.NONE.translate()));
		} else {
			list.add(WeaponsLang.CHEMICAL_ARROWS.translateColored(EnumColor.DARK_GRAY, EnumColor.INDIGO, tank.resource(), EnumColor.AQUA, tank.amountAsLong()));
		}
	}

	@Override
	public int getEnchantmentLevel(ItemInstance instance, Holder<Enchantment> enchantment) {
		return Math.max(getModuleEnchantmentLevel(instance, enchantment), super.getEnchantmentLevel(instance, enchantment));
	}

	@Override
	public ItemEnchantments getAllEnchantments(ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup) {
		return mergeModuleEnchantments(stack, super.getAllEnchantments(stack, lookup));
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return ContainerType.ENERGY.isBarVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return ContainerType.ENERGY.getBarWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
		return oldStack.getItem() != newStack.getItem();
	}

	public float getUseTick(ItemStack stack) {
		float useTick = VANILLA_DRAW_TICKS;
		IModule<DrawSpeedUnit> drawSpeedUnit = getEnabledModule(stack, WeaponsModules.DRAWSPEED_UNIT);
		if (drawSpeedUnit != null) {
			useTick -= 5.0f * drawSpeedUnit.getCustomInstance().getDrawSpeed();
		}
		return Math.max(1.0F, useTick);
	}

	@Override
	public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaBowEnchantments.get() && super.supportsEnchantment(stack, enchantment);
	}

	@Override
	public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaBowEnchantments.get() && super.isPrimaryItemFor(stack, enchantment);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return false;
	}

	@Override
	public Identifier getRadialIdentifier() {
		return RADIAL_ID;
	}
}

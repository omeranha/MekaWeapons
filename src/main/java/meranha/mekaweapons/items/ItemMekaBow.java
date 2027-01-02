package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.IGasHandler.IMekanismGasHandler;
import mekanism.api.chemical.gas.IGasTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModule;
import mekanism.api.gear.ModuleData;
import mekanism.api.math.FloatingLong;
import mekanism.api.math.MathUtils;
import mekanism.api.radial.RadialData;
import mekanism.api.radial.mode.IRadialMode;
import mekanism.api.radial.mode.NestedRadialMode;
import mekanism.api.text.EnumColor;
import mekanism.api.text.TextComponentUtil;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.ItemCapabilityWrapper;
import mekanism.common.capabilities.chemical.item.ChemicalTankSpec;
import mekanism.common.capabilities.chemical.item.RateLimitMultiTankGasHandler;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.energy.item.RateLimitEnergyHandler;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.shared.ModuleEnergyUnit;
import mekanism.common.lib.radial.IGenericRadialModeItem;
import mekanism.common.lib.radial.data.NestingRadialData;
import mekanism.common.registries.MekanismGases;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.MekaWeaponsUtils;
import meranha.mekaweapons.client.WeaponsLang;
import meranha.mekaweapons.items.modules.ChemicalArrowEffect;
import meranha.mekaweapons.items.modules.DrawSpeedUnit;
import meranha.mekaweapons.items.modules.EnchantmentUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.ForgeEventFactory;

public class ItemMekaBow extends BowItem implements IModuleContainerItem, IGenericRadialModeItem {
	private static final ResourceLocation RADIAL_ID = MekaWeapons.rl("meka_bow");
	private static final float VANILLA_DRAW_TICKS = 20.0F;
	private static final float FULL_POWER_VELOCITY = 3.0F;
	private static final float[] SINGLE_SHOT_YAW_OFFSETS = {0.0F};
	private static final float[] MULTISHOT_YAW_OFFSETS = {0.0F, 10.0F, -10.0F};

	private final Map<Long, Multimap<Attribute, AttributeModifier>> attributeCache = new ConcurrentHashMap<>();
	private final List<ChemicalTankSpec<Gas>> chemicalTankSpecs = new ArrayList<>();

	public ItemMekaBow(@NotNull Properties properties) {
		super(properties.rarity(Rarity.EPIC).setNoRepair().stacksTo(1));
		chemicalTankSpecs.add(ChemicalTankSpec.<Gas>createFillOnly(MekaWeapons.general.chemicalArrowsTransferRate, MekaWeapons.general.chemicalArrowsCapacity,
				gas -> gas == MekanismGases.HYDROGEN.get() || gas == MekanismGases.SULFURIC_ACID.get() || gas == MekanismGases.HYDROGEN_CHLORIDE.get() || gas == MekanismGases.WATER_VAPOR.get(),
				stack -> hasModule(stack, WeaponsModules.CHEMICALARROW_UNIT)));
	}

	@Nullable
	public static IGasTank getGasTank(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		return stack.getCapability(Capabilities.GAS_HANDLER).resolve().map(handler -> handler instanceof IMekanismGasHandler mekanismHandler ? mekanismHandler.getChemicalTank(0, null) : null).orElse(null);
	}

	@Override
	public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
		super.inventoryTick(stack, level, entity, slotId, isSelected);
		if (!level.isClientSide() && entity instanceof Player player) {
			for (Module<?> module : getModules(stack)) {
				module.tick(player);
			}
		}
	}

	@Override
	public void addModuleDetails(@NotNull ItemStack stack, @NotNull List<Component> tooltip) {
		for (Module<?> module : getModules(stack)) {
			ModuleData<?> data = module.getData();
			if (module.getInstalledCount() > 1) {
				Component amount = MekanismLang.GENERIC_FRACTION.translate(module.getInstalledCount(), data.getMaxStackSize());
				tooltip.add(MekanismLang.GENERIC_WITH_PARENTHESIS.translateColored(EnumColor.GRAY, data, amount));
			} else {
				tooltip.add(TextComponentUtil.build(EnumColor.GRAY, data));
				if (module.getCustomInstance() instanceof EnchantmentUnit) {
					EnchantmentUnit.getInfused(stack).forEach((enchantment, level) -> tooltip.add(TextComponentUtil.build(EnumColor.DARK_GRAY, Component.literal(" ").append(enchantment.getFullname(level)))));
				}
			}
		}
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @Nullable Level world, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
		if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
			addModuleDetails(stack, tooltip);
			return;
		}

		StorageUtils.addStoredEnergy(stack, tooltip, true);
		if (isModuleInstalled(stack, WeaponsModules.CHEMICALARROW_UNIT)) {
			StorageUtils.addStoredGas(stack, tooltip, true, false);
		}
		tooltip.add(MekanismLang.HOLD_FOR_MODULES.translateColored(EnumColor.GRAY, EnumColor.INDIGO, MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
	}

	@NotNull
	@Override
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
		if (slot == EquipmentSlot.MAINHAND) {
			long totalDamage = getTotalDamage(stack);
			return attributeCache.computeIfAbsent(totalDamage, damage -> {
				ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
				builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", damage, Operation.ADDITION));
				return builder.build();
			});
		}
		return super.getAttributeModifiers(slot, stack);
	}

	@Override
	public void onUseTick(@NotNull Level world, @NotNull LivingEntity player, @NotNull ItemStack stack, int timeLeft) {
		// ">=" instead of "==" because anything shortening the use duration can make the elapsed time skip over the draw time
		if (player.isAlive() && isModuleEnabled(stack, WeaponsModules.AUTOFIRE_UNIT) && getUseDuration(stack) - timeLeft >= getUseTick(stack)) {
			player.stopUsingItem();
			stack.releaseUsing(world, player, 0);
			player.startUsingItem(player.getUsedItemHand());
		}
	}

	@NotNull
	@Override
	public InteractionResultHolder<ItemStack> use(@NotNull Level world, @NotNull Player player, @NotNull InteractionHand hand) {
		ItemStack bow = player.getItemInHand(hand);
		if (world.isClientSide && !player.isCreative() && isEnergyInsufficient(bow)) {
			player.displayClientMessage(WeaponsLang.OUT_OF_ENERGY.translateColored(EnumColor.RED), true);
			return InteractionResultHolder.fail(bow);
		}

		boolean hasAmmo = !player.getProjectile(bow).isEmpty() || isModuleEnabled(bow, WeaponsModules.ARROWENERGY_UNIT);
		InteractionResultHolder<ItemStack> ret = ForgeEventFactory.onArrowNock(bow, world, player, hand, hasAmmo);
		if (ret != null) {
			return ret;
		} else if (!player.getAbilities().instabuild && !hasAmmo) {
			return InteractionResultHolder.fail(bow);
		} else {
			player.startUsingItem(hand);
			return InteractionResultHolder.consume(bow);
		}
	}

	@Override
	public void releaseUsing(@NotNull ItemStack bow, @NotNull Level world, @NotNull LivingEntity entity, int timeLeft) {
		if (!(entity instanceof Player player) || (!player.isCreative() && isEnergyInsufficient(bow))) {
			return;
		}

		ItemStack ammoStack = findAmmo(bow, player);
		if (ammoStack.isEmpty()) {
			return;
		}

		int charge = ForgeEventFactory.onArrowLoose(bow, world, player, getUseDuration(bow) - timeLeft, true);
		if (charge < 0) {
			return;
		}

		// the Draw Speed Unit shortens the draw time, so the charge has to be scaled back to the vanilla draw time to keep full power shots
		float power = getPowerForTime(Math.round(charge * VANILLA_DRAW_TICKS / getUseTick(bow)));
		if (power < 0.1) {
			return;
		}

		boolean consumesAmmo = consumesAmmo(bow, ammoStack, player);
		if (!world.isClientSide) {
			shootArrow(world, player, bow, ammoStack, power, consumesAmmo);
		}

		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F / (world.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
		if (consumesAmmo) {
			ammoStack.shrink(1);
			if (ammoStack.isEmpty()) {
				player.getInventory().removeItem(ammoStack);
			}
		}
		player.awardStat(Stats.ITEM_USED.get(this));
	}

	private ItemStack findAmmo(ItemStack bow, Player player) {
		ItemStack inventoryAmmo = player.getProjectile(bow);
		if (isModuleEnabled(bow, WeaponsModules.ARROWENERGY_UNIT)) {
			// A copy is drawn from, so the arrows in the inventory are kept while the arrow type is still respected.
			return inventoryAmmo.isEmpty() ? new ItemStack(Items.ARROW) : inventoryAmmo.copy();
		}
		return inventoryAmmo.isEmpty() && player.getAbilities().instabuild ? new ItemStack(Items.ARROW) : inventoryAmmo;
	}

	private boolean consumesAmmo(ItemStack bow, ItemStack ammoStack, Player player) {
		if (player.getAbilities().instabuild || isModuleEnabled(bow, WeaponsModules.ARROWENERGY_UNIT)) {
			return false;
		}
		return !(ammoStack.getItem() instanceof ArrowItem arrowItem && arrowItem.isInfinite(ammoStack, bow, player));
	}

	private void shootArrow(Level world, Player player, ItemStack bow, ItemStack ammoStack, float power, boolean consumesAmmo) {
		IEnergyContainer energyContainer = StorageUtils.getEnergyContainer(bow, 0);
		if (!player.isCreative() && energyContainer != null) {
			energyContainer.extract(FloatingLong.create(getEnergyNeeded(bow)), Action.EXECUTE, AutomationType.MANUAL);
		}

		ArrowItem arrowItem = ammoStack.getItem() instanceof ArrowItem item ? item : (ArrowItem) Items.ARROW;
		int punchLevel = bow.getEnchantmentLevel(Enchantments.PUNCH_ARROWS);
		int pierceLevel = bow.getEnchantmentLevel(Enchantments.PIERCING);
		boolean flaming = bow.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0;
		boolean multishot = bow.getEnchantmentLevel(Enchantments.MULTISHOT) > 0;
		float[] yawOffsets = multishot ? MULTISHOT_YAW_OFFSETS : SINGLE_SHOT_YAW_OFFSETS;
		for (int i = 0; i < yawOffsets.length; i++) {
			AbstractArrow vanillaArrow = arrowItem.createArrow(world, ammoStack, player);
			MekaArrowEntity arrow = new MekaArrowEntity(world, vanillaArrow, ammoStack, bow, MathUtils.clampToInt(getFullDamage(bow)));
			arrow.setChemicalEffect(consumeChemical(bow));
			arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffsets[i], 0.0F, power * FULL_POWER_VELOCITY, 1.0F);
			if (power == 1.0F) {
				arrow.setCritArrow(true);
			}

			if (punchLevel > 0) {
				arrow.setKnockback(punchLevel);
			}
			if (pierceLevel > 0) {
				arrow.setPierceLevel((byte) pierceLevel);
			}
			if (flaming) {
				arrow.setSecondsOnFire(100);
			}
			if (!consumesAmmo || i > 0) {
				arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
			}

			world.addFreshEntity(arrow);
		}
	}

	@Nullable
	private ChemicalArrowEffect consumeChemical(ItemStack bow) {
		if (!isModuleEnabled(bow, WeaponsModules.CHEMICALARROW_UNIT)) {
			return null;
		}

		IGasTank tank = getGasTank(bow);
		if (tank == null || tank.isEmpty()) {
			return null;
		}

		ChemicalArrowEffect effect = ChemicalArrowEffect.byStack(tank.getStack());
		if (effect == null) {
			return null;
		}

		long usage = MekaWeapons.general.chemicalArrowsUsage.get();
		if (tank.extract(usage, Action.SIMULATE, AutomationType.MANUAL).getAmount() < usage) {
			return null;
		}

		tank.extract(usage, Action.EXECUTE, AutomationType.MANUAL);
		return effect;
	}

	@Override
	public void addHUDStrings(List<Component> list, Player player, ItemStack stack, EquipmentSlot slotType) {
		IModuleContainerItem.super.addHUDStrings(list, player, stack, slotType);
		IGasTank tank = getGasTank(stack);
		if (tank != null && isModuleEnabled(stack, WeaponsModules.CHEMICALARROW_UNIT)) {
			if (tank.isEmpty()) {
				list.add(WeaponsLang.CHEMICAL_ARROWS_EMPTY.translateColored(EnumColor.DARK_GRAY, EnumColor.RED, MekanismLang.NONE.translate()));
			} else {
				list.add(WeaponsLang.CHEMICAL_ARROWS.translateColored(EnumColor.DARK_GRAY, EnumColor.INDIGO, tank.getStack().getTextComponent(), EnumColor.AQUA, tank.getStored()));
			}
		}
	}

	@Override
	public int getEnchantmentLevel(@NotNull ItemStack stack, @NotNull Enchantment enchantment) {
		if (stack.isEmpty()) {
			return 0;
		}
		return MekaWeaponsUtils.getEnchantmentLevel(stack, enchantment, super.getEnchantmentLevel(stack, enchantment));
	}

	@Override
	public Map<Enchantment, Integer> getAllEnchantments(@NotNull ItemStack stack) {
		return MekaWeaponsUtils.getAllEnchantments(stack, super.getAllEnchantments(stack));
	}

	@Override
	public boolean shouldCauseReequipAnimation(@NotNull ItemStack oldStack, @NotNull ItemStack newStack, boolean slotChanged) {
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public boolean isBarVisible(@NotNull ItemStack stack) {
		return isEnergyBarVisible(stack);
	}

	@Override
	public int getBarWidth(@NotNull ItemStack stack) {
		return StorageUtils.getEnergyBarWidth(stack);
	}

	@Override
	public int getBarColor(@NotNull ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
		if (!MekaWeapons.general.isLoaded()) {
			return super.initCapabilities(stack, nbt);
		}
		return new ItemCapabilityWrapper(stack, RateLimitEnergyHandler.create(() -> getChargeRate(stack), () -> getMaxEnergy(stack), BasicEnergyContainer.manualOnly, BasicEnergyContainer.alwaysTrue),
				RateLimitMultiTankGasHandler.create(chemicalTankSpecs));
	}

	private FloatingLong getMaxEnergy(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaBowBaseEnergyCapacity.get() : module.getCustomInstance().getEnergyCapacity(module);
	}

	private FloatingLong getChargeRate(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaBowBaseChargeRate.get() : module.getCustomInstance().getChargeRate(module);
	}

	@Override
	public boolean shouldCauseBlockBreakReset(@NotNull ItemStack oldStack, @NotNull ItemStack newStack) {
		return oldStack.getItem() != newStack.getItem();
	}

	public float getUseTick(@NotNull ItemStack stack) {
		float useTick = VANILLA_DRAW_TICKS;
		IModule<DrawSpeedUnit> drawSpeedUnit = getEnabledModule(stack, WeaponsModules.DRAWSPEED_UNIT);
		if (drawSpeedUnit != null) {
			useTick -= 5.0F * drawSpeedUnit.getCustomInstance().getDrawSpeed();
		}
		return Math.max(1.0F, useTick);
	}

	@Override
	public boolean isEnchantable(@NotNull ItemStack stack) {
		return MekaWeapons.general.mekaBowEnchantments.get();
	}

	@Override
	public boolean isBookEnchantable(@NotNull ItemStack stack, @NotNull ItemStack book) {
		return MekaWeapons.general.mekaBowEnchantments.get();
	}

	@Override
	public boolean isFoil(@NotNull ItemStack stack) {
		return false;
	}

	@Override
	public boolean supportsSlotType(ItemStack stack, @NotNull EquipmentSlot slotType) {
		return IGenericRadialModeItem.super.supportsSlotType(stack, slotType) && getModules(stack).stream().anyMatch(Module::handlesAnyModeChange);
	}

	@Override
	public void changeMode(@NotNull Player player, @NotNull ItemStack stack, int shift, DisplayChange displayChange) {
		for (Module<?> module : getModules(stack)) {
			if (module.handlesModeChange()) {
				module.changeMode(player, stack, shift, displayChange);
				return;
			}
		}
	}

	@Nullable
	@Override
	public RadialData<?> getRadialData(ItemStack stack) {
		List<NestedRadialMode> nestedModes = new ArrayList<>();
		Consumer<NestedRadialMode> adder = nestedModes::add;
		for (Module<?> module : getModules(stack)) {
			if (module.handlesRadialModeChange()) {
				module.addRadialModes(stack, adder);
			}
		}
		if (nestedModes.isEmpty()) {
			return null;
		} else if (nestedModes.size() == 1) {
			return nestedModes.get(0).nestedData();
		}
		return new NestingRadialData(RADIAL_ID, nestedModes);
	}

	@Nullable
	@Override
	public <M extends IRadialMode> M getMode(ItemStack stack, RadialData<M> radialData) {
		for (Module<?> module : getModules(stack)) {
			if (module.handlesRadialModeChange()) {
				M mode = module.getMode(stack, radialData);
				if (mode != null) {
					return mode;
				}
			}
		}
		return null;
	}

	@Override
	public <M extends IRadialMode> void setMode(ItemStack stack, Player player, RadialData<M> radialData, M mode) {
		for (Module<?> module : getModules(stack)) {
			if (module.handlesRadialModeChange() && module.setMode(player, stack, radialData, mode)) {
				return;
			}
		}
	}

	@Nullable
	@Override
	public Component getScrollTextComponent(@NotNull ItemStack stack) {
		return getModules(stack).stream().filter(Module::handlesModeChange).findFirst().map(module -> module.getModeScrollComponent(stack)).orElse(null);
	}

	public List<ChemicalTankSpec<Gas>> getChemicalTankSpecs() {
		return chemicalTankSpecs;
	}
}

package meranha.mekaweapons.items;

import com.google.common.collect.Multimap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModule;
import mekanism.api.math.FloatingLong;
import mekanism.api.radial.RadialData;
import mekanism.api.radial.mode.IRadialMode;
import mekanism.api.radial.mode.NestedRadialMode;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.shared.ModuleEnergyUnit;
import mekanism.common.item.ItemEnergized;
import mekanism.common.lib.attribute.AttributeCache;
import mekanism.common.lib.radial.IGenericRadialModeItem;
import mekanism.common.lib.radial.data.NestingRadialData;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.MekaWeaponsUtils;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

public class ItemMekaRifle extends ItemEnergized implements IModuleContainerItem, IGenericRadialModeItem {
	private static final ResourceLocation RADIAL_ID = MekaWeapons.rl("meka_rifle");
	private static final String LAST_FIRE_TICK_TAG = "lastFireTick";
	private static final float BOLT_SCALE = 0.6F;
	private static final float BLAST_SCALE = 1.0F;
	private static final double MUZZLE_FORWARD = 1.0D;
	private static final double MUZZLE_SIDE = 0.35D;
	private static final double MUZZLE_DOWN = 0.25D;
	private static final double AIM_DISTANCE = 64.0D;

	private final Int2ObjectMap<AttributeCache> attributeCaches = new Int2ObjectOpenHashMap<>();

	public ItemMekaRifle(@NotNull Properties properties) {
		super(MekaWeapons.general.mekaRifleBaseChargeRate, MekaWeapons.general.mekaRifleBaseEnergyCapacity, properties.rarity(Rarity.EPIC).setNoRepair().stacksTo(1));
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
		if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
			addModuleDetails(stack, tooltip);
			return;
		}

		StorageUtils.addStoredEnergy(stack, tooltip, true);
		tooltip.add(MekanismLang.HOLD_FOR_MODULES.translateColored(EnumColor.GRAY, EnumColor.INDIGO, MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
	}

	@NotNull
	@Override
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
		if (slot == EquipmentSlot.MAINHAND) {
			long totalDamage = getTotalDamage(stack);
			return attributeCaches.computeIfAbsent((int) totalDamage, damage -> new AttributeCache(builder -> builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", totalDamage, AttributeModifier.Operation.ADDITION)), MekaWeapons.general.mekaRifleBaseDamage)).get();
		}
		return super.getAttributeModifiers(slot, stack);
	}

	@NotNull
	@Override
	public InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isCreative() && isEnergyInsufficient(stack)) {
			return InteractionResultHolder.fail(stack);
		}

		player.startUsingItem(hand);
		return InteractionResultHolder.fail(stack);
	}

	@Override
	public void onUseTick(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack stack, int remainingUseTicks) {
		if (level.isClientSide() || !(livingEntity instanceof Player player)) {
			return;
		}

		if (!player.isCreative() && isEnergyInsufficient(stack)) {
			player.releaseUsingItem();
			return;
		}

		long gameTime = level.getGameTime();
		if (gameTime - getLastFireTick(stack) < MekaWeapons.general.mekaRifleFireInterval.get()) {
			return;
		}

		setLastFireTick(stack, gameTime);
		fire(level, player, stack);
	}

	private void fire(Level level, Player player, ItemStack stack) {
		IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
		if (!player.isCreative() && energy != null) {
			energy.extract(FloatingLong.create(getEnergyNeeded(stack)), Action.EXECUTE, AutomationType.MANUAL);
		}

		int blastUnits = getEnabledModuleCount(stack, WeaponsModules.PLASMABLAST_UNIT);
		float blastRadius = blastUnits > 0 ? (float) (MekaWeapons.general.mekaRifleBlastRadius.get() + (blastUnits - 1) * MekaWeapons.general.mekaRifleBlastRadiusPerUnit.get()) : 0.0F;
		PlasmaShellEntity shell = new PlasmaShellEntity(level, player, getFullDamage(stack), blastRadius, blastUnits > 0 ? BLAST_SCALE : BOLT_SCALE);
		Vec3 muzzle = getMuzzlePosition(level, player);
		Vec3 direction = getAimPoint(level, player).subtract(muzzle);
		shell.setPos(muzzle);
		shell.shoot(direction.x, direction.y, direction.z, (float) MekaWeapons.general.mekaRifleShellSpeed.get(), 0.0F);
		level.addFreshEntity(shell);

		PlasmaSounds.playFire(level, player);
		player.awardStat(Stats.ITEM_USED.get(this));
	}

	// Shells start next to the hand instead of at the eyes, and aim at the crosshair target, so they never fill the screen.
	private static Vec3 getMuzzlePosition(Level level, Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
		Vec3 up = right.cross(look).normalize();
		double handSign = (player.getUsedItemHand() == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT) ? 1.0D : -1.0D;
		Vec3 muzzle = eye.add(look.scale(MUZZLE_FORWARD)).add(right.scale(MUZZLE_SIDE * handSign)).add(up.scale(-MUZZLE_DOWN));
		return level.clip(new ClipContext(eye, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS ? muzzle : eye;
	}

	private static Vec3 getAimPoint(Level level, Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(AIM_DISTANCE));
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
	}

	private static long getLastFireTick(ItemStack stack) {
		return stack.getOrCreateTag().getLong(LAST_FIRE_TICK_TAG);
	}

	private static void setLastFireTick(ItemStack stack, long tick) {
		stack.getOrCreateTag().putLong(LAST_FIRE_TICK_TAG, tick);
	}

	@Override
	public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
		if (stack.isEmpty()) {
			return 0;
		}
		return MekaWeaponsUtils.getEnchantmentLevel(stack, enchantment, super.getEnchantmentLevel(stack, enchantment));
	}

	@Override
	public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
		return MekaWeaponsUtils.getAllEnchantments(stack, super.getAllEnchantments(stack));
	}

	@Override
	public boolean isBarVisible(@NotNull ItemStack stack) {
		return isEnergyBarVisible(stack);
	}

	@Override
	public int getBarColor(@NotNull ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public boolean isFoil(@NotNull ItemStack stack) {
		return false;
	}

	@Override
	public int getUseDuration(@NotNull ItemStack stack) {
		return 72000;
	}

	@NotNull
	@Override
	public UseAnim getUseAnimation(@NotNull ItemStack stack) {
		return UseAnim.NONE;
	}

	@Override
	public boolean isEnchantable(@NotNull ItemStack stack) {
		return MekaWeapons.general.mekaRifleEnchantments.get();
	}

	@Override
	public boolean isBookEnchantable(@NotNull ItemStack stack, @NotNull ItemStack book) {
		return MekaWeapons.general.mekaRifleEnchantments.get();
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
	public Component getScrollTextComponent(@NotNull ItemStack stack) {
		return getModules(stack).stream().filter(Module::handlesModeChange).findFirst().map(module -> module.getModeScrollComponent(stack)).orElse(null);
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

	@Override
	protected FloatingLong getMaxEnergy(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaRifleBaseEnergyCapacity.get() : module.getCustomInstance().getEnergyCapacity(module);
	}

	@Override
	protected FloatingLong getChargeRate(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaRifleBaseChargeRate.get() : module.getCustomInstance().getChargeRate(module);
	}
}

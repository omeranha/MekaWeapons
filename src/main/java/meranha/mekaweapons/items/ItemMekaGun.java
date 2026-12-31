package meranha.mekaweapons.items;

import com.google.common.collect.Multimap;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModule;
import mekanism.api.lasers.ILaserDissipation;
import mekanism.api.math.FloatingLong;
import mekanism.api.radial.RadialData;
import mekanism.api.radial.mode.IRadialMode;
import mekanism.api.radial.mode.NestedRadialMode;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.content.gear.IModuleContainerItem;
import mekanism.common.content.gear.Module;
import mekanism.common.content.gear.shared.ModuleEnergyUnit;
import mekanism.common.item.ItemEnergized;
import mekanism.common.lib.attribute.AttributeCache;
import mekanism.common.lib.radial.IGenericRadialModeItem;
import mekanism.common.lib.radial.data.NestingRadialData;
import mekanism.common.registries.MekanismDamageTypes;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.MekaWeaponsUtils;
import meranha.mekaweapons.client.WeaponsLang;
import meranha.mekaweapons.items.modules.AdvancedAttackAmplificationUnit;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

public class ItemMekaGun extends ItemEnergized implements IModuleContainerItem, IGenericRadialModeItem {
	public record LaserHit(@Nullable LivingEntity entity, Vec3 hitPosition) {}

	private static final ResourceLocation RADIAL_ID = MekaWeapons.rl("meka_gun");
	private static final double MUZZLE_SIDE_OFFSET = 0.02D;
	private static final double MUZZLE_FORWARD_OFFSET = 0.05D;
	private static final double MUZZLE_DOWN_OFFSET = -0.02D;
	private static final double MIN_BEAM_LENGTH = 0.35D;
	private static final float LASER_RADIUS = 0.1F;
	private static final String HEAT_TAG = "heat";
	private static final String LAST_FIRE_TICK_TAG = "lastFireTick";

	private final Int2ObjectMap<AttributeCache> attributeCaches = new Int2ObjectArrayMap<>(AdvancedAttackAmplificationUnit.AttackDamage.values().length - 2);

	public ItemMekaGun(@NotNull Properties properties) {
		super(MekaWeapons.general.mekaGunBaseChargeRate, MekaWeapons.general.mekaGunBaseEnergyCapacity, properties.rarity(Rarity.EPIC).setNoRepair().stacksTo(1));
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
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
			return attributeCaches.computeIfAbsent((int) totalDamage, damage -> new AttributeCache(builder -> builder.put(Attributes.ATTACK_DAMAGE,
					new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", totalDamage, AttributeModifier.Operation.ADDITION)), MekaWeapons.general.mekaGunBaseDamage)).get();
		}
		return super.getAttributeModifiers(slot, stack);
	}

	@NotNull
	@Override
	public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isCreative() && isEnergyInsufficient(stack)) {
			if (level.isClientSide()) {
				player.displayClientMessage(WeaponsLang.OUT_OF_ENERGY.translateColored(EnumColor.RED), true);
			}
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

		int heat = getHeat(stack);
		if ((!player.isCreative() && isEnergyInsufficient(stack)) || heat >= MekaWeapons.general.mekaGunMaxHeat.get()) {
			player.releaseUsingItem();
			return;
		}

		long gameTime = level.getGameTime();
		if (gameTime - getLastFireTick(stack) < MekaWeapons.general.mekaGunFireInterval.get()) {
			return;
		}

		IEnergyContainer energy = StorageUtils.getEnergyContainer(stack, 0);
		if (!player.isCreative() && energy != null) {
			energy.extract(FloatingLong.create(getEnergyNeeded(stack)), Action.EXECUTE, AutomationType.MANUAL);
		}

		setHeat(stack, heat + MekaWeapons.general.mekaGunHeatPerShot.get());
		setLastFireTick(stack, gameTime);

		LaserHit hit = traceLaser(level, player, 1.0F);
		if (hit.entity() != null) {
			damageLaserHit(level, player, stack, hit.entity());
		}
	}

	public static boolean isFiring(LivingEntity entity) {
		return entity.isAlive() && entity.isUsingItem() && entity.getUseItem().getItem() instanceof ItemMekaGun;
	}

	public static Vec3 getMuzzlePosition(@NotNull Player player, float partialTick) {
		Vec3 look = player.getViewVector(partialTick).normalize();
		Vec3 eye = player.getEyePosition(partialTick);
		double mainHandSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;
		double handSign = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? mainHandSign : -mainHandSign;
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();

		Vec3 up = right.cross(look).normalize();
		return eye.add(right.scale(MUZZLE_SIDE_OFFSET * handSign)).add(look.scale(MUZZLE_FORWARD_OFFSET)).add(up.scale(MUZZLE_DOWN_OFFSET));
	}

	public static LaserHit traceLaser(@NotNull Level level, @NotNull Player player, float partialTick) {
		Vec3 look = player.getViewVector(partialTick).normalize();
		Vec3 eye = player.getEyePosition(partialTick);
		Vec3 from = getMuzzlePosition(player, partialTick);

		Vec3 aimEnd = eye.add(look.scale(MekaWeapons.general.mekaGunBeamLength.get()));
		BlockHitResult blockHitResult = level.clip(new ClipContext(eye, aimEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		Vec3 to = blockHitResult.getType() != HitResult.Type.MISS ? blockHitResult.getLocation() : aimEnd;
		if (to.subtract(from).length() < MIN_BEAM_LENGTH) {
			to = from.add(look.scale(MIN_BEAM_LENGTH));
		}
		return traceLaser(level, player, from, to);
	}

	private static LaserHit traceLaser(Level level, Player owner, Vec3 from, Vec3 to) {
		Vec3 beam = to.subtract(from);
		double length = beam.length();
		if (length < 1e-6) {
			return new LaserHit(null, to);
		}

		Vec3 dir = beam.normalize();
		LivingEntity closest = null;
		double closestDistance = Double.MAX_VALUE;
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getLaserBox(from, to, LASER_RADIUS))) {
			if (!isEntityHit(from, dir, length, entity, LASER_RADIUS)) {
				continue;
			}

			if (entity instanceof Player player && (!owner.canHarmPlayer(player) || player == owner)) {
				continue;
			}

			Vec3 pos = entity.position();
			double distance = (pos.x - from.x) * dir.x + (pos.y - from.y) * dir.y + (pos.z - from.z) * dir.z;
			if (distance < closestDistance) {
				closestDistance = distance;
				closest = entity;
			}
		}

		if (closest == null) {
			return new LaserHit(null, to);
		}
		return new LaserHit(closest, projectPoint(from, dir, closest.position()));
	}

	private void damageLaserHit(Level level, Player shooter, ItemStack stack, LivingEntity target) {
		// The shooter is both the direct and the causing entity so kills credit the player (XP, player-only drops) and the weapon's enchantments, such as Looting, apply.
		DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MekanismDamageTypes.LASER.key()), shooter, shooter);
		if (target.isInvulnerable() || target.isInvulnerableTo(source)) {
			return;
		}

		float damage = getFullDamage(stack);
		float remainingDamage = damage;
		double dissipation = 0;
		double refraction = 0;
		for (ItemStack armor : target.getArmorSlots()) {
			ILaserDissipation laser = armor.getCapability(Capabilities.LASER_DISSIPATION).resolve().orElse(null);
			if (laser == null) {
				continue;
			}

			dissipation += laser.getDissipationPercent();
			refraction += laser.getRefractionPercent();
		}

		dissipation = Math.min(dissipation, 1);
		remainingDamage *= (float) (1 - dissipation);
		if (remainingDamage <= 0) {
			return;
		}

		refraction = Math.min(refraction, 1);
		damage = (float) (remainingDamage * (1 - refraction));
		if (damage <= 0) {
			return;
		}

		if (!target.fireImmune()) {
			target.setSecondsOnFire((int) damage);
		}
		if (target.hurt(source, damage)) {
			EnchantmentHelper.doPostDamageEffects(shooter, target);
			// The laser damage type has no knockback of its own, so the Knockback enchantment is applied by hand.
			int knockback = stack.getEnchantmentLevel(Enchantments.KNOCKBACK);
			if (knockback > 0) {
				target.knockback(knockback * 0.5, shooter.getX() - target.getX(), shooter.getZ() - target.getZ());
			}
		}
	}

	@Override
	public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
		if (level.isClientSide || !(entity instanceof Player)) {
			return;
		}

		int coolingUnits = getEnabledModuleCount(stack, WeaponsModules.COOLING_UNIT);
		int cooldownDelay = Math.max(1, MekaWeapons.general.mekaGunCooldownDelayTicks.get() - coolingUnits * MekaWeapons.general.mekaGunCoolingDelayReduction.get());
		long gameTime = level.getGameTime();
		if (gameTime - getLastFireTick(stack) < cooldownDelay || gameTime % 20 != 0) {
			return;
		}

		int heat = getHeat(stack);
		if (heat > 0) {
			int heatLoss = MekaWeapons.general.mekaGunHeatLossPerSecond.get() + coolingUnits * MekaWeapons.general.mekaGunCoolingHeatLossBonus.get();
			setHeat(stack, heat - heatLoss);
		}
	}

	private static AABB getLaserBox(Vec3 from, Vec3 to, float radius) {
		double dx = to.x - from.x;
		double dy = to.y - from.y;
		double dz = to.z - from.z;
		double lengthSq = dx * dx + dy * dy + dz * dz;
		if (lengthSq < 1.0E-12) {
			return new AABB(from, to);
		}

		double invLength = 1.0 / Math.sqrt(lengthSq);
		return new AABB(from, to).inflate((1.0 - Math.abs(dx * invLength)) * radius, (1.0 - Math.abs(dy * invLength)) * radius, (1.0 - Math.abs(dz * invLength)) * radius);
	}

	private static Vec3 projectPoint(Vec3 from, Vec3 dir, Vec3 point) {
		Vec3 toPoint = point.subtract(from);
		double t = toPoint.dot(dir);
		return from.add(dir.scale(t));
	}

	private static boolean isEntityHit(Vec3 from, Vec3 dir, double length, Entity entity, double radius) {
		AABB box = entity.getBoundingBox();

		double centerX = (box.minX + box.maxX) * 0.5;
		double centerY = (box.minY + box.maxY) * 0.5;
		double centerZ = (box.minZ + box.maxZ) * 0.5;
		double t = (centerX - from.x) * dir.x + (centerY - from.y) * dir.y + (centerZ - from.z) * dir.z;

		if (t < 0 || t > length) {
			return false;
		}

		double closestX = from.x + dir.x * t;
		double closestY = from.y + dir.y * t;
		double closestZ = from.z + dir.z * t;
		double dx = 0;
		if (closestX < box.minX) {
			dx = box.minX - closestX;
		} else if (closestX > box.maxX) {
			dx = closestX - box.maxX;
		}

		double dy = 0;
		if (closestY < box.minY) {
			dy = box.minY - closestY;
		} else if (closestY > box.maxY) {
			dy = closestY - box.maxY;
		}

		double dz = 0;
		if (closestZ < box.minZ) {
			dz = box.minZ - closestZ;
		} else if (closestZ > box.maxZ) {
			dz = closestZ - box.maxZ;
		}
		return dx * dx + dy * dy + dz * dz <= radius * radius;
	}

	@Override
	public void addHUDStrings(List<Component> list, Player player, ItemStack stack, EquipmentSlot slotType) {
		list.add(WeaponsLang.HEAT.translateColored(EnumColor.WHITE, getHeat(stack) + "%"));
	}

	@Override
	public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
		return MekaWeaponsUtils.getEnchantmentLevel(stack, enchantment, super.getEnchantmentLevel(stack, enchantment));
	}

	@Override
	public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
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
	public int getBarColor(@NotNull ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public boolean isFoil(@NotNull ItemStack stack) {
		return false;
	}

	private static int getHeat(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? 0 : tag.getInt(HEAT_TAG);
	}

	private static void setHeat(ItemStack stack, int value) {
		stack.getOrCreateTag().putInt(HEAT_TAG, Mth.clamp(value, 0, MekaWeapons.general.mekaGunMaxHeat.get()));
	}

	private static long getLastFireTick(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? 0L : tag.getLong(LAST_FIRE_TICK_TAG);
	}

	private static void setLastFireTick(ItemStack stack, long tick) {
		stack.getOrCreateTag().putLong(LAST_FIRE_TICK_TAG, tick);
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
		return MekaWeapons.general.mekaGunEnchantments.get();
	}

	@Override
	public boolean isBookEnchantable(@NotNull ItemStack stack, @NotNull ItemStack book) {
		return MekaWeapons.general.mekaGunEnchantments.get();
	}

	@Override
	protected FloatingLong getMaxEnergy(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaGunBaseEnergyCapacity.get() : module.getCustomInstance().getEnergyCapacity(module);
	}

	@Override
	protected FloatingLong getChargeRate(ItemStack stack) {
		IModule<ModuleEnergyUnit> module = getModule(stack, MekanismModules.ENERGY_UNIT);
		return module == null ? MekaWeapons.general.mekaGunBaseChargeRate.get() : module.getCustomInstance().getChargeRate(module);
	}

	@Nullable
	@Override
	public Component getScrollTextComponent(@NotNull ItemStack stack) {
		return getModules(stack).stream().filter(Module::handlesModeChange).findFirst().map(module -> module.getModeScrollComponent(stack)).orElse(null);
	}

	@Override
	public boolean supportsSlotType(ItemStack stack, @NotNull EquipmentSlot slotType) {
		return IGenericRadialModeItem.super.supportsSlotType(stack, slotType) && getModules(stack).stream().anyMatch(Module::handlesAnyModeChange);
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
	public void changeMode(@NotNull Player player, @NotNull ItemStack stack, int shift, DisplayChange displayChange) {
		for (Module<?> module : getModules(stack)) {
			if (module.handlesModeChange()) {
				module.changeMode(player, stack, shift, displayChange);
				return;
			}
		}
	}
}
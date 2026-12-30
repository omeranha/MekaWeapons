package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import java.util.List;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.lasers.ILaserDissipation;
import mekanism.api.text.EnumColor;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.item.ItemEnergized;
import mekanism.common.registries.MekanismDamageTypes;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.jspecify.annotations.Nullable;

public class ItemMekaGun extends ItemEnergized implements IRadialModuleContainerItem {
	public record LaserHit(@Nullable LivingEntity entity, Vec3 hitPosition) {}

	private static final Identifier RADIAL_ID = MekaWeapons.rl("meka_gun");
	private static final double MUZZLE_SIDE_OFFSET = 0.02D;
	private static final double MUZZLE_FORWARD_OFFSET = 0.05D;
	private static final double MUZZLE_DOWN_OFFSET = -0.02D;
	private static final double MIN_BEAM_LENGTH = 0.35D;
	private static final float LASER_RADIUS = 0.1F;

	public ItemMekaGun(Properties properties) {
		super(IModuleHelper.INSTANCE.applyModuleContainerProperties(properties.rarity(Rarity.EPIC).fireResistant().stacksTo(1).enchantable(1)));
	}

	@Override
	public void onDestroyed(ItemEntity item, DamageSource damageSource) {
		ModuleHelper.INSTANCE.dropModuleContainerContents(item, damageSource);
	}

	@Override
	public void adjustAttributes(ItemAttributeModifierEvent event) {
		long totalDamage = getTotalDamage(event.getItemStack());
		event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, totalDamage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		IRadialModuleContainerItem.super.adjustAttributes(event);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isCreative() && isEnergyInsufficient(stack)) {
			if (level.isClientSide()) {
				player.sendOverlayMessage(WeaponsLang.OUT_OF_ENERGY.translateColored(EnumColor.RED));
			}
			return InteractionResult.FAIL;
		}

		player.startUsingItem(hand);
		return InteractionResult.FAIL;
	}

	@Override
	public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseTicks) {
		// The laser beam is rendered client side from the synced item use state, so all the firing logic stays on the server.
		if (!(level instanceof ServerLevel serverLevel) || !(livingEntity instanceof Player player)) {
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

		if (!player.isCreative()) {
			useEnergy(stack, getEnergyNeeded(stack));
		}

		setHeat(stack, heat + MekaWeapons.general.mekaGunHeatPerShot.get());
		setLastFireTick(stack, gameTime);

		LaserHit hit = traceLaser(level, player, 1.0F);
		if (hit.entity() != null) {
			damageLaserHit(serverLevel, player, stack, hit.entity());
		}
	}

	/**
	 * Whether the entity is currently firing a Meka-Gun. The item use state is synced to every client, so this drives
	 * the beam and the laser sound without any extra packets.
	 */
	public static boolean isFiring(LivingEntity entity) {
		return entity.isAlive() && entity.isUsingItem() && entity.getUseItem().getItem() instanceof ItemMekaGun;
	}

	/**
	 * Position the beam is emitted from, slightly offset from the eyes towards the hand holding the gun.
	 */
	public static Vec3 getMuzzlePosition(Player player, float partialTick) {
		Vec3 look = player.getViewVector(partialTick).normalize();
		Vec3 eye = player.getEyePosition(partialTick);
		double mainHandSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;
		double handSign = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? mainHandSign : -mainHandSign;
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();

		Vec3 up = right.cross(look).normalize();
		return eye.add(right.scale(MUZZLE_SIDE_OFFSET * handSign)).add(look.scale(MUZZLE_FORWARD_OFFSET)).add(up.scale(MUZZLE_DOWN_OFFSET));
	}

	/**
	 * Traces the beam from the muzzle up to the first block or living entity in the way.
	 */
	public static LaserHit traceLaser(Level level, Player player, float partialTick) {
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

	private void damageLaserHit(ServerLevel level, Player shooter, ItemStack stack, LivingEntity target) {
		// The shooter is both the direct and the causing entity so kills credit the player (XP, player-only drops) and the weapon's enchantments, such as Looting, apply.
		DamageSource source = MekanismDamageTypes.LASER.source(level.registryAccess(), shooter, shooter);
		if (target.isInvulnerable() || target.isInvulnerableTo(level, source)) {
			return;
		}

		float damage = getFullDamage(stack);
		float remainingDamage = damage;
		double dissipation = 0;
		double refraction = 0;
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (!slot.isArmor()) {
				continue;
			}

			ILaserDissipation laser = target.getItemBySlot(slot).getCapability(Capabilities.LASER_DISSIPATION);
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
			target.igniteForSeconds((int) damage);
		}
		if (target.hurtServer(level, source, damage)) {
			EnchantmentHelper.doPostAttackEffects(level, target, source);
			// The laser damage type has no knockback of its own, so the Knockback enchantment is applied by hand.
			float knockback = EnchantmentHelper.modifyKnockback(level, stack, target, source, 0.0F);
			if (knockback > 0) {
				target.knockback(knockback * 0.5, shooter.getX() - target.getX(), shooter.getZ() - target.getZ(), source, damage);
			}
		}
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (!(entity instanceof Player)) {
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
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addHUDStrings(List<Component> list, Player player, ITEM instance, EquipmentSlot slotType) {
		IRadialModuleContainerItem.super.addHUDStrings(list, player, instance, slotType);
		list.add(WeaponsLang.HEAT.translateColored(EnumColor.WHITE, instance.getOrDefault(MekaWeapons.HEAT.get(), 0) + "%"));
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
	public int getBarColor(ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return false;
	}

	@Override
	public Identifier getRadialIdentifier() {
		return RADIAL_ID;
	}

	private static int getHeat(ItemStack stack) {
		return stack.getOrDefault(MekaWeapons.HEAT.get(), 0);
	}

	private static void setHeat(ItemStack stack, int value) {
		stack.set(MekaWeapons.HEAT.get(), Math.clamp(value, 0, MekaWeapons.general.mekaGunMaxHeat.get()));
	}

	private static long getLastFireTick(ItemStack stack) {
		return stack.getOrDefault(MekaWeapons.LAST_FIRE_TICK.get(), 0L);
	}

	private static void setLastFireTick(ItemStack stack, long tick) {
		stack.set(MekaWeapons.LAST_FIRE_TICK.get(), tick);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
	}

	@Override
	public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaGunEnchantments.get() && super.supportsEnchantment(stack, enchantment);
	}

	@Override
	public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaGunEnchantments.get() && super.isPrimaryItemFor(stack, enchantment);
	}
}

package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import mekanism.api.gear.IModuleHelper;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.item.ItemEnergized;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

public class ItemMekaRifle extends ItemEnergized implements IRadialModuleContainerItem {
	private static final Identifier RADIAL_ID = MekaWeapons.rl("meka_rifle");
	private static final float BOLT_SCALE = 0.6F;
	private static final float BLAST_SCALE = 1.0F;
	private static final double MUZZLE_FORWARD = 1.0D;
	private static final double MUZZLE_SIDE = 0.35D;
	private static final double MUZZLE_DOWN = 0.25D;
	private static final double AIM_DISTANCE = 64.0D;

	public ItemMekaRifle(Properties properties) {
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
			return InteractionResult.FAIL;
		}

		player.startUsingItem(hand);
		return InteractionResult.FAIL;
	}

	@Override
	public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseTicks) {
		if (!(level instanceof ServerLevel serverLevel) || !(livingEntity instanceof Player player)) {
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
		fire(serverLevel, player, stack);
	}

	private void fire(ServerLevel level, Player player, ItemStack stack) {
		if (!player.isCreative()) {
			useEnergy(stack, getEnergyNeeded(stack));
		}

		int blastUnits = getEnabledModuleCount(stack, WeaponsModules.PLASMABLAST_UNIT);
		float blastRadius = blastUnits > 0 ? (float) (MekaWeapons.general.mekaRifleBlastRadius.get() + (blastUnits - 1) * MekaWeapons.general.mekaRifleBlastRadiusPerUnit.get()) : 0.0F;
		PlasmaShellEntity shell = new PlasmaShellEntity(level, player, stack.copy(), getFullDamage(stack), blastRadius, blastUnits > 0 ? BLAST_SCALE : BOLT_SCALE);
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
		return stack.getOrDefault(MekaWeapons.LAST_FIRE_TICK.get(), 0L);
	}

	private static void setLastFireTick(ItemStack stack, long tick) {
		stack.set(MekaWeapons.LAST_FIRE_TICK.get(), tick);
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
		return MekaWeapons.general.mekaRifleEnchantments.get() && super.supportsEnchantment(stack, enchantment);
	}

	@Override
	public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaRifleEnchantments.get() && super.isPrimaryItemFor(stack, enchantment);
	}
}

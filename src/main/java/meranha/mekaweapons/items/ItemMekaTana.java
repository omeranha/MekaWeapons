package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import mekanism.api.event.MekanismTeleportEvent;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.text.EnumColor;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.content.gear.mekatool.ModuleTeleportationUnit;
import mekanism.common.item.ItemEnergized;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_client.PacketPortalFX;
import mekanism.common.registries.MekanismModules;
import mekanism.common.util.ItemAccessUtils;
import mekanism.common.util.MekanismUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;

public class ItemMekaTana extends ItemEnergized implements IRadialModuleContainerItem {
	private static final Identifier RADIAL_ID = MekaWeapons.rl("meka_tana");

	public ItemMekaTana(Properties properties) {
		super(IModuleHelper.INSTANCE.applyModuleContainerProperties(properties.rarity(Rarity.EPIC).fireResistant().stacksTo(1).enchantable(1).component(DataComponents.WEAPON, new Weapon(0))));
	}

	@Override
	public void onDestroyed(ItemEntity item, DamageSource damageSource) {
		ModuleHelper.INSTANCE.dropModuleContainerContents(item, damageSource);
	}

	@Override
	public boolean canPerformAction(ItemInstance instance, ItemAbility itemAbility) {
		if (IModuleHelper.INSTANCE.isEnabled(instance, WeaponsModules.SWEEPING_UNIT)) {
			return itemAbility == ItemAbilities.SWORD_SWEEP;
		}
		return false;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker instanceof Player player && !player.isCreative()) {
			useEnergy(stack, getEnergyNeeded(stack));
		}
	}

	@Override
	public void adjustAttributes(ItemAttributeModifierEvent event) {
		long totalDamage = getTotalDamage(event.getItemStack());
		event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, totalDamage, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		event.replaceModifier(Attributes.SWEEPING_DAMAGE_RATIO, new AttributeModifier(Attributes.SWEEPING_DAMAGE_RATIO.unwrapKey().orElseThrow().identifier(), (double) totalDamage / 2, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		event.replaceModifier(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, MekaWeapons.general.mekaTanaAttackSpeed.get(), Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		IRadialModuleContainerItem.super.adjustAttributes(event);
	}

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		if (world.isClientSide()) {
			return InteractionResult.PASS;
		}

		ItemStack stack = player.getItemInHand(hand);
		IModule<ModuleTeleportationUnit> module = getEnabledModule(stack, MekanismModules.TELEPORTATION_UNIT);
		if (module == null || !(player.pick(MekaWeapons.general.mekaTanaMaxTeleportReach.get(), 1, false) instanceof BlockHitResult result)) {
			return InteractionResult.PASS;
		} else if (module.getCustomInstance().requiresBlockTarget() && result.getType() == HitResult.Type.MISS) {
			return InteractionResult.PASS;
		}

		BlockPos pos = result.getBlockPos();
		double distance = player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
		BlockState state1 = world.getBlockState(pos.above());
		BlockState state2 = world.getBlockState(pos.above(2));
		if (!((state1.isAir() || MekanismUtils.isLiquidBlock(state1.getBlock())) && (state2.isAir() || MekanismUtils.isLiquidBlock(state2.getBlock()))) || distance < 5) {
			return InteractionResult.PASS;
		}

		long energyNeeded = (long) Math.ceil(MekaWeapons.general.mekaTanaTeleportUsage.get() * (distance / 10D));
		if (getStoredEnergy(stack) < energyNeeded) {
			player.sendOverlayMessage(WeaponsLang.OUT_OF_ENERGY.translateColored(EnumColor.RED));
			return InteractionResult.FAIL;
		}

		double targetX = pos.getX() + 0.5;
		double targetY = pos.getY() + 1.5;
		double targetZ = pos.getZ() + 0.5;

		ItemAccess itemAccess = ItemAccessUtils.playerHandAccess(player, hand);
		MekanismTeleportEvent.MekaTool event = new MekanismTeleportEvent.MekaTool(player, (ServerLevel) world, targetX, targetY, targetZ, itemAccess, result);
		if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
			return InteractionResult.FAIL;
		}

		useEnergy(stack, energyNeeded);
		if (player.isPassenger()) {
			player.dismountTo(targetX, targetY, targetZ);
		} else {
			player.teleportTo(targetX, targetY, targetZ);
		}

		player.resetFallDistance();
		PacketUtils.sendToAllTracking(new PacketPortalFX(pos.above()), world, pos);
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
		return InteractionResult.SUCCESS_SERVER;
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
	public int getBarColor(ItemStack stack) {
		return getBarCustomColor(stack);
	}

	@Override
	public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaTanaEnchantments.get() && super.supportsEnchantment(stack, enchantment);
	}

	@Override
	public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
		return MekaWeapons.general.mekaTanaEnchantments.get() && super.isPrimaryItemFor(stack, enchantment);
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

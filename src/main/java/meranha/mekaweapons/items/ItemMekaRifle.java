package meranha.mekaweapons.items;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.text.EnumColor;
import mekanism.client.key.MekKeyHandler;
import mekanism.client.key.MekanismKeyHandler;
import mekanism.common.MekanismLang;
import mekanism.common.content.gear.IRadialModuleContainerItem;
import mekanism.common.content.gear.ModuleHelper;
import mekanism.common.item.ItemEnergized;
import mekanism.common.util.StorageUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

public class ItemMekaRifle extends ItemEnergized implements IRadialModuleContainerItem {
    private static final ResourceLocation RADIAL_ID = MekaWeapons.rl("meka_rifle");
    private static final float BOLT_SCALE = 0.6F;
    private static final float BLAST_SCALE = 1.0F;
    private static final double MUZZLE_FORWARD = 1.0D;
    private static final double MUZZLE_SIDE = 0.35D;
    private static final double MUZZLE_DOWN = 0.25D;
    private static final double AIM_DISTANCE = 64.0D;

    public ItemMekaRifle(Properties properties) {
        super(IModuleHelper.INSTANCE.applyModuleContainerProperties(properties.rarity(Rarity.EPIC).setNoRepair().stacksTo(1)));
    }

    @Override
    public void onDestroyed(@NotNull ItemEntity item, @NotNull DamageSource damageSource) {
        ModuleHelper.INSTANCE.dropModuleContainerContents(item, damageSource);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (MekKeyHandler.isKeyPressed(MekanismKeyHandler.detailsKey)) {
            addModuleDetails(stack, tooltip);
            return;
        }

        StorageUtils.addStoredEnergy(stack, tooltip, true);
        tooltip.add(MekanismLang.HOLD_FOR_MODULES.translateColored(EnumColor.GRAY, EnumColor.INDIGO, MekanismKeyHandler.detailsKey.getTranslatedKeyMessage()));
    }

    @Override
    public void adjustAttributes(@NotNull ItemAttributeModifierEvent event) {
        long totalDamage = getTotalDamage(event.getItemStack());
        event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, totalDamage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        IRadialModuleContainerItem.super.adjustAttributes(event);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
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
            energy.extract(getEnergyNeeded(stack), Action.EXECUTE, AutomationType.MANUAL);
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
        return stack.getOrDefault(MekaWeapons.LAST_FIRE_TICK, 0L);
    }

    private static void setLastFireTick(ItemStack stack, long tick) {
        stack.set(MekaWeapons.LAST_FIRE_TICK, tick);
    }

    @Override
    public @NotNull ItemEnchantments getAllEnchantments(@NotNull ItemStack stack, @NotNull HolderLookup.RegistryLookup<Enchantment> lookup) {
        return mergeModuleEnchantments(stack, super.getAllEnchantments(stack, lookup));
    }

    @Override
    public boolean shouldCauseReequipAnimation(@NotNull ItemStack oldStack, @NotNull ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return getBarCustomColor(stack);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return false;
    }

    public ResourceLocation getRadialIdentifier() {
        return RADIAL_ID;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 72000;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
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
}

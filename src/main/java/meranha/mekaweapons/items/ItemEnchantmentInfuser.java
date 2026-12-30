package meranha.mekaweapons.items;

import java.util.function.Consumer;
import mekanism.api.text.EnumColor;
import mekanism.common.item.interfaces.IGuiItem;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.InfuserContents;
import meranha.mekaweapons.client.WeaponsLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Handheld station that transfers the enchantments of an enchanted book into the Enchantment Unit installed on a
 * weapon.
 */
public class ItemEnchantmentInfuser extends Item implements IGuiItem {

	public ItemEnchantmentInfuser(Properties properties) {
		super(properties.rarity(Rarity.RARE).fireResistant().stacksTo(1));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		builder.accept(WeaponsLang.INFUSER.translateColored(EnumColor.WHITE));
		InfuserContents contents = stack.get(MekaWeapons.INFUSER_CONTENTS.get());
		if (contents != null && !contents.isEmpty()) {
			builder.accept(WeaponsLang.INFUSER_HOLDING.translateColored(EnumColor.YELLOW));
			for (ItemStack held : contents.nonEmpty()) {
				builder.accept(Component.literal(held.getCount() + "x ").append(held.getHoverName()).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	@Override
	public void onDestroyed(ItemEntity item, DamageSource damageSource) {
		InfuserContents contents = item.getItem().get(MekaWeapons.INFUSER_CONTENTS.get());
		if (contents != null && !contents.isEmpty()) {
			ItemUtils.onContainerDestroyed(item, contents.nonEmpty().stream());
		}
	}

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			getContainerType().tryOpenGui(serverPlayer, hand);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public ContainerTypeRegistryObject<?> getContainerType() {
		return MekaWeapons.ENCHANTMENT_INFUSER_CONTAINER;
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		//Stashing items writes a component onto the held stack, which would otherwise flicker the held item
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}
}

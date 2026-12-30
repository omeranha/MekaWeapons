package meranha.mekaweapons.client;

import com.mojang.serialization.MapCodec;
import meranha.mekaweapons.items.ItemMekaBow;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Draw progress of the Meka-Bow between zero and one. Unlike vanilla's use duration property it takes the shorter draw time of the Draw Speed
 * Unit into account.
 */
public record BowPullProperty() implements RangeSelectItemModelProperty {
	public static final BowPullProperty INSTANCE = new BowPullProperty();

	@Override
	public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		LivingEntity entity = owner == null ? null : owner.asLivingEntity();
		if (entity != null && entity.getUseItem() == stack && stack.getItem() instanceof ItemMekaBow bow) {
			return (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / bow.getUseTick(stack);
		}
		return 0.0F;
	}

	@Override
	public MapCodec<BowPullProperty> type() {
		return MekaWeaponsClient.BOW_PULL.value();
	}
}

package meranha.mekaweapons.client;

import mekanism.common.network.IMekanismPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class PacketRemoveEnchantment implements IMekanismPacket {

	private final ResourceLocation enchantment;

	public PacketRemoveEnchantment(ResourceLocation enchantment) {
		this.enchantment = enchantment;
	}

	public static PacketRemoveEnchantment decode(FriendlyByteBuf buffer) {
		return new PacketRemoveEnchantment(buffer.readResourceLocation());
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
		buffer.writeResourceLocation(enchantment);
	}

	// Only the enchantment id travels, the container is resolved from what the sender has open
	@Override
	public void handle(NetworkEvent.Context context) {
		ServerPlayer player = context.getSender();
		if (player != null && player.containerMenu instanceof EnchantmentInfuserContainer container) {
			container.removeEnchantment(player, enchantment);
		}
	}
}

package meranha.mekaweapons.client;

import mekanism.common.network.IMekanismPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class PacketInfuseEnchantments implements IMekanismPacket {

	public static final PacketInfuseEnchantments INSTANCE = new PacketInfuseEnchantments();

	private PacketInfuseEnchantments() {
	}

	public static PacketInfuseEnchantments decode(FriendlyByteBuf buffer) {
		return INSTANCE;
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
	}

	// Acts only on the container the sender has open, so no slot or stack data is trusted from the client
	@Override
	public void handle(NetworkEvent.Context context) {
		ServerPlayer player = context.getSender();
		if (player != null && player.containerMenu instanceof EnchantmentInfuserContainer container) {
			container.infuse();
		}
	}
}

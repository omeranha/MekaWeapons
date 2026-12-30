package meranha.mekaweapons.items.modules;

import mekanism.api.chemical.IChemicalTank;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.config.ModuleConfig;
import mekanism.common.component.containers.type.ContainerType;
import meranha.mekaweapons.MekaWeapons;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Backs the Chemical Arrows Unit. Exposes a momentary "dump" boolean config in the module tweaker: setting it to true
 * empties the Meka-Bow chemical tank on the next server tick and immediately resets itself back to false.
 */
public class ChemicalArrowUnit implements ICustomModule<ChemicalArrowUnit> {

	public static final Identifier DUMP = MekaWeapons.rl("chemicalarrow_dump");

	@Override
	public void tickServer(IModule<ChemicalArrowUnit> module, ItemAccess itemAccess, Player player, TransactionContext transaction) {
		ModuleConfig<Boolean> dumpConfig = module.getConfig(DUMP);
		if (dumpConfig == null || !dumpConfig.get()) {
			return;
		}

		if (ContainerType.CHEMICAL.getContainerCount(itemAccess.getResource().getItem()) > 0) {
			IChemicalTank tank = ContainerType.CHEMICAL.createContainer(itemAccess, 0);
			if (!tank.isEmpty()) {
				ContainerType.CHEMICAL.clearContents(tank, transaction);
			}
		}

		module.replaceModuleConfig(player.registryAccess(), itemAccess, transaction, dumpConfig.with(false));
	}
}

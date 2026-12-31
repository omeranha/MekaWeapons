package meranha.mekaweapons.items.modules;

import mekanism.api.annotations.ParametersAreNotNullByDefault;
import mekanism.api.chemical.gas.IGasTank;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.config.IModuleConfigItem;
import mekanism.api.gear.config.ModuleBooleanData;
import mekanism.api.gear.config.ModuleConfigItemCreator;
import mekanism.api.text.ILangEntry;
import meranha.mekaweapons.items.ItemMekaBow;
import net.minecraft.world.entity.player.Player;

@ParametersAreNotNullByDefault
public class ChemicalArrowUnit implements ICustomModule<ChemicalArrowUnit> {
	private static final ILangEntry DUMP_LANG = () -> "module.mekaweapons.chemicalarrow_dump";

	private IModuleConfigItem<Boolean> dump;

	@Override
	public void init(IModule<ChemicalArrowUnit> module, ModuleConfigItemCreator configItemCreator) {
		dump = configItemCreator.createConfigItem("chemicalarrow_dump", DUMP_LANG, new ModuleBooleanData(false));
	}

	@Override
	public void tickServer(IModule<ChemicalArrowUnit> module, Player player) {
		if (!dump.get()) {
			return;
		}

		IGasTank tank = ItemMekaBow.getGasTank(module.getContainer());
		if (tank != null && !tank.isEmpty()) {
			tank.setEmpty();
		}

		dump.set(false);
	}
}

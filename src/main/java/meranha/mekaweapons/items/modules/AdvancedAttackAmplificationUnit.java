package meranha.mekaweapons.items.modules;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import mekanism.api.IIncrementalEnum;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.api.annotations.ParametersAreNotNullByDefault;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.config.IModuleConfigItem;
import mekanism.api.gear.config.ModuleConfigItemCreator;
import mekanism.api.gear.config.ModuleEnumData;
import mekanism.api.radial.IRadialDataHelper;
import mekanism.api.radial.RadialData;
import mekanism.api.radial.mode.IRadialMode;
import mekanism.api.radial.mode.NestedRadialMode;
import mekanism.api.text.EnumColor;
import mekanism.api.text.IHasTextComponent;
import mekanism.api.text.ILangEntry;
import mekanism.api.text.TextComponentUtil;
import mekanism.common.MekanismLang;
import mekanism.common.util.MekanismUtils;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.Lazy;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ParametersAreNotNullByDefault
public class AdvancedAttackAmplificationUnit implements ICustomModule<AdvancedAttackAmplificationUnit> {
	private static final ResourceLocation RADIAL_ID = MekaWeapons.rl("attack_damage");
	private static final int MAX_INSTALLED = AttackDamage.values().length - 2;
	private static final Int2ObjectMap<Lazy<NestedRadialMode>> RADIAL_DATAS = Util.make(() -> {
		Int2ObjectMap<Lazy<NestedRadialMode>> map = new Int2ObjectArrayMap<>(MAX_INSTALLED);
		for (int type = 1; type <= MAX_INSTALLED; type++) {
			int accessibleValues = type + 2;
			map.put(type, Lazy.of(() -> new NestedRadialMode(IRadialDataHelper.INSTANCE.dataForTruncated(RADIAL_ID, accessibleValues, AttackDamage.MED), WeaponsLang.RADIAL_ATTACK_DAMAGE, AttackDamage.MED.icon(), EnumColor.RED)));
		}
		return map;
	});

	private IModuleConfigItem<AttackDamage> attackDamage;

	public static int boundFor(int installed) {
		return Math.min(installed + 2, AttackDamage.values().length);
	}

	@Override
	public void init(IModule<AdvancedAttackAmplificationUnit> module, ModuleConfigItemCreator configItemCreator) {
		attackDamage = configItemCreator.createConfigItem("attack_damage", WeaponsLang.RADIAL_ATTACK_DAMAGE, new ModuleEnumData<>(AttackDamage.MED, boundFor(module.getInstalledCount())));
	}

	public AttackDamage attackDamage() {
		return attackDamage.get();
	}

	@Override
	public void addHUDStrings(IModule<AdvancedAttackAmplificationUnit> module, Player player, Consumer<Component> hudStringAdder) {
		if (module.isEnabled()) {
			hudStringAdder.accept(MekanismLang.MODULE_DAMAGE.translateColored(EnumColor.DARK_GRAY, EnumColor.INDIGO, attackDamage.get().sliceName()));
		}
	}

	@NotNull
	private NestedRadialMode getNestedData(IModule<AdvancedAttackAmplificationUnit> module) {
		return RADIAL_DATAS.get(Mth.clamp(module.getInstalledCount(), 1, MAX_INSTALLED)).get();
	}

	@NotNull
	private RadialData<?> getRadialData(IModule<AdvancedAttackAmplificationUnit> module) {
		return getNestedData(module).nestedData();
	}

	@Override
	public void addRadialModes(IModule<AdvancedAttackAmplificationUnit> module, ItemStack stack, Consumer<NestedRadialMode> adder) {
		adder.accept(getNestedData(module));
	}

	@Nullable
	@Override
	@SuppressWarnings("unchecked")
	public <MODE extends IRadialMode> MODE getMode(IModule<AdvancedAttackAmplificationUnit> module, ItemStack stack, RadialData<MODE> radialData) {
		return radialData == getRadialData(module) ? (MODE) attackDamage.get() : null;
	}

	@Override
	public <MODE extends IRadialMode> boolean setMode(IModule<AdvancedAttackAmplificationUnit> module, Player player, ItemStack stack, RadialData<MODE> radialData, MODE mode) {
		if (radialData == getRadialData(module)) {
			AttackDamage newMode = (AttackDamage) mode;
			if (attackDamage.get() != newMode) {
				attackDamage.set(newMode);
				return true;
			}
		}
		return false;
	}

	@NotNull
	@Override
	public Component getModeScrollComponent(IModule<AdvancedAttackAmplificationUnit> module, ItemStack stack) {
		return MekanismLang.GENERIC_WITH_PARENTHESIS.translateColored(EnumColor.INDIGO, attackDamage.get().sliceName(), EnumColor.AQUA, getCurrentMaxDamage(stack));
	}

	@Override
	public void changeMode(IModule<AdvancedAttackAmplificationUnit> module, Player player, ItemStack stack, int shift, boolean displayChangeMessage) {
		AttackDamage current = attackDamage.get();
		AttackDamage newMode = current.adjust(shift, v -> v.ordinal() < boundFor(module.getInstalledCount()));
		if (current != newMode) {
			if (displayChangeMessage) {
				module.displayModeChange(player, MekanismLang.MODULE_EFFICIENCY.translate(), newMode);
			}
			attackDamage.set(newMode);
		}
	}

	public int getCurrentMaxDamage(ItemStack stack) {
		int base = getBaseDamage(stack);
		return base + getModuleAdditionalDamage(base) * attackDamage.get().ordinal();
	}

	@NothingNullByDefault
	public enum AttackDamage implements IIncrementalEnum<AttackDamage>, IHasTextComponent, IRadialMode, StringRepresentable {
		OFF(WeaponsLang.RADIAL_TOGGLE_OFF, EnumColor.WHITE, "off"),
		LOW(WeaponsLang.RADIAL_ATTACK_DAMAGE_LOW, EnumColor.PINK, "damage_low"),
		MED(WeaponsLang.RADIAL_ATTACK_DAMAGE_MEDIUM, EnumColor.BRIGHT_GREEN, "damage_medium"),
		HIGH(WeaponsLang.RADIAL_ATTACK_DAMAGE_HIGH, EnumColor.YELLOW, "damage_high"),
		SUPER_HIGH(WeaponsLang.RADIAL_ATTACK_DAMAGE_SUPER, EnumColor.ORANGE, "damage_super"),
		EXTREME(WeaponsLang.RADIAL_ATTACK_DAMAGE_EXTREME, EnumColor.RED, "damage_extreme");

		public static final IntFunction<AttackDamage> BY_ID = ByIdMap.continuous(AttackDamage::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);

		private final String serializedName;
		private final ResourceLocation icon;
		private final Component label;
		private final Component sliceNamePreCalc;

		AttackDamage(ILangEntry langEntry, EnumColor color, String texture) {
			this.serializedName = name().toLowerCase(Locale.ROOT);
			this.icon = MekaWeapons.getResource(MekanismUtils.ResourceType.GUI_RADIAL, texture + ".png");
			this.label = TextComponentUtil.getString(Integer.toString(this.ordinal()));
			this.sliceNamePreCalc = langEntry.translateColored(color);
		}

		@Override
		public AttackDamage byIndex(int index) {
			return BY_ID.apply(index);
		}

		@Override
		public Component getTextComponent() {
			return label;
		}

		@Override
		public Component sliceName() {
			return sliceNamePreCalc;
		}

		@Override
		public ResourceLocation icon() {
			return icon;
		}

		@Override
		public String getSerializedName() {
			return serializedName;
		}
	}
}

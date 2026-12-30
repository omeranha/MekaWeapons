package meranha.mekaweapons.items.modules;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import mekanism.api.IIncrementalEnum;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.radial.IRadialDataHelper;
import mekanism.api.radial.RadialData;
import mekanism.api.radial.mode.IRadialMode;
import mekanism.api.radial.mode.NestedRadialMode;
import mekanism.api.text.EnumColor;
import mekanism.api.text.IHasTextComponent;
import mekanism.api.text.ILangEntry;
import mekanism.api.text.TextComponentUtil;
import mekanism.common.Mekanism;
import mekanism.common.MekanismLang;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.client.WeaponsLang;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.TranslatableEnum;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

public record AdvancedAttackAmplificationUnit(AttackDamage attackDamage) implements ICustomModule<AdvancedAttackAmplificationUnit> {
	public static final Identifier ATTACK_DAMAGE = Mekanism.rl("bonus_attack_damage");
	private static final Identifier RADIAL_ID = MekaWeapons.rl("attack_damage");
	private static final int MAX_INSTALLED = AttackDamage.values().length - 2;
	private static final Int2ObjectMap<Lazy<NestedRadialMode>> RADIAL_DATAS = Util.make(() -> {
		int types = AttackDamage.values().length - 2;
		Int2ObjectMap<Lazy<NestedRadialMode>> map = new Int2ObjectArrayMap<>(types);
		for (int type = 1; type <= types; type++) {
			int accessibleValues = type + 2;
			map.put(type, Lazy.of(() -> new NestedRadialMode(IRadialDataHelper.INSTANCE.dataForTruncated(RADIAL_ID, accessibleValues, AttackDamage.MED), WeaponsLang.RADIAL_ATTACK_DAMAGE, AttackDamage.MED.icon(), EnumColor.RED)));
		}
		return map;
	});

	/**
	 * Amount of damage steps unlocked by the given amount of installed units, never more than the enum can represent.
	 */
	public static int boundFor(int installed) {
		return Math.min(installed + 2, AttackDamage.values().length);
	}

	public AdvancedAttackAmplificationUnit(IModule<AdvancedAttackAmplificationUnit> module) {
		this(module.<AttackDamage>getConfigOrThrow(ATTACK_DAMAGE).get());
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addHUDStrings(IModule<AdvancedAttackAmplificationUnit> module, IModuleContainer moduleContainer, ITEM instance, Player player, Consumer<Component> hudStringAdder) {
		if (module.isEnabled()) {
			hudStringAdder.accept(MekanismLang.MODULE_DAMAGE.translateColored(EnumColor.DARK_GRAY, EnumColor.INDIGO, module.getCustomInstance().attackDamage().sliceNamePreCalc));
		}
	}

	private NestedRadialMode getNestedData(IModule<AdvancedAttackAmplificationUnit> module) {
		return RADIAL_DATAS.get(Math.clamp(module.getInstalledCount(), 1, MAX_INSTALLED)).get();
	}

	private RadialData<?> getRadialData(IModule<AdvancedAttackAmplificationUnit> module) {
		return getNestedData(module).nestedData();
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addRadialModes(IModule<AdvancedAttackAmplificationUnit> module, ITEM instance, Consumer<NestedRadialMode> adder) {
		adder.accept(getNestedData(module));
	}

	@Nullable
	@Override
	@SuppressWarnings("unchecked")
	public <ITEM extends TypedInstance<Item> & DataComponentGetter, MODE extends IRadialMode> MODE getMode(IModule<AdvancedAttackAmplificationUnit> module, ITEM instance, RadialData<MODE> radialData) {
		return radialData == getRadialData(module) ? (MODE) attackDamage : null;
	}

	@Override
	public <MODE extends IRadialMode> boolean setMode(IModule<AdvancedAttackAmplificationUnit> module, Player player, ItemAccess itemAccess, RadialData<MODE> radialData, MODE mode, @Nullable TransactionContext transaction) {
		if (radialData == getRadialData(module)) {
			AttackDamage newMode = (AttackDamage) mode;
			if (attackDamage != newMode) {
				module.replaceModuleConfig(player.registryAccess(), itemAccess, transaction, module.<AttackDamage>getConfigOrThrow(ATTACK_DAMAGE).with(newMode));
			}
			return true;
		}
		return false;
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> Component getModeScrollComponent(IModule<AdvancedAttackAmplificationUnit> module, ITEM instance) {
		return MekanismLang.GENERIC_WITH_PARENTHESIS.translateColored(EnumColor.INDIGO, attackDamage.sliceName(), EnumColor.AQUA, getCurrentMaxDamage(instance));
	}

	@Override
	public void changeMode(IModule<AdvancedAttackAmplificationUnit> module, Player player, ItemAccess itemAccess, int shift, boolean displayChangeMessage, @Nullable TransactionContext transaction) {
		AttackDamage newMode = attackDamage.adjust(shift, v -> v.ordinal() < boundFor(module.getInstalledCount()));
		if (attackDamage != newMode) {
			if (displayChangeMessage) {
				module.displayModeChange(player, MekanismLang.MODULE_EFFICIENCY.translate(), newMode);
			}
			module.replaceModuleConfig(player.registryAccess(), itemAccess, transaction, module.<AttackDamage>getConfigOrThrow(ATTACK_DAMAGE).with(newMode));
		}
	}

	public enum AttackDamage implements IIncrementalEnum<AttackDamage>, IHasTextComponent, TranslatableEnum, IRadialMode, StringRepresentable {
		OFF(WeaponsLang.RADIAL_TOGGLE_OFF, EnumColor.WHITE, "off"),
		LOW(WeaponsLang.RADIAL_ATTACK_DAMAGE_LOW, EnumColor.PINK, "damage_low"),
		MED(WeaponsLang.RADIAL_ATTACK_DAMAGE_MEDIUM, EnumColor.BRIGHT_GREEN, "damage_medium"),
		HIGH(WeaponsLang.RADIAL_ATTACK_DAMAGE_HIGH, EnumColor.YELLOW, "damage_high"),
		SUPER_HIGH(WeaponsLang.RADIAL_ATTACK_DAMAGE_SUPER, EnumColor.ORANGE, "damage_super"),
		EXTREME(WeaponsLang.RADIAL_ATTACK_DAMAGE_EXTREME, EnumColor.RED, "damage_extreme");

		public static final List<AttackDamage> VALUES = List.of(values());
		public static final Codec<AttackDamage> CODEC = StringRepresentable.fromEnum(AttackDamage::values);
		public static final IntFunction<AttackDamage> BY_ID = ByIdMap.continuous(AttackDamage::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
		public static final StreamCodec<ByteBuf, AttackDamage> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, AttackDamage::ordinal);
		private final String serializedName;
		private final Component label;
		private final Identifier icon;
		private final Component sliceNamePreCalc;

		AttackDamage(ILangEntry langEntry, EnumColor color, String texture) {
			this.serializedName = name().toLowerCase(Locale.ROOT);
			this.icon = MekaWeapons.rl("radial/" + texture);
			this.label = TextComponentUtil.getString(Integer.toString(this.ordinal()));
			this.sliceNamePreCalc = langEntry.translateColored(color);
		}

		@Override
		public int valueCount() {
			return VALUES.size();
		}

		@Override
		public Component getTextComponent() {
			return label;
		}

		@Override
		public String getSerializedName() {
			return serializedName;
		}

		@Override
		public Component getTranslatedName() {
			return sliceName();
		}

		@Override
		public Component sliceName() {
			return sliceNamePreCalc;
		}

		@Override
		public Identifier icon() {
			return icon;
		}

		@Override
		public AttackDamage byIndex(int index) {
			return BY_ID.apply(index);
		}
	}

	public int getCurrentMaxDamage(TypedInstance<Item> instance) {
		int base = getBaseDamage(instance);
		return base + getModuleAdditionalDamage(base) * attackDamage.ordinal();
	}
}

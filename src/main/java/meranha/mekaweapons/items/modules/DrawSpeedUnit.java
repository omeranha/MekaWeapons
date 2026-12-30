package meranha.mekaweapons.items.modules;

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

public record DrawSpeedUnit(DrawSpeed drawSpeed) implements ICustomModule<DrawSpeedUnit> {
	public static final Identifier DRAWSPEED = MekaWeapons.rl("drawspeed");
	private static final int MAX_INSTALLED = DrawSpeed.values().length - 1;
	private static final Int2ObjectMap<Lazy<NestedRadialMode>> RADIAL_DATAS = Util.make(() -> {
		int types = DrawSpeed.values().length - 1;
		Int2ObjectMap<Lazy<NestedRadialMode>> map = new Int2ObjectArrayMap<>(types);
		for (int type = 1; type <= types; type++) {
			int accessibleValues = type + 1;
			map.put(type, Lazy.of(() -> new NestedRadialMode(IRadialDataHelper.INSTANCE.dataForTruncated(DRAWSPEED, accessibleValues, DrawSpeed.LOW), WeaponsLang.RADIAL_DRAWSPEED_MODE, DrawSpeed.LOW.icon(), EnumColor.YELLOW)));
		}
		return map;
	});

	/**
	 * Amount of draw speed steps unlocked by the given amount of installed units, never more than the enum can represent.
	 */
	public static int boundFor(int installed) {
		return Math.min(installed + 1, DrawSpeed.values().length);
	}

	public DrawSpeedUnit(IModule<DrawSpeedUnit> module) {
		this(module.<DrawSpeed>getConfigOrThrow(DRAWSPEED).get());
	}

	private NestedRadialMode getNestedData(IModule<DrawSpeedUnit> module) {
		return RADIAL_DATAS.get(Math.clamp(module.getInstalledCount(), 1, MAX_INSTALLED)).get();
	}

	private RadialData<?> getRadialData(IModule<DrawSpeedUnit> module) {
		return getNestedData(module).nestedData();
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addRadialModes(IModule<DrawSpeedUnit> module, ITEM instance, Consumer<NestedRadialMode> adder) {
		adder.accept(getNestedData(module));
	}

	@Nullable
	@Override
	@SuppressWarnings("unchecked")
	public <ITEM extends TypedInstance<Item> & DataComponentGetter, MODE extends IRadialMode> MODE getMode(IModule<DrawSpeedUnit> module, ITEM instance, RadialData<MODE> radialData) {
		return radialData == getRadialData(module) ? (MODE) drawSpeed : null;
	}

	@Override
	public <MODE extends IRadialMode> boolean setMode(IModule<DrawSpeedUnit> module, Player player, ItemAccess itemAccess, RadialData<MODE> radialData, MODE mode, @Nullable TransactionContext transaction) {
		if (radialData == getRadialData(module)) {
			DrawSpeed newMode = (DrawSpeed) mode;
			if (drawSpeed != newMode) {
				module.replaceModuleConfig(player.registryAccess(), itemAccess, transaction, module.<DrawSpeed>getConfigOrThrow(DRAWSPEED).with(newMode));
			}
			return true;
		}
		return false;
	}

	public int getDrawSpeed() {
		return drawSpeed.ordinal();
	}

	@Override
	public void changeMode(IModule<DrawSpeedUnit> module, Player player, ItemAccess itemAccess, int shift, boolean displayChangeMessage, @Nullable TransactionContext transaction) {
		DrawSpeed newMode = drawSpeed.adjust(shift, v -> v.ordinal() < boundFor(module.getInstalledCount()));
		if (drawSpeed != newMode) {
			if (displayChangeMessage) {
				module.displayModeChange(player, MekanismLang.MODULE_EFFICIENCY.translate(), newMode);
			}
			module.replaceModuleConfig(player.registryAccess(), itemAccess, transaction, module.<DrawSpeed>getConfigOrThrow(DRAWSPEED).with(newMode));
		}
	}

	@Override
	public <ITEM extends TypedInstance<Item> & DataComponentGetter> void addHUDStrings(IModule<DrawSpeedUnit> module, IModuleContainer moduleContainer, ITEM instance, Player player, Consumer<Component> hudStringAdder) {
		if (module.isEnabled()) {
			hudStringAdder.accept(WeaponsLang.DRAWSPEED.translateColored(EnumColor.DARK_GRAY, EnumColor.INDIGO, drawSpeed.sliceNamePreCalc));
		}
	}

	public enum DrawSpeed implements IIncrementalEnum<DrawSpeed>, IHasTextComponent, TranslatableEnum, IRadialMode, StringRepresentable {
		OFF(WeaponsLang.RADIAL_TOGGLE_OFF, EnumColor.WHITE, "off"),
		LOW(WeaponsLang.RADIAL_ATTACK_DAMAGE_LOW, EnumColor.PINK, "damage_low"),
		MED(WeaponsLang.RADIAL_ATTACK_DAMAGE_MEDIUM, EnumColor.BRIGHT_GREEN, "damage_medium"),
		HIGH(WeaponsLang.RADIAL_ATTACK_DAMAGE_HIGH, EnumColor.YELLOW, "damage_high");

		public static final List<DrawSpeed> VALUES = List.of(values());
		public static final Codec<DrawSpeed> CODEC = StringRepresentable.fromEnum(DrawSpeed::values);
		public static final IntFunction<DrawSpeed> BY_ID = ByIdMap.continuous(DrawSpeed::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
		public static final StreamCodec<ByteBuf, DrawSpeed> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, DrawSpeed::ordinal);
		private final String serializedName;
		private final Component label;
		private final Identifier icon;
		private final Component sliceNamePreCalc;

		DrawSpeed(ILangEntry langEntry, EnumColor color, String texture) {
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
		public DrawSpeed byIndex(int index) {
			return BY_ID.apply(index);
		}
	}
}

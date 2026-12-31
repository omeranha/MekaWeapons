package meranha.mekaweapons.items.modules;

import java.util.Locale;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.common.registration.impl.GasRegistryObject;
import mekanism.common.registries.MekanismGases;
import meranha.mekaweapons.MekaWeapons;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public enum ChemicalArrowEffect {
	HYDROGEN(MekanismGases.HYDROGEN) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsHydrogenBurnSeconds.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			if (!target.fireImmune()) {
				target.setSecondsOnFire(MekaWeapons.general.chemicalArrowsHydrogenBurnSeconds.get());
			}
		}
	},
	SULFURIC_ACID(MekanismGases.SULFURIC_ACID) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsSulfuricAcidDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.POISON, MekaWeapons.general.chemicalArrowsSulfuricAcidDuration.get(), MekaWeapons.general.chemicalArrowsSulfuricAcidAmplifier.get()));
		}
	},
	HYDROGEN_CHLORIDE(MekanismGases.HYDROGEN_CHLORIDE) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsHydrogenChlorideDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MekaWeapons.general.chemicalArrowsHydrogenChlorideDuration.get(), MekaWeapons.general.chemicalArrowsHydrogenChlorideAmplifier.get()));
		}
	},
	WATER_VAPOR(MekanismGases.WATER_VAPOR) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsWaterVaporDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, MekaWeapons.general.chemicalArrowsWaterVaporDuration.get(), MekaWeapons.general.chemicalArrowsWaterVaporAmplifier.get()));
		}
	};

	private final String serializedName;
	private final GasRegistryObject<Gas> gas;

	ChemicalArrowEffect(GasRegistryObject<Gas> gas) {
		this.serializedName = name().toLowerCase(Locale.ROOT);
		this.gas = gas;
	}

	public abstract boolean isEnabled();

	public abstract void apply(LivingEntity target);

	public Gas gas() {
		return gas.get();
	}

	public String getSerializedName() {
		return serializedName;
	}

	public static boolean isSupported(GasStack stack) {
		return byStack(stack) != null;
	}

	@Nullable
	public static ChemicalArrowEffect byStack(GasStack stack) {
		if (stack.isEmpty()) {
			return null;
		}

		for (ChemicalArrowEffect effect : values()) {
			if (stack.getType() == effect.gas() && effect.isEnabled()) {
				return effect;
			}
		}
		return null;
	}

	@Nullable
	public static ChemicalArrowEffect bySerializedName(String name) {
		for (ChemicalArrowEffect effect : values()) {
			if (effect.serializedName.equals(name)) {
				return effect;
			}
		}
		return null;
	}
}

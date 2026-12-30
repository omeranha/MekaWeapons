package meranha.mekaweapons.items.modules;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import meranha.mekaweapons.MekaWeapons;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * Chemicals the Chemical Arrows Unit can store in the Meka-Bow, and the effect each one applies on hit. An effect with
 * a duration of zero is disabled and its chemical is no longer accepted by the tank.
 */
public enum ChemicalArrowEffect {
	HYDROGEN(ChemicalIds.HYDROGEN) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsHydrogenBurnSeconds.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			if (!target.fireImmune()) {
				target.igniteForSeconds(MekaWeapons.general.chemicalArrowsHydrogenBurnSeconds.get());
			}
		}
	},
	SULFURIC_ACID(ChemicalIds.SULFURIC_ACID) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsSulfuricAcidDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.POISON, MekaWeapons.general.chemicalArrowsSulfuricAcidDuration.get(), MekaWeapons.general.chemicalArrowsSulfuricAcidAmplifier.get()));
		}
	},
	HYDROGEN_CHLORIDE(ChemicalIds.HYDROGEN_CHLORIDE) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsHydrogenChlorideDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MekaWeapons.general.chemicalArrowsHydrogenChlorideDuration.get(), MekaWeapons.general.chemicalArrowsHydrogenChlorideAmplifier.get()));
		}
	},
	WATER_VAPOR(ChemicalIds.WATER_VAPOR) {
		@Override
		public boolean isEnabled() {
			return MekaWeapons.general.chemicalArrowsWaterVaporDuration.get() > 0;
		}

		@Override
		public void apply(LivingEntity target) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, MekaWeapons.general.chemicalArrowsWaterVaporDuration.get(), MekaWeapons.general.chemicalArrowsWaterVaporAmplifier.get()));
		}
	};

	private final String serializedName;
	private final ResourceKey<Chemical> chemical;

	ChemicalArrowEffect(ResourceKey<Chemical> chemical) {
		this.serializedName = name().toLowerCase(Locale.ROOT);
		this.chemical = chemical;
	}

	public abstract boolean isEnabled();

	public abstract void apply(LivingEntity target);

	public ResourceKey<Chemical> chemical() {
		return chemical;
	}

	public String getSerializedName() {
		return serializedName;
	}

	public static boolean isSupported(ChemicalResource resource) {
		return byResource(resource) != null;
	}

	@Nullable
	public static ChemicalArrowEffect byResource(ChemicalResource resource) {
		if (resource.isEmpty()) {
			return null;
		}

		for (ChemicalArrowEffect effect : values()) {
			if (resource.is(effect.chemical) && effect.isEnabled()) {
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

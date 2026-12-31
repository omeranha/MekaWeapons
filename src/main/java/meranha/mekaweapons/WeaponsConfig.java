package meranha.mekaweapons;

import mekanism.api.math.FloatingLong;
import mekanism.common.config.BaseMekanismConfig;
import mekanism.common.config.value.*;
import meranha.mekaweapons.items.modules.ModuleDamageMode;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.ForgeConfigSpec;

public class WeaponsConfig extends BaseMekanismConfig {

	private final ForgeConfigSpec configSpec;

	public final CachedFloatingLongValue wirelessChargerEnergyRate;
	public final CachedEnumValue<ModuleDamageMode> moduleDamageMode;
	public final CachedIntValue moduleCustomDamage;

	public final CachedIntValue mekaTanaBaseDamage;
	public final CachedDoubleValue mekaTanaAttackSpeed;
	public final CachedLongValue mekaTanaEnergyUsage;
	public final CachedLongValue mekaTanaSweepingEnergyUsage;
	public final CachedLongValue mekaTanaTeleportUsage;
	public final CachedIntValue mekaTanaMaxTeleportReach;
	public final CachedLongValue mekaTanaLootingEnergyUsage;
	public final CachedLongValue mekaTanaFireAspectEnergyUsage;
	public final CachedLongValue mekaTanaKnockbackEnergyUsage;
	public final CachedFloatingLongValue mekaTanaBaseEnergyCapacity;
	public final CachedFloatingLongValue mekaTanaBaseChargeRate;

	public final CachedIntValue mekaBowBaseDamage;
	public final CachedLongValue mekaBowEnergyUsage;
	public final CachedLongValue mekaBowEnergyArrowUsage;
	public final CachedLongValue mekabowAutoFireEnergyUsage;
	public final CachedLongValue mekabowDrawSpeedUsage;
	public final CachedLongValue mekabowGravityDampenerUsage;
	public final CachedLongValue mekaBowLootingEnergyUsage;
	public final CachedLongValue mekaBowPunchEnergyUsage;
	public final CachedFloatingLongValue mekaBowBaseEnergyCapacity;
	public final CachedFloatingLongValue mekaBowBaseChargeRate;

	public final CachedLongValue chemicalArrowsEnergyUsage;
	public final CachedLongValue chemicalArrowsCapacity;
	public final CachedLongValue chemicalArrowsTransferRate;
	public final CachedLongValue chemicalArrowsUsage;
	public final CachedIntValue chemicalArrowsHydrogenBurnSeconds;
	public final CachedIntValue chemicalArrowsSulfuricAcidDuration;
	public final CachedIntValue chemicalArrowsSulfuricAcidAmplifier;
	public final CachedIntValue chemicalArrowsHydrogenChlorideDuration;
	public final CachedIntValue chemicalArrowsHydrogenChlorideAmplifier;
	public final CachedIntValue chemicalArrowsWaterVaporDuration;
	public final CachedIntValue chemicalArrowsWaterVaporAmplifier;

	public final CachedIntValue mekaGunBaseDamage;
	public final CachedLongValue mekaGunEnergyUsage;
	public final CachedFloatingLongValue mekaGunBaseEnergyCapacity;
	public final CachedFloatingLongValue mekaGunBaseChargeRate;
	public final CachedLongValue mekaGunLootingEnergyUsage;
	public final CachedLongValue mekaGunCoolingEnergyUsage;
	public final CachedIntValue mekaGunCoolingHeatLossBonus;
	public final CachedIntValue mekaGunCoolingDelayReduction;
	public final CachedDoubleValue mekaGunLaserSoundVolume;
	public final CachedIntValue mekaGunBeamLength;
	public final CachedIntValue mekaGunMaxHeat;
	public final CachedIntValue mekaGunHeatPerShot;
	public final CachedIntValue mekaGunHeatLossPerSecond;
	public final CachedIntValue mekaGunCooldownDelayTicks;
	public final CachedIntValue mekaGunFireInterval;

	public final CachedIntValue mekaRifleBaseDamage;
	public final CachedLongValue mekaRifleEnergyUsage;
	public final CachedLongValue mekaRifleLootingEnergyUsage;
	public final CachedLongValue mekaRifleBlastEnergyUsage;
	public final CachedIntValue mekaRifleFireInterval;
	public final CachedDoubleValue mekaRifleShellSpeed;
	public final CachedDoubleValue mekaRifleBlastRadius;
	public final CachedDoubleValue mekaRifleBlastRadiusPerUnit;
	public final CachedIntValue mekaRifleBurnSeconds;
	public final CachedFloatingLongValue mekaRifleBaseEnergyCapacity;
	public final CachedFloatingLongValue mekaRifleBaseChargeRate;
	public final CachedBooleanValue mekaRifleEnchantments;

	public final CachedBooleanValue mekaTanaEnchantments;
	public final CachedBooleanValue mekaBowEnchantments;
	public final CachedBooleanValue mekaGunEnchantments;

	WeaponsConfig() {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		builder.comment("MekaWeapons Settings. Joules to FE conversion: 2.5J = 1FE");

		wirelessChargerEnergyRate = CachedFloatingLongValue.define(this, builder, "Transfer energy rate of the Wireless Charger (Magnetizer), in Joules per tick.", "wireless_charge_rate", FloatingLong.createConst(2_500_000));

		moduleDamageMode = CachedEnumValue.wrap(this, builder.comment("Determines the damage mode of advanced attack amplification modules.").defineEnum("module_damage_mode", ModuleDamageMode.HALF_BASE_DAMAGE));
		moduleCustomDamage = CachedIntValue.wrap(this, builder.comment("Determines how much damage advanced attack amplification modules add to weapons. Used only when damage_mode is CUSTOM.").define("module_damage_custom", 32));

		builder.comment("Meka-Tana Settings").push("meka_tana");
		mekaTanaBaseDamage = CachedIntValue.wrap(this, builder.comment("Base damage of Meka-Tana").define("base_damage", 32));
		mekaTanaAttackSpeed = CachedDoubleValue.wrap(this, builder.comment("Attack speed of Meka-Tana.").defineInRange("attack_speed", -2.4, -Attributes.ATTACK_SPEED.getDefaultValue(), 100));
		mekaTanaEnergyUsage = CachedLongValue.wrap(this, builder.comment("Cost in Joules of using Meka-Tana.").defineInRange("energy_usage", 625000L, 1L, Long.MAX_VALUE));
		mekaTanaSweepingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Tana to perform a sweeping attack.").defineInRange("sweeping_attack_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaTanaTeleportUsage = CachedLongValue.wrap(this, builder.comment("Cost in Joules of using Meka-Tana to teleport 10 blocks.").defineInRange("teleport_energy_usage", 5000L, 1L, Long.MAX_VALUE));
		mekaTanaMaxTeleportReach = CachedIntValue.wrap(this, builder.comment("Maximum distance a player can teleport with Meka-Tana.").defineInRange("max_teleport_reach", 100, 3, 1_024));
		mekaTanaLootingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Tana to apply Looting effect to a mob.").defineInRange("looting_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaTanaFireAspectEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Tana with the Fire Aspect Unit active.").defineInRange("fire_aspect_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaTanaKnockbackEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Tana with the Knockback Unit active.").defineInRange("knockback_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaTanaBaseEnergyCapacity = CachedFloatingLongValue.define(this, builder, "Base energy capacity of Meka-Tana.", "base_energy_capacity", FloatingLong.createConst(16_000_000));
		mekaTanaBaseChargeRate = CachedFloatingLongValue.define(this, builder, "Base charge rate of Meka-Tana.", "base_charge_rate", FloatingLong.createConst(350_000));
		mekaTanaEnchantments = CachedBooleanValue.wrap(this, builder.comment("Whether Meka-Tana can be enchanted. False by default. Use at your own risk.").define("enchantments", false));
		builder.pop();

		builder.comment("Meka-Bow Settings").push("meka_bow");
		mekaBowBaseDamage = CachedIntValue.wrap(this, builder.comment("Base Damage of Meka-Bow").define("base_damage", 32));
		mekaBowEnergyUsage = CachedLongValue.wrap(this, builder.comment("Cost in Joules of using Meka-Bow.").defineInRange("energy_usage", 625000L, 1L, Long.MAX_VALUE));
		mekaBowEnergyArrowUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow with Energy Arrow Unit active, per shot.").defineInRange("energy_arrow_usage", 625000L, 1L, Long.MAX_VALUE));
		mekabowAutoFireEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow with Auto-Fire active, per shot.").defineInRange("autofire_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekabowDrawSpeedUsage = CachedLongValue.wrap(this, builder.comment("Additional, cost in Joules of using Meka-Bow with Draw Speed Unit active, multiplied by unit amount, per shot.").defineInRange("draw_speed_usage", 125000L, 1L, Long.MAX_VALUE));
		mekabowGravityDampenerUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow with Gravity Dampener Unit active, per shot.").defineInRange("gravity_dampener_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaBowLootingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow to apply Looting effect").defineInRange("looting_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaBowPunchEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow with the Punch Unit active, per shot.").defineInRange("punch_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaBowBaseEnergyCapacity = CachedFloatingLongValue.define(this, builder, "Base energy capacity of Meka-Bow.", "base_energy_capacity", FloatingLong.createConst(16_000_000));
		mekaBowBaseChargeRate = CachedFloatingLongValue.define(this, builder, "Base charge rate of Meka-Bow.", "base_charge_rate", FloatingLong.createConst(350_000));
		mekaBowEnchantments = CachedBooleanValue.wrap(this, builder.comment("Whether Meka-Bow can be enchanted. False by default. Use at your own risk.").define("enchantments", false));

		builder.comment("Chemical Arrows Unit Settings").push("chemical_arrows");
		chemicalArrowsEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Bow with the Chemical Arrows Unit active, per shot.").defineInRange("energy_usage", 125000L, 1L, Long.MAX_VALUE));
		chemicalArrowsCapacity = CachedLongValue.wrap(this, builder.comment("Chemical capacity in mB of the tank the Chemical Arrows Unit adds to Meka-Bow.").defineInRange("capacity", 2_000L, 1L, Long.MAX_VALUE));
		chemicalArrowsTransferRate = CachedLongValue.wrap(this, builder.comment("Chemical transfer rate in mB per tick of the tank the Chemical Arrows Unit adds to Meka-Bow.").defineInRange("transfer_rate", 256L, 1L, Long.MAX_VALUE));
		chemicalArrowsUsage = CachedLongValue.wrap(this, builder.comment("Chemical consumed in mB per arrow infused by the Chemical Arrows Unit. Arrows are fired without an effect when the tank runs dry.").defineInRange("usage_per_shot", 10L, 1L, Long.MAX_VALUE));
		chemicalArrowsHydrogenBurnSeconds = CachedIntValue.wrap(this, builder.comment("Seconds a target hit by a hydrogen infused arrow burns for. Set to 0 to disable hydrogen arrows.").defineInRange("hydrogen_burn_seconds", 5, 0, 1_000));
		chemicalArrowsSulfuricAcidDuration = CachedIntValue.wrap(this, builder.comment("Duration in ticks of the Poison applied by a sulfuric acid infused arrow. Set to 0 to disable sulfuric acid arrows.").defineInRange("sulfuric_acid_duration", 100, 0, 72_000));
		chemicalArrowsSulfuricAcidAmplifier = CachedIntValue.wrap(this, builder.comment("Amplifier of the Poison applied by a sulfuric acid infused arrow. 0 is level I.").defineInRange("sulfuric_acid_amplifier", 0, 0, 9));
		chemicalArrowsHydrogenChlorideDuration = CachedIntValue.wrap(this, builder.comment("Duration in ticks of the Weakness applied by a hydrogen chloride infused arrow. Set to 0 to disable hydrogen chloride arrows.").defineInRange("hydrogen_chloride_duration", 100, 0, 72_000));
		chemicalArrowsHydrogenChlorideAmplifier = CachedIntValue.wrap(this, builder.comment("Amplifier of the Weakness applied by a hydrogen chloride infused arrow. 0 is level I.").defineInRange("hydrogen_chloride_amplifier", 0, 0, 9));
		chemicalArrowsWaterVaporDuration = CachedIntValue.wrap(this, builder.comment("Duration in ticks of the Slowness applied by a water vapor infused arrow, which also extinguishes the target. Set to 0 to disable water vapor arrows.").defineInRange("water_vapor_duration", 60, 0, 72_000));
		chemicalArrowsWaterVaporAmplifier = CachedIntValue.wrap(this, builder.comment("Amplifier of the Slowness applied by a water vapor infused arrow. 0 is level I.").defineInRange("water_vapor_amplifier", 0, 0, 9));
		builder.pop();
		builder.pop();

		builder.comment("Meka-Gun Settings").push("meka_gun");
		mekaGunBaseDamage = CachedIntValue.wrap(this, builder.comment("Base damage of Meka-Gun").define("base_damage", 32));
		mekaGunEnergyUsage = CachedLongValue.wrap(this, builder.comment("Cost in Joules of using Meka-Gun.").defineInRange("energy_usage", 625000L, 1L, Long.MAX_VALUE));
		mekaGunBeamLength = CachedIntValue.wrap(this, builder.comment("Laser beam length of Meka-Gun, in blocks.").defineInRange("beam_length", 20, 1, 1_024));
		mekaGunLootingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Gun to apply Looting effect").defineInRange("looting_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaGunMaxHeat = CachedIntValue.wrap(this, builder.comment("Max heat percentage of Meka-Gun.").defineInRange("max_heat", 100, 1, 10_000));
		mekaGunHeatPerShot = CachedIntValue.wrap(this, builder.comment("Heat percentage added to Meka-Gun per shot.").defineInRange("heat_per_shot", 5, 1, 10_000));
		mekaGunHeatLossPerSecond = CachedIntValue.wrap(this, builder.comment("Heat percentage lost by Meka-Gun per second.").defineInRange("heat_loss_per_second", 5, 1, 10_000));
		mekaGunCooldownDelayTicks = CachedIntValue.wrap(this, builder.comment("Ticks to wait before Meka-Gun starts cooling down.").defineInRange("cooldown_delay_ticks", 20, 1, 10_000));
		mekaGunFireInterval = CachedIntValue.wrap(this, builder.comment("Ticks between shots of Meka-Gun.").defineInRange("fire_interval", 5, 1, 10_000));
		mekaGunCoolingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Gun, multiplied by the amount of installed Cooling Units.").defineInRange("cooling_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaGunCoolingHeatLossBonus = CachedIntValue.wrap(this, builder.comment("Extra heat percentage lost per second for each installed Cooling Unit.").defineInRange("cooling_heat_loss_bonus", 5, 0, 10_000));
		mekaGunCoolingDelayReduction = CachedIntValue.wrap(this, builder.comment("Ticks removed from the Meka-Gun cooldown delay for each installed Cooling Unit.").defineInRange("cooling_delay_reduction", 3, 0, 10_000));
		mekaGunLaserSoundVolume = CachedDoubleValue.wrap(this, builder.comment("Volume of the looping Meka-Gun laser sound. Set to 0 to mute it.").defineInRange("laser_sound_volume", 1.0, 0.0, 1.0));
		mekaGunBaseEnergyCapacity = CachedFloatingLongValue.define(this, builder, "Base energy capacity of Meka-Gun.", "base_energy_capacity", FloatingLong.createConst(16_000_000));
		mekaGunBaseChargeRate = CachedFloatingLongValue.define(this, builder, "Base charge rate of Meka-Gun.", "base_charge_rate", FloatingLong.createConst(350_000));
		mekaGunEnchantments = CachedBooleanValue.wrap(this, builder.comment("Whether Meka-Gun can be enchanted. False by default. Use at your own risk.").define("enchantments", false));
		builder.pop();

		builder.comment("Meka-Rifle Settings").push("meka_rifle");
		mekaRifleBaseDamage = CachedIntValue.wrap(this, builder.comment("Damage of a Meka-Rifle plasma shell to the entity it hits. Entities caught in a Plasma Blast Unit blast take less.").define("base_damage", 16));
		mekaRifleEnergyUsage = CachedLongValue.wrap(this, builder.comment("Cost in Joules of each Meka-Rifle shot.").defineInRange("energy_usage", 400000L, 1L, Long.MAX_VALUE));
		mekaRifleLootingEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of using Meka-Rifle to apply Looting effect.").defineInRange("looting_energy_usage", 125000L, 1L, Long.MAX_VALUE));
		mekaRifleBlastEnergyUsage = CachedLongValue.wrap(this, builder.comment("Additional cost in Joules of each Meka-Rifle shot for every installed Plasma Blast Unit.").defineInRange("blast_energy_usage", 150000L, 1L, Long.MAX_VALUE));
		mekaRifleFireInterval = CachedIntValue.wrap(this, builder.comment("Ticks between shots of Meka-Rifle while the use key is held.").defineInRange("fire_interval", 4, 1, 1_200));
		mekaRifleShellSpeed = CachedDoubleValue.wrap(this, builder.comment("Speed of a plasma shell, in blocks per tick. Plasma shells fly straight and are not affected by gravity.").defineInRange("shell_speed", 3.0, 0.5, 8.0));
		mekaRifleBlastRadius = CachedDoubleValue.wrap(this, builder.comment("Radius in blocks of the blast with one Plasma Blast Unit installed. Plasma shells never damage blocks.").defineInRange("blast_radius", 3.0, 1.0, 16.0));
		mekaRifleBlastRadiusPerUnit = CachedDoubleValue.wrap(this, builder.comment("Blocks added to the blast radius for each Plasma Blast Unit installed after the first.").defineInRange("blast_radius_per_extra_unit", 1.0, 0.0, 8.0));
		mekaRifleBurnSeconds = CachedIntValue.wrap(this, builder.comment("Seconds a target in the middle of a plasma blast burns for. Set to 0 to disable burning.").defineInRange("burn_seconds", 4, 0, 60));
		mekaRifleBaseEnergyCapacity = CachedFloatingLongValue.define(this, builder, "Base energy capacity of Meka-Rifle.", "base_energy_capacity", FloatingLong.createConst(16_000_000));
		mekaRifleBaseChargeRate = CachedFloatingLongValue.define(this, builder, "Base charge rate of Meka-Rifle.", "base_charge_rate", FloatingLong.createConst(350_000));
		mekaRifleEnchantments = CachedBooleanValue.wrap(this, builder.comment("Whether Meka-Rifle can be enchanted. False by default. Use at your own risk.").define("enchantments", false));
		builder.pop();

		this.configSpec = builder.build();
	}

	public String getFileName() {
		return "mekaweapons";
	}

	@Override
	public ForgeConfigSpec getConfigSpec() {
		return configSpec;
	}

	public ModConfig.Type getConfigType() {
		return ModConfig.Type.SERVER;
	}
}

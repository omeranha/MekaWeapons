package meranha.mekaweapons;

import mekanism.api.math.FloatingLong;
import mekanism.common.config.BaseMekanismConfig;
import mekanism.common.config.value.CachedIntValue;
import meranha.mekaweapons.items.modules.AdvancedAttackAmplificationUnit;
import meranha.mekaweapons.items.modules.DrawSpeedUnit;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Module install limits have to be known while the modules are being registered, so they live in a startup config
 * instead of the server config.
 */
public class WeaponsStartupConfig extends BaseMekanismConfig {

	private static final int ATTACK_AMPLIFICATION_STEPS = AdvancedAttackAmplificationUnit.AttackDamage.values().length - 2;
	private static final int DRAW_SPEED_STEPS = DrawSpeedUnit.DrawSpeed.values().length - 1;

	private final ForgeConfigSpec configSpec;

	public final CachedIntValue maxAttackAmplificationUnits;
	public final CachedIntValue maxDrawSpeedUnits;
	public final CachedIntValue maxLootingUnits;
	public final CachedIntValue maxPunchUnits;
	public final CachedIntValue maxFireAspectUnits;
	public final CachedIntValue maxKnockbackUnits;
	public final CachedIntValue maxCoolingUnits;
	public final CachedIntValue maxPlasmaBlastUnits;

	WeaponsStartupConfig() {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		builder.comment("MekaWeapons startup settings. These are read while the game is loading, so they cannot be changed per world.");

		builder.comment("How many copies of each Mekanism: Weapons module can be installed on a single weapon. Lowering a limit does not remove modules that are already installed.").push("module_limits");
		maxAttackAmplificationUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Advanced Attack Amplification Units installable on a weapon. Each unit unlocks one extra damage step.").defineInRange("max_attack_amplification_units", ATTACK_AMPLIFICATION_STEPS, 1, ATTACK_AMPLIFICATION_STEPS));
		maxDrawSpeedUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Draw Speed Units installable on Meka-Bow. Each unit unlocks one extra draw speed step.").defineInRange("max_draw_speed_units", DRAW_SPEED_STEPS, 1, DRAW_SPEED_STEPS));
		maxLootingUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Looting Units installable on a weapon. Acts as the Looting enchantment level.").defineInRange("max_looting_units", 5, 1, 10));
		maxPunchUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Punch Units installable on Meka-Bow. Acts as the Punch enchantment level.").defineInRange("max_punch_units", 2, 1, 10));
		maxFireAspectUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Fire Aspect Units installable on Meka-Tana. Acts as the Fire Aspect enchantment level.").defineInRange("max_fire_aspect_units", 2, 1, 10));
		maxKnockbackUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Knockback Units installable on Meka-Tana. Acts as the Knockback enchantment level.").defineInRange("max_knockback_units", 2, 1, 10));
		maxCoolingUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Cooling Units installable on Meka-Gun.").defineInRange("max_cooling_units", 4, 1, 10));
		maxPlasmaBlastUnits = CachedIntValue.wrap(this, builder.comment("Maximum amount of Plasma Blast Units installable on Meka-Rifle. Each unit widens the blast.").defineInRange("max_plasma_blast_units", 3, 1, 5));
		builder.pop();

		this.configSpec = builder.build();
	}

	public String getFileName() {
		return "mekaweapons-startup";
	}

	@Override
	public ForgeConfigSpec getConfigSpec() {
		return configSpec;
	}

	public ModConfig.Type getConfigType() {
		return ModConfig.Type.COMMON;
	}
}

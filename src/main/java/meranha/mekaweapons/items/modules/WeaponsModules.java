package meranha.mekaweapons.items.modules;

import mekanism.api.gear.config.ModuleBooleanConfig;
import mekanism.api.gear.config.ModuleEnumConfig;
import mekanism.common.registration.impl.ModuleDeferredRegister;
import mekanism.common.registration.impl.ModuleRegistryObject;
import meranha.mekaweapons.MekaWeapons;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantments;

public class WeaponsModules {
	private WeaponsModules() {
	}

	public static final ModuleDeferredRegister MODULES = new ModuleDeferredRegister(MekaWeapons.MODID);

	public static final ModuleRegistryObject<AdvancedAttackAmplificationUnit> ATTACKAMPLIFICATION_UNIT = MODULES.register("attackamplification_unit", AdvancedAttackAmplificationUnit::new,
			builder -> builder.rarity(Rarity.UNCOMMON).maxStackSize(MekaWeapons.startup.maxAttackAmplificationUnits.getOrDefault()).handlesModeChange().rendersHUD().addInstalledCountConfig(
					installed -> ModuleEnumConfig.createBounded(AdvancedAttackAmplificationUnit.ATTACK_DAMAGE, AdvancedAttackAmplificationUnit.AttackDamage.MED, AdvancedAttackAmplificationUnit.boundFor(installed)),
					installed -> ModuleEnumConfig.codec(AdvancedAttackAmplificationUnit.AttackDamage.CODEC, AdvancedAttackAmplificationUnit.AttackDamage.class, AdvancedAttackAmplificationUnit.boundFor(installed)),
					installed -> ModuleEnumConfig.streamCodec(AdvancedAttackAmplificationUnit.AttackDamage.STREAM_CODEC, AdvancedAttackAmplificationUnit.AttackDamage.class, AdvancedAttackAmplificationUnit.boundFor(installed))
			)
	);
	public static final ModuleRegistryObject<LootingUnit> LOOTING_UNIT = MODULES.registerInstanced("looting_unit", LootingUnit::new,
			builder -> builder.rarity(Rarity.UNCOMMON).maxStackSize(MekaWeapons.startup.maxLootingUnits.getOrDefault()));

	public static final ModuleRegistryObject<?> ARROWENERGY_UNIT = MODULES.registerMarker("arrowenergy_unit", builder -> builder.rarity(Rarity.RARE).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<?> AUTOFIRE_UNIT = MODULES.registerMarker("autofire_unit", builder -> builder.rarity(Rarity.RARE).handlesModeChange().rendersHUD());
	public static final ModuleRegistryObject<DrawSpeedUnit> DRAWSPEED_UNIT = MODULES.register("drawspeed_unit", DrawSpeedUnit::new,
			builder -> builder.rarity(Rarity.RARE).maxStackSize(MekaWeapons.startup.maxDrawSpeedUnits.getOrDefault()).handlesModeChange().rendersHUD().addInstalledCountConfig(
					installed -> ModuleEnumConfig.createBounded(DrawSpeedUnit.DRAWSPEED, DrawSpeedUnit.DrawSpeed.LOW, DrawSpeedUnit.boundFor(installed)),
					installed -> ModuleEnumConfig.codec(DrawSpeedUnit.DrawSpeed.CODEC, DrawSpeedUnit.DrawSpeed.class, DrawSpeedUnit.boundFor(installed)),
					installed -> ModuleEnumConfig.streamCodec(DrawSpeedUnit.DrawSpeed.STREAM_CODEC, DrawSpeedUnit.DrawSpeed.class, DrawSpeedUnit.boundFor(installed))
			));
	public static final ModuleRegistryObject<?> GRAVITYDAMPENER_UNIT = MODULES.registerMarker("gravitydampener_unit", builder -> builder.rarity(Rarity.EPIC));

	public static final ModuleRegistryObject<?> SWEEPING_UNIT = MODULES.registerMarker("sweeping_unit", builder -> builder.rarity(Rarity.UNCOMMON));

	public static final ModuleRegistryObject<?> PUNCH_UNIT = MODULES.registerEnchantBased("punch_unit", Enchantments.PUNCH,
			builder -> builder.rarity(Rarity.UNCOMMON).maxStackSize(MekaWeapons.startup.maxPunchUnits.getOrDefault()));
	public static final ModuleRegistryObject<?> FIREASPECT_UNIT = MODULES.registerEnchantBased("fireaspect_unit", Enchantments.FIRE_ASPECT,
			builder -> builder.rarity(Rarity.UNCOMMON).maxStackSize(MekaWeapons.startup.maxFireAspectUnits.getOrDefault()));
	public static final ModuleRegistryObject<?> KNOCKBACK_UNIT = MODULES.registerEnchantBased("knockback_unit", Enchantments.KNOCKBACK,
			builder -> builder.rarity(Rarity.UNCOMMON).maxStackSize(MekaWeapons.startup.maxKnockbackUnits.getOrDefault()));

	public static final ModuleRegistryObject<?> COOLING_UNIT = MODULES.registerMarker("cooling_unit",
			builder -> builder.rarity(Rarity.RARE).maxStackSize(MekaWeapons.startup.maxCoolingUnits.getOrDefault()));
	public static final ModuleRegistryObject<?> PLASMABLAST_UNIT = MODULES.registerMarker("plasmablast_unit",
			builder -> builder.rarity(Rarity.EPIC).maxStackSize(MekaWeapons.startup.maxPlasmaBlastUnits.getOrDefault()));
	public static final ModuleRegistryObject<ChemicalArrowUnit> CHEMICALARROW_UNIT = MODULES.register("chemicalarrow_unit", module -> new ChemicalArrowUnit(),
			builder -> builder.rarity(Rarity.EPIC).addConfig(ModuleBooleanConfig.create(ChemicalArrowUnit.DUMP, false)));

	public static final ModuleRegistryObject<EnchantmentUnit> ENCHANTMENT_UNIT = MODULES.register("enchantment_unit", EnchantmentUnit::new,
			builder -> builder.rarity(Rarity.EPIC).addConfig(ModuleEnchantmentsConfig.create(EnchantmentUnit.ENCHANTMENTS), ModuleEnchantmentsConfig.CODEC, ModuleEnchantmentsConfig.STREAM_CODEC));
}

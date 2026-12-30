package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.modules.ChemicalArrowEffect;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;

public class MekaArrowEntity extends AbstractArrow {
	private static final String CHEMICAL_EFFECT_KEY = "ChemicalEffect";
	private static final String LAUNCH_POWER_KEY = "LaunchPower";
	private static final float FULL_POWER_VELOCITY = 3.0F;

	private float launchPower = 1.0F;
	private double trackedBaseDamage = 2.0;
	@Nullable
	private ChemicalArrowEffect chemicalEffect;

	public MekaArrowEntity(EntityType<? extends MekaArrowEntity> entityType, Level level) {
		super(entityType, level);
	}

	public MekaArrowEntity(Level level, AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack, int damage) {
		// the weapon stack has to be passed along so the weapon's module based enchantments apply to the arrow
		super(MekaWeapons.MEKA_ARROW.get(), arrow.getX(), arrow.getY(), arrow.getZ(), level, projectileStack, weaponStack);
		// The super constructor already makes arrows drawn without consuming ammo creative only, which must not be overridden.
		if (isModuleEnabled(weaponStack, WeaponsModules.ARROWENERGY_UNIT)) {
			this.setPickup(false);
		}
		this.setNoGravity(isModuleEnabled(weaponStack, WeaponsModules.GRAVITYDAMPENER_UNIT));
		this.setBaseDamage(damage);
		this.setOwner(arrow.getOwner());
	}

	@Override
	public void setBaseDamage(double baseDamage) {
		this.trackedBaseDamage = baseDamage;
		super.setBaseDamage(baseDamage);
	}

	public void setChemicalEffect(@Nullable ChemicalArrowEffect chemicalEffect) {
		this.chemicalEffect = chemicalEffect;
	}

	@Override
	public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
		launchPower = Math.clamp(velocity / FULL_POWER_VELOCITY, 0.0F, 1.0F);
		super.shoot(x, y, z, velocity, inaccuracy);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putFloat(LAUNCH_POWER_KEY, launchPower);
		if (chemicalEffect != null) {
			output.putString(CHEMICAL_EFFECT_KEY, chemicalEffect.getSerializedName());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		launchPower = input.getFloatOr(LAUNCH_POWER_KEY, 1.0F);
		trackedBaseDamage = input.getDoubleOr("damage", 2.0);
		chemicalEffect = input.getString(CHEMICAL_EFFECT_KEY).map(ChemicalArrowEffect::bySerializedName).orElse(null);
	}

	@Override
	public void tick() {
		super.tick();
		// Gravity dampened arrows fall normally again after 5 seconds (100 ticks) in flight.
		if (this.tickCount > 100 && !this.isInGround()) {
			this.setNoGravity(false);
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		// Vanilla multiplies the base damage by the arrow speed. The Meka-Bow damage only depends on how far the bow was drawn, so the base damage is
		// temporarily divided by the speed to cancel that multiplication out.
		double baseDamage = trackedBaseDamage;
		double speed = getDeltaMovement().length();
		if (speed > 1.0E-4) {
			super.setBaseDamage(baseDamage * launchPower / speed);
		}
		try {
			super.onHitEntity(result);
		} finally {
			super.setBaseDamage(baseDamage);
		}
	}

	@Override
	protected void doPostHurtEffects(LivingEntity target) {
		super.doPostHurtEffects(target);
		if (!level().isClientSide() && chemicalEffect != null && chemicalEffect.isEnabled()) {
			chemicalEffect.apply(target);
		}
	}

	public void setPickup(boolean pickup) {
		this.pickup = pickup ? Pickup.ALLOWED : Pickup.CREATIVE_ONLY;
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}
}

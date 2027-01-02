package meranha.mekaweapons.items;

import static meranha.mekaweapons.MekaWeaponsUtils.*;

import java.util.List;

import com.google.common.collect.Lists;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import meranha.mekaweapons.MekaWeapons;
import meranha.mekaweapons.items.modules.ChemicalArrowEffect;
import meranha.mekaweapons.items.modules.WeaponsModules;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MekaArrowEntity extends AbstractArrow {
	private static final String CHEMICAL_EFFECT_KEY = "ChemicalEffect";
	private static final String LAUNCH_POWER_KEY = "LaunchPower";
	private static final String POWER_LEVEL_KEY = "PowerLevel";
	private static final String PICKUP_ITEM_KEY = "PickupItem";
	private static final float FULL_POWER_VELOCITY = 3.0F;

	private float launchPower = 1.0F;
	private int powerLevel;
	private ItemStack pickupItem = new ItemStack(Items.ARROW);
	private IntOpenHashSet piercingIgnoreEntityIds;
	private List<Entity> piercedAndKilledEntities;
	@Nullable
	private ChemicalArrowEffect chemicalEffect;

	public MekaArrowEntity(EntityType<? extends MekaArrowEntity> entityType, Level level, ItemStack itemStack) {
		super(entityType, level);
	}

	public MekaArrowEntity(Level level, AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack, int damage) {
		super(MekaWeapons.MEKA_ARROW.get(), arrow.getX(), arrow.getY(), arrow.getZ(), level);
		this.pickup = arrow.pickup;
		if (!projectileStack.isEmpty()) {
			this.pickupItem = projectileStack.copyWithCount(1);
		}
		if (isModuleEnabled(weaponStack, WeaponsModules.ARROWENERGY_UNIT)) {
			this.setPickup(false);
		}
		this.powerLevel = weaponStack.getEnchantmentLevel(Enchantments.POWER_ARROWS);
		this.setNoGravity(isModuleEnabled(weaponStack, WeaponsModules.GRAVITYDAMPENER_UNIT));
		this.setBaseDamage(damage);
		this.setOwner(arrow.getOwner());
	}

	public MekaArrowEntity(EntityType<MekaArrowEntity> entityType, Level level) {
		this(entityType, level, new ItemStack(Items.ARROW));
	}

	public void setChemicalEffect(@Nullable ChemicalArrowEffect chemicalEffect) {
		this.chemicalEffect = chemicalEffect;
	}

	@Override
	public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
		launchPower = Mth.clamp(velocity / FULL_POWER_VELOCITY, 0.0F, 1.0F);
		super.shoot(x, y, z, velocity, inaccuracy);
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putFloat(LAUNCH_POWER_KEY, launchPower);
		tag.putInt(POWER_LEVEL_KEY, powerLevel);
		tag.put(PICKUP_ITEM_KEY, pickupItem.save(new CompoundTag()));
		if (chemicalEffect != null) {
			tag.putString(CHEMICAL_EFFECT_KEY, chemicalEffect.getSerializedName());
		}
	}

	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		launchPower = tag.contains(LAUNCH_POWER_KEY) ? tag.getFloat(LAUNCH_POWER_KEY) : 1.0F;
		powerLevel = tag.getInt(POWER_LEVEL_KEY);
		if (tag.contains(PICKUP_ITEM_KEY)) {
			ItemStack stored = ItemStack.of(tag.getCompound(PICKUP_ITEM_KEY));
			if (!stored.isEmpty()) {
				pickupItem = stored;
			}
		}
		chemicalEffect = tag.contains(CHEMICAL_EFFECT_KEY) ? ChemicalArrowEffect.bySerializedName(tag.getString(CHEMICAL_EFFECT_KEY)) : null;
	}

	@Override
	public void tick() {
		super.tick();
		// Gravity dampened arrows fall normally again after 5 seconds (100 ticks) in flight.
		if (this.tickCount > 100 && !this.inGround) {
			this.setNoGravity(false);
		}
	}

	@Override
	protected boolean canHitEntity(@NotNull Entity entity) {
		return super.canHitEntity(entity) && (piercingIgnoreEntityIds == null || !piercingIgnoreEntityIds.contains(entity.getId()));
	}

	@Override
	public void onHitEntity(@NotNull EntityHitResult result) {
		Entity entity = result.getEntity();
		double baseDamage = this.getBaseDamage() * launchPower;
		if (powerLevel > 0) {
			baseDamage += powerLevel * 0.5D + 0.5D;
		}

		if (this.getPierceLevel() > 0) {
			if (this.piercingIgnoreEntityIds == null) {
				this.piercingIgnoreEntityIds = new IntOpenHashSet(5);
			}

			if (this.piercedAndKilledEntities == null) {
				this.piercedAndKilledEntities = Lists.newArrayListWithCapacity(5);
			}

			if (this.piercingIgnoreEntityIds.size() >= this.getPierceLevel() + 1) {
				this.discard();
				return;
			}

			this.piercingIgnoreEntityIds.add(entity.getId());
		}

		Entity owner = this.getOwner();
		DamageSource damageSource;
		if (owner == null) {
			damageSource = this.damageSources().arrow(this, this);
		} else {
			damageSource = this.damageSources().arrow(this, owner);
			if (owner instanceof LivingEntity livingOwner) {
				livingOwner.setLastHurtMob(entity);
			}
		}

		boolean isEnderman = entity.getType() == EntityType.ENDERMAN;
		int remainingFireTicks = entity.getRemainingFireTicks();
		if (this.isOnFire() && !isEnderman) {
			entity.setSecondsOnFire(5);
		}

		if (entity.hurt(damageSource, (float) baseDamage)) {
			if (isEnderman) {
				return;
			}

			if (entity instanceof LivingEntity livingEntity) {
				if (!this.level().isClientSide && this.getPierceLevel() <= 0) {
					livingEntity.setArrowCount(livingEntity.getArrowCount() + 1);
				}

				if (!this.level().isClientSide && chemicalEffect != null && chemicalEffect.isEnabled()) {
					chemicalEffect.apply(livingEntity);
				}

				if (this.getKnockback() > 0) {
					double knockbackResistance = Math.max(0.0D, 1.0D - livingEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
					Vec3 push = this.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize().scale(this.getKnockback() * 0.6D * knockbackResistance);
					if (push.lengthSqr() > 0.0D) {
						livingEntity.push(push.x, 0.1D, push.z);
					}
				}

				if (!this.level().isClientSide && owner instanceof LivingEntity livingOwner) {
					EnchantmentHelper.doPostHurtEffects(livingEntity, livingOwner);
					EnchantmentHelper.doPostDamageEffects(livingOwner, livingEntity);
				}

				this.doPostHurtEffects(livingEntity);
				if (livingEntity != owner && livingEntity instanceof Player && owner instanceof ServerPlayer serverOwner && !this.isSilent()) {
					serverOwner.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.ARROW_HIT_PLAYER, 0.0F));
				}

				if (!entity.isAlive() && this.piercedAndKilledEntities != null) {
					this.piercedAndKilledEntities.add(livingEntity);
				}

				if (!this.level().isClientSide && owner instanceof ServerPlayer serverPlayer) {
					if (this.piercedAndKilledEntities != null && this.shotFromCrossbow()) {
						CriteriaTriggers.KILLED_BY_CROSSBOW.trigger(serverPlayer, this.piercedAndKilledEntities);
					} else if (!entity.isAlive() && this.shotFromCrossbow()) {
						CriteriaTriggers.KILLED_BY_CROSSBOW.trigger(serverPlayer, List.of(entity));
					}
				}
			}

			this.playSound(this.getHitGroundSoundEvent(), 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
			if (this.getPierceLevel() <= 0) {
				this.discard();
			}
		} else {
			entity.setRemainingFireTicks(remainingFireTicks);
			this.setDeltaMovement(this.getDeltaMovement().scale(-0.1D));
			this.setYRot(this.getYRot() + 180.0F);
			this.yRotO += 180.0F;
			if (!this.level().isClientSide && this.getDeltaMovement().lengthSqr() < 1.0E-7D) {
				if (this.pickup == AbstractArrow.Pickup.ALLOWED) {
					this.spawnAtLocation(this.getPickupItem(), 0.1F);
				}

				this.discard();
			}
		}
	}

	public void setPickup(boolean pickup) {
		this.pickup = pickup ? Pickup.ALLOWED : Pickup.CREATIVE_ONLY;
	}

	@NotNull
	@Override
	protected ItemStack getPickupItem() {
		return pickupItem.copy();
	}
}

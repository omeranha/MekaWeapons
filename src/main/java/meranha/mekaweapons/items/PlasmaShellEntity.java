package meranha.mekaweapons.items;

import meranha.mekaweapons.MekaWeapons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlasmaShellEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(PlasmaShellEntity.class, EntityDataSerializers.FLOAT);
    private static final String WEAPON_KEY = "Weapon";
    private static final String DAMAGE_KEY = "Damage";
    private static final String RADIUS_KEY = "BlastRadius";
    private static final String SCALE_KEY = "Scale";
    private static final int SHELL_LIFETIME = 40;
    private static final int MIN_TRAIL_AGE = 2;
    private static final float MIN_FALLOFF = 0.25F;

    private ItemStack weapon = ItemStack.EMPTY;
    private float damage;
    private float blastRadius;

    public PlasmaShellEntity(EntityType<? extends PlasmaShellEntity> entityType, Level level) {
        super(entityType, level);
    }

    public PlasmaShellEntity(Level level, LivingEntity owner, ItemStack weapon, float damage, float blastRadius, float scale) {
        super(MekaWeapons.PLASMA_SHELL.get(), owner, level);
        this.weapon = weapon;
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.entityData.set(SCALE, scale);
        this.setNoGravity(true);
    }

    public float getScale() {
        return this.entityData.get(SCALE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(SCALE, 1.0F);
    }

    @Override
    public ItemStack getWeaponItem() {
        return weapon.isEmpty() ? null : weapon;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount < MIN_TRAIL_AGE) {
                return;
            }
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else if (tickCount > SHELL_LIFETIME) {
            detonate(position(), null);
        }
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            Entity directHit = result instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
            detonate(result.getLocation(), directHit);
        }
    }

    private void detonate(Vec3 center, @Nullable Entity directHit) {
        if (isRemoved() || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (blastRadius <= 0) {
            impact(serverLevel, center, directHit);
        } else {
            blast(serverLevel, center, directHit);
        }
        discard();
    }

    private void impact(ServerLevel serverLevel, Vec3 center, @Nullable Entity directHit) {
        if (directHit instanceof LivingEntity target && canHarm(target)) {
            hurt(serverLevel, serverLevel.damageSources().thrown(this, getOwner()), target, damage);
        }

        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 10, 0.15D, 0.15D, 0.15D, 0.2D);
        serverLevel.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 4, 0.1D, 0.1D, 0.1D, 0.05D);
    }

    private void blast(ServerLevel serverLevel, Vec3 center, @Nullable Entity directHit) {
        DamageSource source = serverLevel.damageSources().explosion(this, getOwner());
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(blastRadius), this::canHarm)) {
            double distance = distanceToBox(target.getBoundingBox(), center);
            if (distance > blastRadius) {
                continue;
            }

            float falloff = target == directHit ? 1.0F : Math.max(MIN_FALLOFF, 1.0F - (float) (distance / blastRadius));
            if (hurt(serverLevel, source, target, damage * falloff)) {
                if (!target.fireImmune()) {
                    target.igniteForSeconds(MekaWeapons.general.mekaRifleBurnSeconds.get() * falloff);
                }
                target.knockback(0.9D * falloff, center.x - target.getX(), center.z - target.getZ());
            }
        }

        double spread = blastRadius * 0.25D;
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 24 + (int) (blastRadius * 6), spread, spread, spread, 0.25D);
        serverLevel.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 12, spread * 0.6D, spread * 0.6D, spread * 0.6D, 0.08D);
        PlasmaSounds.playBlast(serverLevel, center);
    }

    private boolean canHarm(LivingEntity target) {
        Entity owner = getOwner();
        if (!target.isAlive() || target.isSpectator() || target == owner) {
            return false;
        }
        return !(owner instanceof Player shooter && target instanceof Player victim && !shooter.canHarmPlayer(victim));
    }

    private boolean hurt(ServerLevel serverLevel, DamageSource source, LivingEntity target, float amount) {
        if (!target.hurt(source, amount)) {
            return false;
        }
        EnchantmentHelper.doPostAttackEffects(serverLevel, target, source);
        return true;
    }

    private static double distanceToBox(AABB box, Vec3 point) {
        double dx = Math.max(Math.max(box.minX - point.x, 0), point.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - point.y, 0), point.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - point.z, 0), point.z - box.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!weapon.isEmpty()) {
            tag.put(WEAPON_KEY, weapon.save(registryAccess()));
        }
        tag.putFloat(DAMAGE_KEY, damage);
        tag.putFloat(RADIUS_KEY, blastRadius);
        tag.putFloat(SCALE_KEY, getScale());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        weapon = tag.contains(WEAPON_KEY) ? ItemStack.parse(registryAccess(), tag.getCompound(WEAPON_KEY)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        damage = tag.getFloat(DAMAGE_KEY);
        blastRadius = tag.getFloat(RADIUS_KEY);
        entityData.set(SCALE, tag.contains(SCALE_KEY) ? tag.getFloat(SCALE_KEY) : 1.0F);
    }
}

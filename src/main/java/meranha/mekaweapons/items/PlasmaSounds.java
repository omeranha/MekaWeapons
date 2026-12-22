package meranha.mekaweapons.items;

import mekanism.common.registries.MekanismSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PlasmaSounds {
    private PlasmaSounds() {
    }

    public static void playFire(Level level, Entity shooter) {
        level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.7F, 0.9F + level.random.nextFloat() * 0.2F);
        level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), MekanismSounds.LASER.get(), SoundSource.PLAYERS, 0.3F, 1.8F + level.random.nextFloat() * 0.2F);
    }

    public static void playBlast(Level level, Vec3 position) {
        level.playSound(null, position.x, position.y, position.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.playSound(null, position.x, position.y, position.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.5F, 1.6F);
    }
}

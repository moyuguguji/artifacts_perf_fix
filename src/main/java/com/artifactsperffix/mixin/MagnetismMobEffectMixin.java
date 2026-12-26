package com.artifactsperffix.mixin;

import artifacts.effect.MagnetismMobEffect;
import artifacts.extensions.mobeffect.magnetism.ItemEntityExtensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = MagnetismMobEffect.class, remap = false)
public abstract class MagnetismMobEffectMixin {

    @Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$fastMagnetismTick(
            LivingEntity entity,
            int amplifier,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (entity.level().isClientSide()) {
            cir.setReturnValue(true);
            return;
        }

        double targetX = entity.getX();
        double targetY = entity.getY() + 0.75;
        double targetZ = entity.getZ();
        int range = Math.min(1 + amplifier, 10);
        List<ItemEntity> items = entity.level().getEntitiesOfClass(
                ItemEntity.class,
                new AABB(targetX - range, targetY - range, targetZ - range,
                        targetX + range, targetY + range, targetZ + range)
        );

        int amountPulled = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemEntity item = items.get(i);
            if (item.isAlive()
                    && !item.hasPickUpDelay()
                    && !((ItemEntityExtensions) item).artifacts$wasThrownBy(entity)) {
                if (amountPulled++ > 50) {
                    break;
                }
                double dx = targetX - item.getX();
                double dy = targetY - (item.getY() + item.getBbHeight() * 0.5);
                double dz = targetZ - item.getZ();
                double distSqr = dx * dx + dy * dy + dz * dz;
                if (distSqr > 1.0) {
                    double invDist = 1.0 / Math.sqrt(distSqr);
                    item.setDeltaMovement(dx * invDist, dy * invDist, dz * invDist);
                } else {
                    item.setDeltaMovement(new Vec3(dx, dy, dz));
                }
            }
        }

        cir.setReturnValue(true);
    }
}

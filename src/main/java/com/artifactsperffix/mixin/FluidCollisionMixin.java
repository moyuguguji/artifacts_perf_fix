package com.artifactsperffix.mixin;

import artifacts.component.ability.EntityCondition;
import artifacts.component.ability.FluidCollision;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FluidCollision.class, remap = false)
public abstract class FluidCollisionMixin {
    @Shadow
    public abstract boolean isNonCosmetic();

    @Shadow
    public abstract EntityCondition condition();

    /**
     * Fixes FluidCollision#wornTick ignoring isDisabled, isOnCooldown, isNonCosmetic(), and server side,
     * and avoids world block lookup when airborne, fire-immune, or condition not met.
     */
    @Inject(method = "wornTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$fixedFluidCollisionTick(
            LivingEntity entity,
            boolean isOnCooldown,
            boolean isDisabled,
            CallbackInfo ci
    ) {
        if (!entity.level().isClientSide()
                && !isDisabled
                && !isOnCooldown
                && this.isNonCosmetic()
                && entity.onGround()
                && !entity.fireImmune()
                && this.condition().test(entity)) {
            FluidState fluidState = entity.getBlockStateOn().getFluidState();
            if (fluidState.is(FluidTags.LAVA)) {
                entity.hurt(entity.damageSources().hotFloor(), 1.0F);
            }
        }
        ci.cancel();
    }
}

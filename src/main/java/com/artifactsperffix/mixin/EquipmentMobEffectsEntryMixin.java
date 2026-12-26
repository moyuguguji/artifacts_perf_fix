package com.artifactsperffix.mixin;

import artifacts.component.ability.mobeffect.EquipmentMobEffects;
import artifacts.component.ability.mobeffect.MobEffectProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EquipmentMobEffects.Entry.class, remap = false)
public abstract class EquipmentMobEffectsEntryMixin {
    @Shadow
    public abstract MobEffectProvider provider();

    /**
     * Avoids allocating a new MobEffectInstance and firing NeoForge MobEffectEvent every single tick.
     * Refreshes roughly every 10 ticks (well above the 200-tick night-vision flicker threshold).
     */
    @Inject(method = "wornTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$throttledWornTick(
            LivingEntity entity,
            boolean isOnCooldown,
            boolean isDisabled,
            CallbackInfo ci
    ) {
        if (entity.level().isClientSide()) {
            ci.cancel();
            return;
        }
        if (!isDisabled && !isOnCooldown) {
            MobEffectProvider provider = this.provider();
            if (provider.canApply(entity)) {
                MobEffectInstance existing = entity.getEffect(provider.mobEffect());
                int targetDuration = provider.getDuration(1);
                int targetAmplifier = provider.getAmplifier();
                int refreshThreshold = Math.max(15, targetDuration - 10);
                if (existing == null
                        || existing.getAmplifier() < targetAmplifier
                        || (existing.getAmplifier() == targetAmplifier
                        && !existing.isInfiniteDuration()
                        && existing.getDuration() <= refreshThreshold)) {
                    entity.addEffect(provider.createEffect());
                }
            }
        }
        ci.cancel();
    }
}

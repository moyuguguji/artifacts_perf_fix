package com.artifactsperffix.mixin;

import artifacts.component.ability.CureEffects;
import artifacts.config.value.Value;
import artifacts.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(value = CureEffects.class, remap = false)
public abstract class CureEffectsMixin {
    @Shadow
    public abstract boolean isNonCosmetic();

    @Shadow
    public abstract Value<Integer> maxEffectDuration();

    /**
     * Server-only, zero-allocation fast path when no negative effect exceeds maxEffectDuration,
     * and direct Holder#is(TagKey) check instead of ModTags.isInTag registry lookup.
     */
    @Inject(method = "wornTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$zeroAllocCureEffects(
            LivingEntity entity,
            boolean isOnCooldown,
            boolean isDisabled,
            CallbackInfo ci
    ) {
        if (entity.level().isClientSide() || isDisabled || !this.isNonCosmetic()) {
            ci.cancel();
            return;
        }
        Map<Holder<MobEffect>, MobEffectInstance> activeEffects = entity.getActiveEffectsMap();
        if (activeEffects.isEmpty()) {
            ci.cancel();
            return;
        }

        int maxTicks = this.maxEffectDuration().get() * 20;
        List<MobEffectInstance> toClamp = null;
        for (Map.Entry<Holder<MobEffect>, MobEffectInstance> entry : activeEffects.entrySet()) {
            Holder<MobEffect> effect = entry.getKey();
            MobEffectInstance instance = entry.getValue();
            if (effect.is(ModTags.ANTIDOTE_VESSEL_CANCELLABLE)
                    && !instance.endsWithin(maxTicks)
                    && !instance.isInfiniteDuration()) {
                if (toClamp == null) {
                    toClamp = new ArrayList<>(2);
                }
                toClamp.add(instance);
            }
        }

        if (toClamp != null) {
            for (MobEffectInstance instance : toClamp) {
                Holder<MobEffect> effect = instance.getEffect();
                entity.removeEffectNoUpdate(effect);
                if (maxTicks > 0) {
                    entity.addEffect(new MobEffectInstance(
                            effect,
                            maxTicks,
                            instance.getAmplifier(),
                            instance.isAmbient(),
                            instance.isVisible(),
                            instance.showIcon()
                    ));
                }
            }
        }
        ci.cancel();
    }
}

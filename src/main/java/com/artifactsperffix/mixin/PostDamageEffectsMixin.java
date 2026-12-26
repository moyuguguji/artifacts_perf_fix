package com.artifactsperffix.mixin;

import artifacts.component.ability.mobeffect.PostDamageEffects;
import artifacts.equipment.EquipmentHelper;
import artifacts.registry.ModDataComponents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PostDamageEffects.class, remap = false)
public abstract class PostDamageEffectsMixin {

    /**
     * Uses direct DamageSource#is(TagKey) instead of registryAccess().registry(DAMAGE_TYPE) lookup + wrapAsHolder.
     */
    @Inject(method = "onLivingDamaged", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastPostDamageEffects(
            LivingEntity entity,
            DamageSource damageSource,
            CallbackInfo ci
    ) {
        if (!entity.level().isClientSide()) {
            EquipmentHelper.iterateAbilities(ModDataComponents.POST_DAMAGE_EFFECTS.get(), entity, true, true, (ability, stack) -> {
                for (PostDamageEffects.Entry entry : ability.entries()) {
                    if (entry.provider().canApply(entity)
                            && (entry.tag().isEmpty() || damageSource.is(entry.tag().get()))
                            && entity.getRandom().nextDouble() < entry.chance().get()) {
                        entity.addEffect(entry.provider().createEffect());
                    }
                }
            });
        }
        ci.cancel();
    }
}

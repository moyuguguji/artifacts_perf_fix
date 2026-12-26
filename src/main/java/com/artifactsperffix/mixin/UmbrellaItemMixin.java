package com.artifactsperffix.mixin;

import artifacts.Artifacts;
import artifacts.equipment.EquipmentHelper;
import artifacts.item.UmbrellaItem;
import artifacts.registry.ModDataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = UmbrellaItem.class, remap = false)
public abstract class UmbrellaItemMixin {

    @Inject(method = "shouldGlide", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$reorderShouldGlide(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        boolean result = !entity.onGround()
                && entity.getDeltaMovement().y < 0.0
                && UmbrellaItem.isHoldingUmbrellaUpright(entity)
                && Artifacts.CONFIG.items.umbrella.isGlider.get()
                && !entity.hasEffect(MobEffects.SLOW_FALLING)
                && (!entity.isInWater() || EquipmentHelper.hasAbilityActive(ModDataComponents.SINKING.get(), entity, true));
        cir.setReturnValue(result);
    }
}

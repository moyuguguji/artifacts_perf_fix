package com.artifactsperffix.mixin;

import artifacts.component.ability.EquipmentAbility;
import artifacts.equipment.EquipmentHelper;
import artifacts.registry.ModDataComponents;
import com.artifactsperffix.ArtifactFastEquipment;
import com.artifactsperffix.NightVisionScaleCache;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(value = EquipmentHelper.class, remap = false)
public abstract class EquipmentHelperMixin {

    @Inject(method = "hasComponent", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$shortCircuitHasComponent(
            DataComponentType<?> type,
            @Nullable LivingEntity entity,
            CallbackInfoReturnable<Boolean> cir
    ) {
        cir.setReturnValue(ArtifactFastEquipment.hasComponent(type, entity));
    }

    @Inject(
            method = "hasAbilityActive(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/entity/LivingEntity;ZLjava/util/function/Predicate;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static <A extends EquipmentAbility> void artifactsPerfFix$shortCircuitHasAbilityActive(
            DataComponentType<A> type,
            @Nullable LivingEntity entity,
            boolean skipItemsOnCooldown,
            Predicate<A> predicate,
            CallbackInfoReturnable<Boolean> cir
    ) {
        cir.setReturnValue(ArtifactFastEquipment.hasAbilityActive(type, entity, skipItemsOnCooldown, predicate));
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "reduceComponents", at = @At("HEAD"), cancellable = true)
    private static <C, ACC> void artifactsPerfFix$cacheClientNightVisionScale(
            DataComponentType<C> type,
            LivingEntity entity,
            ACC init,
            EquipmentHelper.Accumulator<C, ACC> visitor,
            CallbackInfoReturnable<ACC> cir
    ) {
        if (entity != null
                && entity.level().isClientSide()
                && type == ModDataComponents.REDUCED_NIGHT_VISION.get()
                && init instanceof Double d
                && d == 0.0) {
            cir.setReturnValue((ACC) Double.valueOf(NightVisionScaleCache.getScale(entity)));
        }
    }
}

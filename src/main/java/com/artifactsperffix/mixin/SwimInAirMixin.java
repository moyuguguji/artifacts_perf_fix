package com.artifactsperffix.mixin;

import artifacts.component.ability.SwimInAir;
import artifacts.equipment.EquipmentHelper;
import artifacts.registry.ModDataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SwimInAir.class, remap = false)
public abstract class SwimInAirMixin {

    /**
     * Eliminates nested O(N^2) EquipmentHelper.hasAbilityActive scan inside SwimInAir#canSwim.
     */
    @Inject(method = "canSwim(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$singlePassCanSwim(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof Player player)
                || player.getAbilities().flying
                || player.onGround()
                || player.isFallFlying()
                || player.isPassenger()) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(EquipmentHelper.hasAbilityActive(ModDataComponents.SWIM_IN_AIR.get(), player, true));
    }
}

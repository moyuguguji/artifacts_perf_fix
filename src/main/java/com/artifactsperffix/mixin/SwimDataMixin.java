package com.artifactsperffix.mixin;

import artifacts.component.SwimData;
import artifacts.component.ability.SwimInAir;
import artifacts.equipment.EquipmentHelper;
import artifacts.registry.ModDataComponents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SwimData.class, remap = false)
public abstract class SwimDataMixin {
    @Shadow
    protected boolean isSwimming;

    @Shadow
    protected double swimProgress;

    @Shadow
    public abstract void toggleSwimming(Player player);

    @Shadow
    public abstract void syncSwimming(Player player);

    /**
     * Fixes stuck air-swimming state when Helium Flamingo is unequipped mid-air (including in creative mode)
     * and guards against flightDuration == 0 division producing Infinity.
     */
    @Inject(method = "update", at = @At("TAIL"))
    private void artifactsPerfFix$guardUnequippedAirSwim(Player player, CallbackInfo ci) {
        if (this.isSwimming && !EquipmentHelper.hasAbilityActive(ModDataComponents.SWIM_IN_AIR.get(), player, false)) {
            this.toggleSwimming(player);
            this.syncSwimming(player);
        }
        if (Double.isNaN(this.swimProgress) || Double.isInfinite(this.swimProgress)) {
            this.swimProgress = 0.0;
        }
    }

    @Inject(method = "updateSwimProgress", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$safeFlightDuration(Player player, CallbackInfo ci) {
        if (this.isSwimming && !player.isCreative()) {
            int flightDuration = SwimInAir.getFlightDuration(player);
            if (flightDuration <= 0) {
                this.swimProgress = 1.0;
                this.toggleSwimming(player);
                this.syncSwimming(player);
                ci.cancel();
            }
        }
    }
}

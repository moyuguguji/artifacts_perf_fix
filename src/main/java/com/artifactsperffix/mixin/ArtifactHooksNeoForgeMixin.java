package com.artifactsperffix.mixin;

import artifacts.neoforge.event.ArtifactHooksNeoForge;
import artifacts.registry.ModTags;
import com.artifactsperffix.ArtifactFastEquipment;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.AddAttributeTooltipsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ArtifactHooksNeoForge.class, remap = false)
public abstract class ArtifactHooksNeoForgeMixin {

    @Inject(method = "onKittySlippersLivingUpdate", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastGuardKittySlippers(LivingEntity entity, CallbackInfo ci) {
        if (entity.level().isClientSide()
                || entity.getLastHurtByMob() == null
                || !entity.getType().is(ModTags.CREEPERS)) {
            ci.cancel();
        }
    }

    @Inject(method = "onBlockDrops", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastGuardBlockDrops(BlockDropsEvent event, CallbackInfo ci) {
        if (event.getDrops().isEmpty()
                || event.getBreaker() == null
                || !event.getState().is(ModTags.ORES)) {
            ci.cancel();
        }
    }

    @Inject(method = "addAttributeTooltips", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastGuardAttributeTooltips(AddAttributeTooltipsEvent event, CallbackInfo ci) {
        if (!ArtifactFastEquipment.hasAnyArtifactTooltipComponent(event.getStack())) {
            ci.cancel();
        }
    }
}

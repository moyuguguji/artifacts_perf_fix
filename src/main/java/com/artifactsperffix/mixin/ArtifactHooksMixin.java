package com.artifactsperffix.mixin;

import artifacts.component.ability.AttributeModifiers;
import artifacts.component.ability.TickingAbility;
import artifacts.component.ability.mobeffect.EquipmentMobEffects;
import artifacts.event.ArtifactHooks;
import artifacts.registry.ModAttributes;
import artifacts.registry.ModDataComponents;
import artifacts.registry.ModTags;
import artifacts.util.DamageSourceHelper;
import com.artifactsperffix.ArtifactFastEquipment;
import com.artifactsperffix.ArtifactTickCache;
import com.artifactsperffix.DoubleJumpStateTracker;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;
import java.util.function.Supplier;

@Mixin(value = ArtifactHooks.class, remap = false)
public abstract class ArtifactHooksMixin {

    @Inject(method = "livingUpdate", at = @At("HEAD"))
    private static void artifactsPerfFix$trackDoubleJumpGroundState(LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof ServerPlayer serverPlayer) {
            DoubleJumpStateTracker.onServerTick(serverPlayer);
        }
    }

    @Inject(method = "onItemTick", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastCachedItemTick(LivingEntity entity, CallbackInfo ci) {
        ArtifactTickCache.tickServerEntity(entity);
        ci.cancel();
    }

    @Inject(method = "refreshTickingAbilities", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastRefreshTickingAbilities(LivingEntity entity, CallbackInfo ci) {
        ArtifactTickCache.refreshTickingAbilities(entity);
        ci.cancel();
    }

    /**
     * Prevents premature attribute/effect stripping when swapping slots or unequipping one of
     * multiple identical artifacts, and immediately invalidates the entity's ticking cache.
     */
    @Inject(method = "onItemChanged", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$safeOnItemChanged(
            LivingEntity entity,
            ItemStack oldStack,
            ItemStack newStack,
            CallbackInfo ci
    ) {
        if (!entity.level().isClientSide() && !ItemStack.matches(oldStack, newStack)) {
            boolean wasDisabled = oldStack.has(ModDataComponents.DISABLED_BY_TOGGLE.get());
            boolean isDisabled = newStack.has(ModDataComponents.DISABLED_BY_TOGGLE.get());
            boolean wasToggledOff = !wasDisabled && isDisabled;

            for (Supplier<? extends DataComponentType<? extends TickingAbility>> type : ModDataComponents.TICKING_COMPONENTS) {
                TickingAbility oldAbility = oldStack.get(type.get());
                if (oldAbility == null || !oldAbility.isNonCosmetic()) {
                    continue;
                }
                if (!wasToggledOff && oldAbility.equals(newStack.get(type.get()))) {
                    continue;
                }
                if (oldAbility instanceof AttributeModifiers attrModifiers) {
                    for (AttributeModifiers.Entry entry : attrModifiers.entries()) {
                        if (entry.isNonCosmetic()
                                && !ArtifactFastEquipment.hasActiveAttributeModifier(entity, entry.id(), oldStack)) {
                            entry.onUnequip(entity);
                        }
                    }
                } else if (oldAbility instanceof EquipmentMobEffects mobEffects) {
                    for (EquipmentMobEffects.Entry entry : mobEffects.entries()) {
                        if (entry.isNonCosmetic()
                                && !ArtifactFastEquipment.hasActiveMobEffect(entity, entry.provider().mobEffect(), oldStack)) {
                            entry.onUnequip(entity);
                        }
                    }
                } else {
                    oldAbility.onUnequip(entity);
                }
            }

            ArtifactTickCache.refreshTickingAbilities(entity);
        }
        ci.cancel();
    }

    @Inject(method = "applySmeltOresAbility", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastGuardSmeltOres(
            ItemStack original,
            @Nullable Entity entity,
            @Nullable BlockState state,
            Consumer<Integer> experienceConsumer,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (state == null
                || !(entity instanceof LivingEntity)
                || !state.is(ModTags.ORES)
                || !original.is(ModTags.RAW_MATERIALS)) {
            cir.setReturnValue(original);
        }
    }

    @Inject(method = "onAttackBurningLivingHurt", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$skipZeroIgnite(LivingEntity entity, DamageSource damageSource, CallbackInfo ci) {
        LivingEntity attacker = DamageSourceHelper.getAttacker(damageSource);
        if (attacker != null && DamageSourceHelper.isMeleeAttack(damageSource) && !entity.fireImmune()) {
            int duration = (int) attacker.getAttributeValue(ModAttributes.ATTACK_BURNING_DURATION);
            if (duration > 0) {
                entity.igniteForSeconds(duration);
            }
        }
        ci.cancel();
    }

    @SuppressWarnings("deprecation")
    @Inject(method = "getModifiedFriction", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastIceTagCheck(
            float friction,
            LivingEntity entity,
            Block block,
            CallbackInfoReturnable<Float> cir
    ) {
        if (friction > 0.6F && block.builtInRegistryHolder().is(BlockTags.ICE)) {
            double slipperinessReduction = entity.getAttributeValue(ModAttributes.SLIP_RESISTANCE);
            if (slipperinessReduction != 0.0) {
                cir.setReturnValue(Mth.lerp((float) slipperinessReduction, friction, 0.6F));
                return;
            }
        }
        cir.setReturnValue(friction);
    }
}

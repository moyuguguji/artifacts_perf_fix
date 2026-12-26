package com.artifactsperffix.mixin;

import artifacts.component.ability.AttributeModifiers;
import artifacts.config.value.Value;
import com.artifactsperffix.ArtifactFastEquipment;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AttributeModifiers.Entry.class, remap = false)
public abstract class AttributeModifiersEntryMixin {
    @Shadow
    public abstract Holder<Attribute> attribute();

    @Shadow
    public abstract Value<Double> amount();

    @Shadow
    public abstract ResourceLocation id();

    @Shadow
    public abstract boolean ignoreCooldown();

    @Shadow
    public abstract boolean isNonCosmetic();

    @Shadow
    public abstract AttributeModifier createModifier();

    @Shadow
    public abstract void onUnequip(LivingEntity entity);

    /**
     * Fixes three issues in AttributeModifiers.Entry#wornTick:
     * 1) Runs server-side only (no client/server sync fighting).
     * 2) Removes stale modifiers when toggled off (isDisabled) or configured to 0 (!isNonCosmetic()),
     *    unless another active copy of the same artifact is still worn.
     * 3) Avoids attaching 0.0-value permanent modifiers.
     */
    @Inject(method = "wornTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$safeWornTick(
            LivingEntity entity,
            boolean isOnCooldown,
            boolean isDisabled,
            CallbackInfo ci
    ) {
        if (entity.level().isClientSide()) {
            ci.cancel();
            return;
        }
        AttributeInstance attributeInstance = entity.getAttribute(this.attribute());
        if (attributeInstance != null) {
            boolean shouldBeRemoved = isDisabled
                    || !this.isNonCosmetic()
                    || (!this.ignoreCooldown() && isOnCooldown);

            if (shouldBeRemoved) {
                if (attributeInstance.hasModifier(this.id())
                        && !ArtifactFastEquipment.hasActiveAttributeModifier(entity, this.id(), null)) {
                    this.onUnequip(entity);
                }
            } else {
                double targetAmount = this.amount().get();
                AttributeModifier existingModifier = attributeInstance.getModifier(this.id());
                if (existingModifier == null || !Mth.equal(targetAmount, existingModifier.amount())) {
                    attributeInstance.removeModifier(this.id());
                    attributeInstance.addPermanentModifier(this.createModifier());
                    if (this.attribute() == Attributes.MAX_HEALTH && entity.getHealth() > entity.getMaxHealth()) {
                        entity.setHealth(entity.getMaxHealth());
                    }
                }
            }
        }
        ci.cancel();
    }
}

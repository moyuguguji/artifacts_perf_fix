package com.artifactsperffix.mixin;

import artifacts.attribute.DynamicAttributeModifier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DynamicAttributeModifier.class, remap = false)
public abstract class DynamicAttributeModifierMixin {
    @Shadow
    @Final
    private Holder<Attribute> attribute;

    @Shadow
    @Final
    private AttributeModifier.Operation operation;

    @Shadow
    @Final
    private ResourceLocation id;

    @Shadow
    protected abstract boolean shouldApply(LivingEntity entity);

    @Shadow
    protected abstract double getAmount(LivingEntity entity);

    /**
     * Prevents attaching/removing 0.0-valued transient attribute modifiers on every sprinting player
     * or mounted mob that is not actually wearing the corresponding artifact.
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$skipZeroValueModifier(LivingEntity entity, CallbackInfo ci) {
        AttributeInstance attributeInstance = entity.getAttribute(this.attribute);
        if (attributeInstance != null) {
            if (this.shouldApply(entity)) {
                double amount = this.getAmount(entity);
                if (Mth.equal(amount, 0.0)) {
                    if (attributeInstance.hasModifier(this.id)) {
                        attributeInstance.removeModifier(this.id);
                    }
                } else {
                    AttributeModifier modifier = attributeInstance.getModifier(this.id);
                    if (modifier == null || !Mth.equal(modifier.amount(), amount)) {
                        attributeInstance.addOrUpdateTransientModifier(new AttributeModifier(this.id, amount, this.operation));
                    }
                }
            } else if (attributeInstance.hasModifier(this.id)) {
                attributeInstance.removeModifier(this.id);
            }
        }
        ci.cancel();
    }
}

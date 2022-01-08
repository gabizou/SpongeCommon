package org.spongepowered.common.mixin.core.world.entity.ai.targeting;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.common.bridge.data.VanishableBridge;

@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {

    @Redirect(
        method = "test(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeSeenByAnyone()Z"))
    private boolean impl$testCanBeSeenOrIsVanishedTargeted(LivingEntity instance) {
        return instance.canBeSeenByAnyone() && !(((VanishableBridge) instance).bridge$isVanished() && ((VanishableBridge) instance).bridge$isVanishPreventsTargeting());
    }

}

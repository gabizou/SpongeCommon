package org.spongepowered.common.mixin.core.world.entity.ai.sensing;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.common.bridge.data.VanishableBridge;

@Mixin(Sensor.class)
public class SensorMixin {

    @Inject(method = {
        "isEntityTargetable",
        "isEntityAttackable",
        "isEntityAttackableIgnoringLineOfSight"
    }, at = @At("HEAD"), cancellable = true)
    private static void impl$cancelForVanishedEntities(LivingEntity $$0, LivingEntity $$1, CallbackInfoReturnable<Boolean> cir) {
        final var vs = ((VanishableBridge) $$0).bridge$vanishState();
        if (vs.invisible() && vs.untargetable()) {
            cir.setReturnValue(false);
        }
        final var vsOther = ((VanishableBridge) $$1).bridge$vanishState();
        if (vsOther.invisible() && vsOther.untargetable()) {
            cir.setReturnValue(false);
        }
    }

}

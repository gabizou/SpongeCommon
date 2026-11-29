package org.spongepowered.common.mixin.core.world.entity.ai.sensing;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.MobSensor;
import org.spongepowered.api.effect.VanishState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.common.bridge.data.VanishableBridge;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Mixin(MobSensor.class)
public class MobSensorMixin<T extends LivingEntity> {

    //@formatter:off
    @Shadow @Final private BiPredicate<T, LivingEntity> mobTest;
    //@formatter:on


    @Redirect(method = "checkForMobsNearby", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;anyMatch(Ljava/util/function/Predicate;)Z"))
    private boolean impl$ignoreVanishedEntities(Stream<LivingEntity> instance, Predicate<T> predicate, T owner) {
        return instance.anyMatch(entity -> {
            if (entity instanceof VanishableBridge v) {
                final var state = v.bridge$vanishState();
                if (state.invisible() || state.untargetable()) {
                    return false;
                }
            }
            return this.mobTest.test(owner, entity);
        });
    }
}

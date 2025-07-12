package org.spongepowered.common.mixin.gametest.core.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.Eula;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.common.gametest.GameTestMachine;

@Mixin(Eula.class)
public class EulaMixin {

    @WrapOperation(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/SharedConstants;IS_RUNNING_IN_IDE:Z"))
    private boolean spongegametest$autoAgreeToEula(Operation<Boolean> original) {
        return original.call() || GameTestMachine.isGameTestServer();
    }

}

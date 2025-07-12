package org.spongepowered.common.mixin.gametest.core.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.common.gametest.GameTestMachine;

@Mixin(MinecraftServer.class)
public class MinecraftServerMixin_GameTest {

    @WrapOperation(method = "tickChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ServerTickRateManager;runsNormally()Z"))
    private boolean spongegametest$checkIfRunningGameTests(ServerTickRateManager instance, Operation<Boolean> original) {
        return GameTestMachine.isGameTestServer() || original.call(instance);
    }

}

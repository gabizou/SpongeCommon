package org.spongepowered.vanilla.mixin.gametest.core.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.commands.DebugConfigCommand;
import net.minecraft.server.commands.DebugMobSpawningCommand;
import net.minecraft.server.commands.DebugPathCommand;
import net.minecraft.server.commands.RaidCommand;
import net.minecraft.server.commands.ServerPackCommand;
import net.minecraft.server.commands.SpawnArmorTrimsCommand;
import net.minecraft.server.commands.WardenSpawnTrackerCommand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.common.accessor.commands.Commands_CommandSelectionAccessor;
import org.spongepowered.common.gametest.GameTestMachine;

@Mixin(Commands.class)
public class CommandsMixin_Vanilla_GameTest {

    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/commands/Commands$CommandSelection;includeDedicated:Z",
            unsafe = true
        ))
    private void spongegametest$registerAdditionalCommands(
        final Commands.CommandSelection selection, final CommandBuildContext context, final CallbackInfo ci
    ) {
        if (GameTestMachine.isGameTestEnabled()) {
            RaidCommand.register(this.dispatcher, context);
            DebugPathCommand.register(this.dispatcher);
            DebugMobSpawningCommand.register(this.dispatcher);
            WardenSpawnTrackerCommand.register(this.dispatcher);
            SpawnArmorTrimsCommand.register(this.dispatcher);
            ServerPackCommand.register(this.dispatcher);
            if (((Commands_CommandSelectionAccessor) (Object) selection).accessor$includeDedicated()) {
                DebugConfigCommand.register(this.dispatcher);
            }
        }

    }
}

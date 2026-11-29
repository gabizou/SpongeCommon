/*
 * This file is part of Sponge, licensed under the MIT License (MIT).
 *
 * Copyright (c) SpongePowered <https://www.spongepowered.org>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.spongepowered.common.test.gametest.command;

import com.mojang.brigadier.suggestion.Suggestion;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.command.Command;
import org.spongepowered.api.command.CommandResult;
import org.spongepowered.api.command.parameter.Parameter;
import org.spongepowered.api.event.CauseStackManager;
import org.spongepowered.api.service.permission.Subject;
import org.spongepowered.api.service.permission.SubjectData;
import org.spongepowered.api.util.Tristate;
import org.spongepowered.common.command.brigadier.dispatcher.SpongeCommandDispatcher;
import org.spongepowered.common.command.manager.SpongeCommandManager;
import org.spongepowered.common.event.tracking.PhaseTracker;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestAssertions;
import org.spongepowered.common.test.gametest.GameTestGroup;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A command is parsed for its sender, which checks what they may use of the
 * nodes the parse goes through. Suggestions are then asked of the children of
 * the last of those nodes, which the parse never looked at.
 */
@GameTestGroup("command_suggestion")
public final class CommandSuggestionGameTests {

    private static final String COMMAND = "gametestsuggestions";
    private static final String PERMISSION = "sponge.gametest.suggestions.parameter";
    private static final AtomicReference<String> CHOSEN = new AtomicReference<>();
    private static boolean registered;

    /** One of two alternatives needs a permission: a player is suggested its choices, and may use them, only with it. */
    @GameTest(maxTicks = 1)
    void suggestionsFollowParameterPermission(final GameTestHelper helper) {
        CommandSuggestionGameTests.register();
        final MinecraftServer server = helper.getLevel().getServer();
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // The player is the cause of what they ask for, as when their packets are handled
        try (final CauseStackManager.StackFrame frame = PhaseTracker.getInstance().pushCauseFrame()) {
            frame.pushCause(player);

            // Denied rather than left unset, which falls to the player's operator level
            CommandSuggestionGameTests.permit(player, Tristate.FALSE);
            GameTestAssertions.assertValueEqual(helper, CommandSuggestionGameTests.suggest(player, COMMAND + " "),
                List.of("blue"), "the suggestions without the permission");
            GameTestAssertions.assertTrue(helper, CommandSuggestionGameTests.run(player, COMMAND + " red") == null,
                "The command ran with a choice the player has no permission for");
            GameTestAssertions.assertValueEqual(helper, CommandSuggestionGameTests.run(player, COMMAND + " blue"),
                "blue", "what the command ran with for the alternative");

            CommandSuggestionGameTests.permit(player, Tristate.TRUE);
            GameTestAssertions.assertValueEqual(helper, CommandSuggestionGameTests.suggest(player, COMMAND + " "),
                List.of("blue", "green", "red"), "the suggestions with the permission");
            GameTestAssertions.assertValueEqual(helper, CommandSuggestionGameTests.run(player, COMMAND + " red"),
                "red", "what the command ran with with the permission");
        } finally {
            CommandSuggestionGameTests.permit(player, Tristate.UNDEFINED);
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /** Registered once and left for the rest of the run. */
    private static void register() {
        if (CommandSuggestionGameTests.registered) {
            return;
        }
        CommandSuggestionGameTests.registered = true;
        final Parameter.Value<String> needsPermission =
            Parameter.choices("red", "green").requiredPermission(CommandSuggestionGameTests.PERMISSION).key("choice").build();
        final Parameter.Value<String> needsNone = Parameter.choices("blue").key("other").build();
        final Command.Parameterized command = Command.builder()
            .addParameter(Parameter.firstOf(needsPermission, needsNone))
            .executor(context -> {
                CommandSuggestionGameTests.CHOSEN.set(context.one(needsPermission).orElseGet(() -> context.requireOne(needsNone)));
                return CommandResult.success();
            }).build();
        Sponge.server().commandManager().registrar(Command.Parameterized.class).orElseThrow()
            .register(Sponge.pluginManager().plugin("sponge_gametest").orElseThrow(), command, CommandSuggestionGameTests.COMMAND);
    }

    private static void permit(final ServerPlayer player, final Tristate value) {
        ((Subject) player).transientSubjectData().setPermission(SubjectData.GLOBAL_CONTEXT, CommandSuggestionGameTests.PERMISSION, value).join();
    }

    /** Parsed as it is when a player asks for suggestions. */
    private static List<String> suggest(final ServerPlayer player, final String input) {
        final SpongeCommandDispatcher dispatcher = SpongeCommandManager.get(player.getServer()).getDispatcher();
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, player.createCommandSourceStack(), true)).join()
            .getList().stream().map(Suggestion::getText).sorted().toList();
    }

    /** What the command ran with, or null if it did not run. */
    private static String run(final ServerPlayer player, final String command) {
        CommandSuggestionGameTests.CHOSEN.set(null);
        player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
        return CommandSuggestionGameTests.CHOSEN.get();
    }
}

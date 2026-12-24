/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */

package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.tree.CommandNode;
import mod.chiselsandbits.command.CommandManager;
import org.junit.jupiter.api.Test;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Tier B (booted JUnit, {@code :neoforge:testJunit}): {@link CommandManager#register} needs a real
 * {@link CommandBuildContext} (the {@code state} argument is {@code BlockStateArgument.block(context)}), which
 * requires booted registries, so the plain-JVM core tier cannot host this test. The tree is built with
 * {@code Commands.createValidationContext()} and asserted literally: the registered root exposes the documented
 * subcommands, a real parse of {@code candb clear...} resolves the expected node path, and the root literal is
 * gated on gamemaster permissions.
 */
final class CommandTreeProbeTest {
	private static final List<String> SUBCOMMANDS = List.of("clear", "fill", "give", "load", "profiling", "redo", "save", "stats", "undo");

	private static CommandBuildContext context() {
		return Commands.createValidationContext();
	}

	private static CommandSourceStack source(final PermissionSet permissions) {
		return new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, permissions, (Component) null, null);
	}

	private static CommandDispatcher<CommandSourceStack> registeredDispatcher() {
		final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
		CommandManager.getInstance().register(dispatcher, context());
		return dispatcher;
	}

	private static List<String> nodePath(final CommandDispatcher<CommandSourceStack> dispatcher, final String input) {
		final ParseResults<CommandSourceStack> parse = dispatcher.parse(input, source(PermissionSet.ALL_PERMISSIONS));
		return parse.getContext().getNodes().stream().map(n -> n.getNode().getName()).toList();
	}

	@Test
	void registeredTreeExposesEverySubcommand() {
		final CommandNode<CommandSourceStack> candb = registeredDispatcher().getRoot().getChild("candb");

		assertEquals(SUBCOMMANDS, candb.getChildren().stream().map(CommandNode::getName).sorted().toList(),
				"the 'candb' subtree must expose the registered subcommands [got "
				+ candb.getChildren().stream().map(CommandNode::getName).toList() + "]");
	}

	@Test
	void fillExposesStartEndAndStateArguments() {
		final CommandDispatcher<CommandSourceStack> dispatcher = registeredDispatcher();

		assertNotNull(dispatcher.findNode(List.of("candb", "fill")), "path candb -> fill must exist");
		assertNotNull(dispatcher.findNode(List.of("candb", "fill", "start")), "path candb -> fill -> start must exist");
		assertNotNull(dispatcher.findNode(List.of("candb", "fill", "start", "end")), "path candb -> fill -> start -> end must exist");
		assertNotNull(dispatcher.findNode(List.of("candb", "fill", "start", "end", "state")), "path candb -> fill -> start -> end -> state must exist");
	}

	@Test
	void parsingClearCommandResolvesCoordArguments() {
		assertEquals(List.of("candb", "clear", "start", "end"),
				nodePath(registeredDispatcher(), "candb clear 0 0 0 1 1 1"),
				"the parsed node path for 'candb clear 0 0 0 1 1 1' must be candb -> clear -> start -> end");
	}

	@Test
	void gamemasterPermissionIsEnforcedOnRoot() {
		final CommandNode<CommandSourceStack> candb = registeredDispatcher().getRoot().getChild("candb");

		assertEquals(false, candb.canUse(source(PermissionSet.NO_PERMISSIONS)),
				"a source without permissions must not be able to run 'candb'");
		assertEquals(true, candb.canUse(source(PermissionSet.ALL_PERMISSIONS)),
				"a source with all permissions must be able to run 'candb'");
	}
}

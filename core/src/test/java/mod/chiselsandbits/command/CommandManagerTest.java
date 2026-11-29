/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */

package mod.chiselsandbits.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;

import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import org.junit.jupiter.api.Test;

/**
 * Tier A (plain JVM, boot-safe): {@code CommandManager} reports "loads" in {@code core/build/reports/boot-safety.md}.
 * The constructor has no platform dependencies and the class's static initializers ({@code INSTANCE}, {@code LOGGER},
 * {@code GIVE_NOT_CHISELABLE_EXCEPTION}) run on any access such as {@link #getInstance()}. This class therefore
 * verifies that the manager constructs and fully initializes at tier A. It deliberately does <em>not</em> exercise
 * {@link #register} (which builds the Brigadier tree): that path triggers a static-init of
 * {@code net.minecraft.commands.Commands} and is Tier B ({@code :neoforge:test}).
 */
class CommandManagerTest {
	@Test
	void getInstanceIsSingletonAndConstructs() {
		assertSame(CommandManager.getInstance(), CommandManager.getInstance(),
				"getInstance must return the same singleton instance");
		assertNotNull(CommandManager.getInstance(), "singleton must construct on plain JVM");
	}

	@Test
	void giveNotChiselableExceptionInitializedOnLoad() throws NoSuchFieldException, IllegalAccessException {
		final Field exception = CommandManager.class.getDeclaredField("GIVE_NOT_CHISELABLE_EXCEPTION");
		exception.setAccessible(true);

		assertEquals(SimpleCommandExceptionType.class, exception.getType(),
				"the static exception type must be a SimpleCommandExceptionType");
		assertNotNull(exception.get(null),
				"class static-init must fully initialize GIVE_NOT_CHISELABLE_EXCEPTION without triggering register()");
	}
}

/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */

package mod.chiselsandbits.forge.test;

import mod.chiselsandbits.api.config.IChiselsAndBitsConfiguration;
import mod.chiselsandbits.api.multistate.StateEntrySize;

import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Config clamping, run with an out-of-range {@code chiselsandbits-server.toml} written by
 * {@code :neoforge:prepareConfigClampRun} (the {@code -PconfigClamp} game-test gate): the server config is loaded
 * from that file, and every out-of-range value must land on its declared bound, while the invalid enum value falls
 * back through {@link mod.chiselsandbits.config.ServerConfiguration#getBitSize()}.
 */
final class ConfigClampGameTest {
	static void clampsOutOfRangeValues(final GameTestHelper helper) {
		final IChiselsAndBitsConfiguration configuration = IChiselsAndBitsConfiguration.getInstance();

		if (configuration.getServer().getBagStackSize().get() != 64) {
			helper.fail(
					"bag stack size should clamp to the declared minimum 64, got "
							+ configuration.getServer().getBagStackSize().get()
			);
			return;
		}

		if (configuration.getServer().getChangeTrackerSize().get() != 40) {
			helper.fail(
					"change tracker size should clamp to the declared maximum 40, got "
							+ configuration.getServer().getChangeTrackerSize().get()
			);
			return;
		}

		if (configuration.getServer().getLightFactorMultiplier().get() != 0.0) {
			helper.fail(
					"light factor multiplier should clamp to the declared minimum 0, got "
							+ configuration.getServer().getLightFactorMultiplier().get()
			);
			return;
		}

		if (configuration.getServer().getBitSize().get() != StateEntrySize.ONE_SIXTEENTH) {
			helper.fail(
					"an invalid bit-size enum must fall back to 1/16th bits, got "
							+ configuration.getServer().getBitSize().get()
			);
			return;
		}

		helper.succeed();
	}
}

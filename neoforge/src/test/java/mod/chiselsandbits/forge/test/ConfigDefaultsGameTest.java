package mod.chiselsandbits.forge.test;

import mod.chiselsandbits.api.config.ICommonConfiguration;
import mod.chiselsandbits.api.config.IServerConfiguration;
import mod.chiselsandbits.api.multistate.StateEntrySize;

import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Config defaults: the live registered configuration instances must expose the documented defaults baked
 * into {@code defineX(key, default, min, max)}. The values are only readable after the server has loaded the
 * config files, which happens during boot, so this runs as a game test.
 */
public final class ConfigDefaultsGameTest {
	private ConfigDefaultsGameTest() {
		throw new IllegalStateException("Can not instantiate an instance of: ConfigDefaultsGameTest.This is a utility class");
	}

	public static void configDefaultsMatchDocumentedValues(final GameTestHelper helper) {
		final IServerConfiguration server = IServerConfiguration.getInstance();

		helper.assertTrue(!server.getBlackListRandomTickingBlocks().get(), "blacklist-random-ticking-blocks default should be false [got " + server.getBlackListRandomTickingBlocks().get() + "]");
		helper.assertTrue(!server.getCompatabilityMode().get(), "enable-compatibility-mode default should be false [got " + server.getCompatabilityMode().get() + "]");
		helper.assertTrue(server.getBagStackSize().get() == 512, "bit-bag-stack-size default should be 512 [got " + server.getBagStackSize().get() + "]");
		helper.assertTrue(server.getBitSize().get() == StateEntrySize.ONE_SIXTEENTH, "bit-size default should be ONE_SIXTEENTH [got " + server.getBitSize().get() + "]");
		helper.assertTrue(server.getChangeTrackerSize().get() == 20, "change-tracker-size default should be 20 [got " + server.getChangeTrackerSize().get() + "]");
		helper.assertTrue(server.getDeleteExcessBits().get(), "delete-excess-bits default should be true [got " + server.getDeleteExcessBits().get() + "]");
		helper.assertTrue(server.getLightFactorMultiplier().get() == 1.0d, "light-factor-multiplier default should be 1.0 [got " + server.getLightFactorMultiplier().get() + "]");
		helper.assertTrue(!server.getRequireChiselInOffHandForBitBreaking().get(), "require-chisel-in-off-hand-for-bit-breaking default should be false [got " + server.getRequireChiselInOffHandForBitBreaking().get() + "]");

		final ICommonConfiguration common = ICommonConfiguration.getInstance();

		helper.assertTrue(common.getEnableHelp().get(), "enable-help default should be true [got " + common.getEnableHelp().get() + "]");
		helper.assertTrue(common.getCollisionBoxCacheSize().get() == 10000L, "collision-box cache size default should be 10000 [got " + common.getCollisionBoxCacheSize().get() + "]");
		helper.assertTrue(common.getClassMetadataCacheSize().get() == 10000L, "class metadata cache size default should be 10000 [got " + common.getClassMetadataCacheSize().get() + "]");

		final int avail = Runtime.getRuntime().availableProcessors();
		final int expected = Math.max(1, Math.min(avail, Math.max(1, avail) / 2));
		helper.assertTrue(common.getBlockSaveThreadCount().get() == expected, "block-save thread count should be the clamped half of available processors [got " + common.getBlockSaveThreadCount().get() + "] expected " + expected + " on " + avail + " processors");

		helper.succeed();
	}
}

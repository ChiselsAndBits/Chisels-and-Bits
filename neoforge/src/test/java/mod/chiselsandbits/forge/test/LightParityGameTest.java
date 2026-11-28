package mod.chiselsandbits.forge.test;

import static mod.chiselsandbits.forge.test.Levels.placeChiseled;

import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.block.ChiseledBlock;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Lighting parity for {@link ChiseledBlock}: seeding a chiseled block with a single bit of a vanilla block must
 * surface that block's light emission, light-dampening and skylight propagation through the block-state properties
 * {@link ChiseledBlock} derives from the mutable statistics.
 *
 * <p>Each test seeds exactly one non-air bit into an otherwise-empty chiseled block — sparse seeding keeps the block
 * entity intact (a full cube would instead convert to a plain block) and reads the resulting properties back from the
 * world state at {@code (2, 2, 2)}. The skylight flag is compared against the source block's own
 * {@code propagatesSkylightDown()} — the exact method {@link ChiseledBlock} feeds its statistics — so it can never be a
 * false positive from an accessor mismatch.
 */
final class LightParityGameTest {
	private static final BlockPos BLOCK_POS = new BlockPos(2, 2, 2);

	private static BlockInformation glowstone() {
		return new BlockInformation(Blocks.GLOWSTONE.defaultBlockState(), Optional.empty());
	}

	private static BlockInformation vine() {
		return new BlockInformation(Blocks.VINE.defaultBlockState(), Optional.empty());
	}

	static void glowstoneBitEmitsFullEmissionLevel(final GameTestHelper helper) {
		try {
			final SimpleSnapshot snapshot = BitFixtures.empty();
			BitFixtures.set(snapshot, 0, 0, 0, glowstone());
			placeChiseled(helper, BLOCK_POS, snapshot);

			final BlockState state = helper.getBlockState(BLOCK_POS);
			helper.assertTrue(state.getBlock() instanceof ChiseledBlock, "glowstone bit must keep the block a chiseled block (block entity lost)");

			final int emissionLevel = state.getValue(ChiseledBlock.LIGHT_EMISSION_LEVEL);
			helper.assertTrue(emissionLevel == LightEngine.MAX_LEVEL, "glowstone single-bit should emit at the ceiling (" + LightEngine.MAX_LEVEL + ") but got " + emissionLevel);

			final int blockLevel = state.getValue(ChiseledBlock.LIGHT_BLOCK_LEVEL);
			helper.assertTrue(blockLevel == 0, "glowstone single-bit blocks no light (dampening 0) but got " + blockLevel);

			helper.succeed();
		} catch (final Throwable t) {
			helper.fail("glowstone_bit_emits_full_level failed with exception: " + t);
		}
	}

	static void stoneBitBlocksSkylightDoesNotBlockLight(final GameTestHelper helper) {
		try {
			final SimpleSnapshot snapshot = BitFixtures.empty();
			BitFixtures.set(snapshot, 0, 0, 0, BitFixtures.stone());
			placeChiseled(helper, BLOCK_POS, snapshot);

			final BlockState state = helper.getBlockState(BLOCK_POS);
			helper.assertTrue(state.getBlock() instanceof ChiseledBlock, "stone bit must keep the block a chiseled block (block entity lost)");

			helper.assertTrue(
					state.getValue(ChiseledBlock.PROPAGATES_SKYLIGHT).booleanValue() == Blocks.STONE.defaultBlockState().propagatesSkylightDown(),
					"stone single-bit skylight flag must match the source block's propagatesSkylightDown() but PROPAGATES_SKYLIGHT=" + state.getValue(ChiseledBlock.PROPAGATES_SKYLIGHT).booleanValue());

			final int blockLevel = state.getValue(ChiseledBlock.LIGHT_BLOCK_LEVEL);
			helper.assertTrue(blockLevel == 0, "stone single-bit blocks no light (dampening 0) but got " + blockLevel);

			helper.succeed();
		} catch (final Throwable t) {
			helper.fail("stone_bit_blocks_skylight_does_not_block_light failed with exception: " + t);
		}
	}

	static void vineBitPropagatesSkylight(final GameTestHelper helper) {
		try {
			final SimpleSnapshot snapshot = BitFixtures.empty();
			BitFixtures.set(snapshot, 0, 0, 0, vine());
			placeChiseled(helper, BLOCK_POS, snapshot);

			final BlockState state = helper.getBlockState(BLOCK_POS);
			helper.assertTrue(state.getBlock() instanceof ChiseledBlock, "vine bit must keep the block a chiseled block (block entity lost)");

			helper.assertTrue(
					state.getValue(ChiseledBlock.PROPAGATES_SKYLIGHT).booleanValue() == Blocks.VINE.defaultBlockState().propagatesSkylightDown(),
					"vine single-bit skylight flag must match the source block's propagatesSkylightDown() but PROPAGATES_SKYLIGHT=" + state.getValue(ChiseledBlock.PROPAGATES_SKYLIGHT).booleanValue());

			final int emissionLevel = state.getValue(ChiseledBlock.LIGHT_EMISSION_LEVEL);
			helper.assertTrue(emissionLevel == 0, "vine single-bit emits no light but got " + emissionLevel);

			helper.succeed();
		} catch (final Throwable t) {
			helper.fail("vine_bit_propagates_skylight failed with exception: " + t);
		}
	}
}

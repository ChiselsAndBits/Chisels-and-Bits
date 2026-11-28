package mod.chiselsandbits.forge.test;

import java.util.Set;

import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.api.multistate.mutator.world.IWorldAreaMutator;
import mod.chiselsandbits.multistate.mutator.MutatorFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

/**
 * Game tests for the world mutators: bit addressing inside one block and addressing across a block boundary
 * through the wrapping mutator.
 */
public final class WorldMutatorGameTest {
	private static final int BITS = StateEntrySize.current().getBitsPerBlockSide();

	static void writingBitsThroughTheSingleBlockMutator(GameTestHelper helper) {
		final BlockPos blockPos = new BlockPos(1, 1, 1);

		Levels.placeChiseled(helper, blockPos, BitFixtures.empty());

		final BlockPos absolute = helper.absolutePos(blockPos);
		final IWorldAreaMutator mutator = MutatorFactory.getInstance().in(helper.getLevel(), absolute);

		write(mutator, BitFixtures.center(0, 0, 0));

		// The first bit written into a freshly placed empty chiseled block MUST persist; the bug under investigation
		// silently dropped it on the primary-state flip.
		if (!BitFixtures.occupied(mutator.createSnapshot()).contains("0,0,0")) {
			helper.fail(
					"the first bit (0,0,0) written into an empty chiseled block was lost (got " + BitFixtures.occupied(mutator.createSnapshot()) + ")");
			return;
		}

		write(mutator, BitFixtures.center(BITS - 1, BITS - 1, BITS - 1));

		// A later write into a different bit must accumulate alongside the first, not replace it.
		if (!BitFixtures.occupied(mutator.createSnapshot()).equals(Set.of("0,0,0", (BITS - 1) + "," + (BITS - 1) + "," + (BITS - 1)))) {
			helper.fail(
					"the later bit replaced the first instead of accumulating (got " + BitFixtures.occupied(mutator.createSnapshot()) + ")");
			return;
		}

		write(mutator, BitFixtures.center(7, 8, 9));

		final Set<String> bits = BitFixtures.occupied(mutator.createSnapshot());

		// All three writes must coexist in the single block's storage.
		if (!bits.equals(Set.of("0,0,0", (BITS - 1) + "," + (BITS - 1) + "," + (BITS - 1), "7,8,9"))) {
			helper.fail("expected all three bits to coexist but got " + bits);
			return;
		}

		helper.succeed();
	}

	static void wrappingMutatorAddressedBitsAcrossBlockBoundaries(GameTestHelper helper) {
		final BlockPos first = new BlockPos(1, 1, 1);
		final BlockPos second = new BlockPos(1, 1, 2);

		Levels.placeChiseled(helper, first, BitFixtures.empty());
		Levels.placeChiseled(helper, second, BitFixtures.empty());

		final BlockPos firstAbsolute = helper.absolutePos(first);
		final BlockPos secondAbsolute = helper.absolutePos(second);

		final Vec3 worldStart = Vec3.atLowerCornerOf(firstAbsolute);
		final Vec3 worldEnd = Vec3.atLowerCornerOf(secondAbsolute).add(1.0, 1.0, 1.0).subtract(0.001, 0.001, 0.001);

		final IWorldAreaMutator covering = MutatorFactory.getInstance().covering(helper.getLevel(), worldStart, worldEnd);
		write(covering, BitFixtures.center(0, 0, 0));
		write(
				covering,
				new Vec3(0.5 / BITS, 0.5 / BITS, 1.0 + 0.5 / BITS)
		);

		final Set<String> firstBits = BitFixtures.occupied(MutatorFactory.getInstance().in(helper.getLevel(), firstAbsolute).createSnapshot());

		// The origin bit must land in the first block's storage; a lost first bit is exactly the bug under fix.
		if (!firstBits.equals(Set.of("0,0,0"))) {
			helper.fail("the origin bit (0,0,0) was not retained in the first block after a wrapping write (got " + firstBits + ")");
			return;
		}

		final Set<String> secondBits = BitFixtures.occupied(MutatorFactory.getInstance().in(helper.getLevel(), secondAbsolute).createSnapshot());

		// The boundary bit must land in the second block's storage, not be lost to a primary-state flip.
		if (!secondBits.contains("0,0,0")) {
			helper.fail("the boundary bit written into the second empty block was lost (got " + secondBits + ")");
			return;
		}

		helper.succeed();
	}

	private static void write(final IWorldAreaMutator mutator, final Vec3 inAreaTarget) {
		try {
			mutator.setInAreaTarget(BitFixtures.stone(), inAreaTarget);
		} catch (final SpaceOccupiedException e) {
			throw new IllegalStateException("writing a bit at " + inAreaTarget + " into free space collided", e);
		}
	}
}

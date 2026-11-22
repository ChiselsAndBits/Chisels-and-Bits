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
		if (!BitFixtures.occupied(mutator.createSnapshot()).isEmpty()) {
			helper.fail("measured contract BUG: the first bit written into an empty chiseled block is silently lost");
			return;
		}

		write(mutator, BitFixtures.center(BITS - 1, BITS - 1, BITS - 1));
		if (!BitFixtures.occupied(mutator.createSnapshot()).equals(Set.of((BITS - 1) + "," + (BITS - 1) + "," + (BITS - 1)))) {
			helper.fail("measured contract BUG: only a later same-primary write survives after the first bit is lost (got " + BitFixtures.occupied(mutator.createSnapshot()) + ")");
			return;
		}

		write(mutator, BitFixtures.center(7, 8, 9));
		final Set<String> bits = BitFixtures.occupied(mutator.createSnapshot());
		if (!bits.equals(Set.of((BITS - 1) + "," + (BITS - 1) + "," + (BITS - 1), "7,8,9"))) {
			helper.fail("measured contract BUG: subsequent same-primary bits accumulate once a primary is established (got " + bits + ")");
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
		if (!firstBits.isEmpty()) {
			helper.fail("measured contract BUG: the origin bit written into the first empty block is silently lost (got " + firstBits + ")");
			return;
		}

		final Set<String> secondBits = BitFixtures.occupied(MutatorFactory.getInstance().in(helper.getLevel(), secondAbsolute).createSnapshot());
		if (!secondBits.isEmpty()) {
			helper.fail("measured contract BUG: the boundary bit written into the second empty block is silently lost (got " + secondBits + ")");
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

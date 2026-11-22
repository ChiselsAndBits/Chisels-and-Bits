package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;

import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.api.multistate.accessor.IStateEntryInfo;
import mod.chiselsandbits.multistate.snapshot.MultiBlockMultiStateSnapshot;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Accessor contract tests for the snapshot types: bit addressing, occupancy rules and boundary behaviour.
 */
class SnapshotAccessorTest {
	private static final int BITS = BitFixtures.BITS;

	@Test
	void streamCoversEveryBitPosition() {
		final SimpleSnapshot snapshot = BitFixtures.single();

		assertEquals(BITS * BITS * BITS, snapshot.stream().count(), "a single-block snapshot spans every bit slot");
		assertEquals(1, BitFixtures.count(snapshot));
	}

	@Test
	void getInAreaTargetFindsTheStoredBitAtItsCentre() {
		final SimpleSnapshot snapshot = BitFixtures.single();
		final Optional<IStateEntryInfo> entry = snapshot.getInAreaTarget(BitFixtures.center(0, 0, 0));

		assertTrue(entry.isPresent(), "the stored bit must be readable at its centre");
		assertEquals(BitFixtures.stone(), entry.get().getBlockInformation());
		assertEquals(new Vec3(0.0, 0.0, 0.0), entry.get().getStartPoint(), "the bit at the block origin starts at zero");
	}

	@Test
	void getInAreaTargetIsEmptyForAir() {
		assertTrue(BitFixtures.empty().getInAreaTarget(BitFixtures.center(5, 5, 5)).isEmpty(), "untouched space is air");
	}

	@Test
	void writingIntoOccupiedSpaceIsRejected() {
		final SimpleSnapshot snapshot = BitFixtures.single();
		final Vec3 occupied = BitFixtures.center(0, 0, 0);

		try {
			snapshot.setInAreaTarget(BitFixtures.stone(), occupied);
			throw new AssertionError("SpaceOccupiedException was not raised for an occupied bit");
		} catch (final SpaceOccupiedException expected) {
			assertEquals(1, BitFixtures.count(snapshot), "a rejected write must not change the layout");
		}
	}

	@Test
	void clearingReturnsTheBitToAir() {
		final SimpleSnapshot snapshot = BitFixtures.single();

		snapshot.clearInAreaTarget(BitFixtures.center(0, 0, 0));

		assertTrue(snapshot.getInAreaTarget(BitFixtures.center(0, 0, 0)).isEmpty(), "the cleared bit must be air");
		assertEquals(0, BitFixtures.count(snapshot));
	}

	@Test
	void targetsOutsideTheBlockAreRejected() {
		final SimpleSnapshot snapshot = BitFixtures.full(BitFixtures.stone());

		assertFalse(snapshot.isInside(new Vec3(1.0, 0.5, 0.5)), "the far face is exclusive");
		assertFalse(snapshot.isInside(new Vec3(0.5, 0.5, -0.0001)), "below the origin is outside");

		try {
			snapshot.getInAreaTarget(new Vec3(1.0, 0.5, 0.5));
			throw new AssertionError("reading at x=1 must be rejected");
		} catch (final IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("not in the current area"), expected.getMessage());
		}
	}

	@Test
	void multiBlockSnapshotsAddressBitsAcrossBlockBoundaries() {
		final SimpleSnapshot left = BitFixtures.empty();
		BitFixtures.set(left, BITS - 1, 0, 0, BitFixtures.stone());

		final SimpleSnapshot right = BitFixtures.empty();
		BitFixtures.set(right, 0, 0, 0, BitFixtures.stone());

		final MultiBlockMultiStateSnapshot snapshot = new MultiBlockMultiStateSnapshot(
				Map.of(
						BlockPos.ZERO, left,
						new BlockPos(1, 0, 0), right
				),
				new Vec3(0.0, 0.0, 0.0),
				new Vec3(1.0, 0.0, 0.0)
		);

		final Optional<IStateEntryInfo> inLeft = snapshot.getInAreaTarget(new Vec3(15.5 / BITS, 0.5 / BITS, 0.5 / BITS));
		assertTrue(inLeft.isPresent(), "the last bit of the left block must be reachable");
		assertEquals(new Vec3((BITS - 1) / (double) BITS, 0.0, 0.0), inLeft.get().getStartPoint());

		final Optional<IStateEntryInfo> inRight = snapshot.getInAreaTarget(new Vec3(1.0 + 0.5 / BITS, 0.5 / BITS, 0.5 / BITS));
		assertTrue(inRight.isPresent(), "the first bit of the right block must be reachable");
		assertEquals(new Vec3(0.0, 0.0, 0.0), inRight.get().getStartPoint(), "sub-snapshots report block-local start points");

		assertEquals(2, BitFixtures.count(snapshot), "the multi-block stream sees both bits");
	}

	@Test
	void multiBlockSnapshotsRejectMissingBlocks() {
		final SimpleSnapshot only = BitFixtures.empty();

		final MultiBlockMultiStateSnapshot snapshot = new MultiBlockMultiStateSnapshot(
				Map.of(BlockPos.ZERO, only),
				new Vec3(0.0, 0.0, 0.0),
				new Vec3(0.0, 0.0, 0.0)
		);

		try {
			snapshot.getInBlockTarget(new BlockPos(1, 0, 0), new Vec3(0.5, 0.5, 0.5));
			throw new AssertionError("reading outside the snapshot must be rejected");
		} catch (final IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("not in the current snapshot"), expected.getMessage());
		}
	}
}

/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */

package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Function;

import mod.chiselsandbits.api.multistate.accessor.IAreaAccessor;
import mod.chiselsandbits.api.multistate.mutator.IGenerallyModifiableAreaMutator;
import mod.chiselsandbits.multistate.mutator.MutatorFactory;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.registrars.ModModificationOperation;
import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;

/**
 * Tier B (booted JUnit, {@code :neoforge:testJunit}): the modification-table operations are registry entries, so
 * applying them needs booted registries. Each operation is applied to a cloned snapshot mutator and the resulting
 * bit set is asserted literally, which pins the quarter-turn directions (a positive quarter turn around Y maps
 * {@code (x, y, z)} to {@code (z, y, 15 - x)}) and the mirror planes.
 */
final class PatternModificationOperationTest {
	private static final int[][] L_SHAPE = {{2, 3, 4}, {2, 3, 5}, {3, 3, 4}};

	private static SimpleSnapshot lShape() {
		final SimpleSnapshot snapshot = BitFixtures.empty();

		for (final int[] bit : L_SHAPE) {
			BitFixtures.set(snapshot, bit[0], bit[1], bit[2], BitFixtures.stone());
		}

		return snapshot;
	}

	private static Set<String> occupiedBits(final IAreaAccessor accessor) {
		final Set<String> bits = new TreeSet<>();

		accessor.stream().forEach(entry -> {
			if (!entry.getBlockInformation().isAir()) {
				bits.add(BitFixtures.toBit(entry.getStartPoint()));
			}
		});

		return bits;
	}

	private static Set<String> applyToSnapshot(
			final Consumer<IGenerallyModifiableAreaMutator> operation,
			final SimpleSnapshot seed
	) {
		final IGenerallyModifiableAreaMutator mutator = MutatorFactory.getInstance().clonedFromAccessor(seed);
		operation.accept(mutator);

		return occupiedBits(mutator);
	}

	private static Set<String> mapBits(final Function<int[], int[]> mapping) {
		final Set<String> rotated = new TreeSet<>();

		for (final int[] bit : L_SHAPE) {
			final int[] target = mapping.apply(bit);
			rotated.add(target[0] + "," + target[1] + "," + target[2]);
		}

		return rotated;
	}

	@Test
	void rotateAroundYTurnsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {bit[2], bit[1], 15 - bit[0]}),
				applyToSnapshot(ModModificationOperation.ROTATE_AROUND_Y.get()::apply, lShape())
		);
	}

	@Test
	void rotateAroundXTurnsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {bit[0], 15 - bit[2], bit[1]}),
				applyToSnapshot(ModModificationOperation.ROTATE_AROUND_X.get()::apply, lShape())
		);
	}

	@Test
	void rotateAroundZTurnsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {15 - bit[1], bit[0], bit[2]}),
				applyToSnapshot(ModModificationOperation.ROTATE_AROUND_Z.get()::apply, lShape())
		);
	}

	@Test
	void mirrorOverXFlipsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {15 - bit[0], bit[1], bit[2]}),
				applyToSnapshot(ModModificationOperation.MIRROR_OVER_X.get()::apply, lShape())
		);
	}

	@Test
	void mirrorOverYFlipsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {bit[0], 15 - bit[1], bit[2]}),
				applyToSnapshot(ModModificationOperation.MIRROR_OVER_Y.get()::apply, lShape())
		);
	}

	@Test
	void mirrorOverZFlipsTheL() {
		assertEquals(
				mapBits((bit) -> new int[] {bit[0], bit[1], 15 - bit[2]}),
				applyToSnapshot(ModModificationOperation.MIRROR_OVER_Z.get()::apply, lShape())
		);
	}

	@Test
	void fourQuarterTurnsAreTheIdentity() {
		final SimpleSnapshot seed = lShape();
		final IGenerallyModifiableAreaMutator mutator = MutatorFactory.getInstance().clonedFromAccessor(seed);

		mutator.rotate(Direction.Axis.Y, 4);

		assertEquals(occupiedBits(seed), occupiedBits(mutator));
	}
}

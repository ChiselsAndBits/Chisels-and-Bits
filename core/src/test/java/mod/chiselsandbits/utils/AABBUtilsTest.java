package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

class AABBUtilsTest {
	private static final AABB UNIT = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);

	@Test
	void directionalValueIsTheFaceTheDirectionPointsOutOf() {
		// In Minecraft, NORTH is -Z, SOUTH is +Z, WEST is -X, EAST is +X.
		assertEquals(0.0, AABBUtils.getDirectionalValue(UNIT, Direction.NORTH));
		assertEquals(1.0, AABBUtils.getDirectionalValue(UNIT, Direction.SOUTH));
		assertEquals(0.0, AABBUtils.getDirectionalValue(UNIT, Direction.WEST));
		assertEquals(1.0, AABBUtils.getDirectionalValue(UNIT, Direction.EAST));
		assertEquals(1.0, AABBUtils.getDirectionalValue(UNIT, Direction.UP));
		assertEquals(0.0, AABBUtils.getDirectionalValue(UNIT, Direction.DOWN));
	}

	@Test
	void boxesTouchingOnAFaceAreNeighbors() {
		assertTrue(AABBUtils.areBoxesNeighbors(UNIT, new AABB(0.0, 0.0, -1.0, 1.0, 1.0, 0.0), Direction.NORTH));
		assertTrue(AABBUtils.areBoxesNeighbors(UNIT, new AABB(0.0, 0.0, 1.0, 1.0, 1.0, 2.0), Direction.SOUTH));
		assertTrue(AABBUtils.areBoxesNeighbors(UNIT, new AABB(-1.0, 0.0, 0.0, 0.0, 1.0, 1.0), Direction.WEST));
		assertTrue(AABBUtils.areBoxesNeighbors(UNIT, new AABB(1.0, 0.0, 0.0, 2.0, 1.0, 1.0), Direction.EAST));
	}

	@Test
	void boxesWithAGapAreNotNeighbors() {
		assertFalse(AABBUtils.areBoxesNeighbors(UNIT, new AABB(0.0, 0.0, -2.0, 1.0, 1.0, -1.0), Direction.NORTH));
	}

	@Test
	void boxesOffsetOnTheCrossAxisAreNotNeighbors() {
		assertFalse(AABBUtils.areBoxesNeighbors(UNIT, new AABB(0.0, 1.0, -1.0, 1.0, 2.0, 0.0), Direction.NORTH));
	}

	@Test
	void neighbourCheckIsSymmetric() {
		final List<AABB> column = List.of(
				new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0),
				new AABB(0.0, 0.0, -1.0, 1.0, 1.0, 0.0),
				new AABB(0.0, 0.0, -2.0, 1.0, 1.0, -1.0)
		);

		for (int index = 0; index < column.size() - 1; index++) {
			assertTrue(
					AABBUtils.areBoxesNeighbors(column.get(index), column.get(index + 1), Direction.NORTH),
					"column segment " + index + " should touch the next one"
			);
			assertTrue(
					AABBUtils.areBoxesNeighbors(column.get(index + 1), column.get(index), Direction.SOUTH),
					"the reverse direction should also be a neighbour"
			);
		}
	}

	@Test
	void randomBoxesWithAGapNeverRegisterAsNeighbors() {
		final Random random = new Random(20261121L);

		for (int iteration = 0; iteration < 200; iteration++) {
			final double x = random.nextDouble() * 8.0;
			final double y = random.nextDouble() * 8.0;
			final double z = random.nextDouble() * 8.0;
			final double gap = 0.25 + random.nextDouble();

			final AABB left = new AABB(x, y, z, x + 1.0, y + 1.0, z + 1.0);
			final AABB right = new AABB(x + 1.0 + gap, y, z, x + 2.0 + gap, y + 1.0, z + 1.0);

			assertFalse(AABBUtils.areBoxesNeighbors(left, right, Direction.EAST), "gap of " + gap + " was accepted as a neighbour");
		}
	}
}

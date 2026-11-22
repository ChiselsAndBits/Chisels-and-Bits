package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;

class VoxelShapeUtilsTest {
	private static final AABB UNIT = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);

	private static void assertBox(final AABB expected, final AABB actual, final String message) {
		// Negated zeros make `AABB.equals` reject geometrically identical boxes.
		assertEquals(round(expected.minX), round(actual.minX), message + " (minX)");
		assertEquals(round(expected.minY), round(actual.minY), message + " (minY)");
		assertEquals(round(expected.minZ), round(actual.minZ), message + " (minZ)");
		assertEquals(round(expected.maxX), round(actual.maxX), message + " (maxX)");
		assertEquals(round(expected.maxY), round(actual.maxY), message + " (maxY)");
		assertEquals(round(expected.maxZ), round(actual.maxZ), message + " (maxZ)");
	}

	private static double round(final double value) {
		return Math.round(value * 1_000_000.0) / 1_000_000.0;
	}

	@Test
	void noRotationKeepsTheBox() {
		assertEquals(UNIT, VoxelShapeUtils.rotate(UNIT, Rotation.NONE));
	}

	@Test
	void clockwiseQuarterRotationMapsZOntoX() {
		assertBox(new AABB(-1.0, 0.0, 0.0, 0.0, 1.0, 1.0), VoxelShapeUtils.rotate(UNIT, Rotation.CLOCKWISE_90), "clockwise 90");
	}

	@Test
	void halfRotationFlipsBothHorizontalAxes() {
		assertBox(new AABB(-1.0, 0.0, -1.0, 0.0, 1.0, 0.0), VoxelShapeUtils.rotate(UNIT, Rotation.CLOCKWISE_180), "half rotation");
	}

	@Test
	void counterclockwiseQuarterRotationMapsXOntoZ() {
		assertBox(new AABB(0.0, 0.0, -1.0, 1.0, 1.0, 0.0), VoxelShapeUtils.rotate(UNIT, Rotation.COUNTERCLOCKWISE_90), "counterclockwise 90");
	}

	@Test
	void fourQuarterRotationsReturnTheOriginalBox() {
		AABB box = new AABB(0.25, 0.0, 0.0, 0.75, 1.0, 0.5);

		for (int i = 0; i < 4; i++) {
			box = VoxelShapeUtils.rotate(box, Rotation.CLOCKWISE_90);
		}

		assertEquals(new AABB(0.25, 0.0, 0.0, 0.75, 1.0, 0.5), box);
	}

	@Test
	void horizontalRotationMatchesTheFacingSemantics() {
		assertEquals(UNIT, VoxelShapeUtils.rotateHorizontal(UNIT, Direction.NORTH));
		assertEquals(VoxelShapeUtils.rotate(UNIT, Rotation.CLOCKWISE_180), VoxelShapeUtils.rotateHorizontal(UNIT, Direction.SOUTH));
		assertEquals(VoxelShapeUtils.rotate(UNIT, Rotation.CLOCKWISE_90), VoxelShapeUtils.rotateHorizontal(UNIT, Direction.EAST));
		assertEquals(VoxelShapeUtils.rotate(UNIT, Rotation.COUNTERCLOCKWISE_90), VoxelShapeUtils.rotateHorizontal(UNIT, Direction.WEST));
	}

	@Test
	void rotatingToUpTwiceRestoresTheOriginalBox() {
		final List<AABB> boxes = List.of(
				UNIT,
				new AABB(0.0, 0.0, 0.0, 0.5, 0.5, 1.0),
				new AABB(0.25, 0.0, 0.25, 0.75, 1.0, 0.75)
		);

		for (final AABB box : boxes) {
			final AABB rotated = VoxelShapeUtils.rotate(VoxelShapeUtils.rotate(box, Direction.UP), Direction.UP);
			assertEquals(box, rotated, "rotating to UP is a half turn about the X axis; applied twice it must be the identity");
		}
	}
}

package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

class DirectionUtilsTest {
	@Test
	void excludesBothDirectionsOfTheGivenAxis() {
		final List<Direction> offAxis = DirectionUtils.getNotOnAxisOf(Direction.NORTH);

		assertTrue(offAxis.contains(Direction.UP));
		assertTrue(offAxis.contains(Direction.DOWN));
		assertTrue(offAxis.contains(Direction.EAST));
		assertTrue(offAxis.contains(Direction.WEST));
		assertEquals(4, offAxis.size(), "only the two directions of the Z axis should be excluded");
	}

	@Test
	void resolvesAxisAlignedVectorsToTheirDirection() {
		assertEquals(Optional.of(Direction.UP), DirectionUtils.getDirectionVectorIfAligned(new Vec3(0.0, 1.0, 0.0)));
		assertEquals(Optional.of(Direction.DOWN), DirectionUtils.getDirectionVectorIfAligned(new Vec3(0.0, -2.0, 0.0)));
		assertEquals(Optional.of(Direction.SOUTH), DirectionUtils.getDirectionVectorIfAligned(new Vec3(0.0, 0.0, 1.0)));
		assertEquals(Optional.of(Direction.NORTH), DirectionUtils.getDirectionVectorIfAligned(new Vec3(0.0, 0.0, -1.0)));
		assertEquals(Optional.of(Direction.EAST), DirectionUtils.getDirectionVectorIfAligned(new Vec3(1.0, 0.0, 0.0)));
		assertEquals(Optional.of(Direction.WEST), DirectionUtils.getDirectionVectorIfAligned(new Vec3(-1.0, 0.0, 0.0)));
	}

	@Test
	void rejectsDiagonalAndZeroVectors() {
		assertEquals(Optional.empty(), DirectionUtils.getDirectionVectorIfAligned(new Vec3(1.0, 1.0, 0.0)));
		assertEquals(Optional.empty(), DirectionUtils.getDirectionVectorIfAligned(new Vec3(0.0, 0.0, 0.0)));
	}

	@Test
	void directionBetweenPointsUsesTheDifferenceOfThePoints() {
		assertEquals(
				Optional.of(Direction.UP),
				DirectionUtils.getDirectionVectorBetweenIfAligned(new Vec3(0.0, 5.0, 0.0), new Vec3(0.0, 1.0, 0.0))
		);
		assertEquals(
				Optional.of(Direction.DOWN),
				DirectionUtils.getDirectionVectorBetweenIfAligned(new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, 5.0, 0.0))
		);
	}
}

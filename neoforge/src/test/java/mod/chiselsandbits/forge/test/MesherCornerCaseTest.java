package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.client.model.meshing.GreedyMeshBuilder;
import mod.chiselsandbits.client.model.meshing.GreedyMeshFace;
import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Corner-case geometry for the greedy mesher: enclosed cavities, full-block shells,
 * mixed-layer merges and material boundaries.
 */
class MesherCornerCaseTest {
	private static final int BITS = StateEntrySize.current().getBitsPerBlockSide();
	private static final float UNIT = 1.0f / BITS;

	private static final BlockInformation STONE = new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	private static final BlockInformation GLASS = new BlockInformation(Blocks.GLASS.defaultBlockState(), Optional.empty());
	private static final BlockInformation AIR = BlockInformation.AIR;

	private static GreedyMeshBuilder.MaterialProvider grid(final boolean[][][] occupied, final BlockInformation material) {
		return (x, y, z) -> occupied[x][y][z] ? material : AIR;
	}

	private static boolean[][][] shell3x3WithCenterCavity() {
		final boolean[][][] cells = new boolean[BITS][BITS][BITS];

		for (int x = 0; x < 3; x++) {
			for (int y = 0; y < 3; y++) {
				for (int z = 0; z < 3; z++) {
					cells[x][y][z] = !(x == 1 && y == 1 && z == 1);
				}
			}
		}

		return cells;
	}

	@Test
	void enclosedCavityAddsSixInnerFaces() {
		final GreedyMeshFace[] faces = GreedyMeshBuilder.buildMesh(grid(shell3x3WithCenterCavity(), STONE));
		final List<GreedyMeshFace> cavityFaces = Arrays.stream(faces)
				.filter(face -> face.minVector().x() >= UNIT && face.minVector().y() >= UNIT && face.minVector().z() >= UNIT
						&& face.maxVector().x() <= 2.0f * UNIT && face.maxVector().y() <= 2.0f * UNIT && face.maxVector().z() <= 2.0f * UNIT)
				.collect(Collectors.toList());

		assertEquals(12, faces.length, "faces=" + describe(faces));
		assertEquals(6, cavityFaces.size(), "cavity faces=" + describe(faces));
		assertTrue(cavityFaces.stream().allMatch(face -> face.faceValue().equals(STONE)), "cavity material=" + describe(faces));
		assertTrue(cavityFaces.stream().map(GreedyMeshFace::normalDirection).collect(Collectors.toSet()).size() == 6, "cavity normals=" + describe(faces));
		assertTrue(cavityFaces.stream().allMatch(face ->
				inBounds(face.minVector().x()) && inBounds(face.minVector().y()) && inBounds(face.minVector().z())
				&& inBounds(face.maxVector().x()) && inBounds(face.maxVector().y()) && inBounds(face.maxVector().z())
				&& near(faceArea(face), UNIT * UNIT)),
				"cavity faces must bound the center cell: " + describe(faces));
	}

	@Test
	void fullBlockShellProducesSixMergedPlanesAndNoCavity() {
		final boolean[][][] cells = new boolean[BITS][BITS][BITS];

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					cells[x][y][z] = true;
				}
			}
		}

		final GreedyMeshFace[] faces = GreedyMeshBuilder.buildMesh(grid(cells, STONE));

		assertEquals(6, faces.length, "faces=" + describe(faces));
		assertTrue(Arrays.stream(faces).allMatch(GreedyMeshFace::isOnOuterFace), "outer flags=" + describe(faces));
	}

	@Test
	void mixedLayerGeometrySplitsMergedPlanesAtTheStep() {
		final boolean[][][] cells = new boolean[BITS][BITS][BITS];

		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				cells[x][0][z] = true;
			}
		}

		for (int x = 8; x < 16; x++) {
			for (int z = 0; z < 4; z++) {
				cells[x][0][z] = true;
			}
		}

		final GreedyMeshFace[] faces = GreedyMeshBuilder.buildMesh(grid(cells, STONE));

		assertEquals(10, faces.length, "faces=" + describe(faces));
		assertTrue(Arrays.stream(faces)
				.filter(face -> face.normalDirection() == Direction.UP)
				.allMatch(face -> near(faceArea(face), 8.0 * 8.0 * UNIT * UNIT) || near(faceArea(face), 8.0 * 4.0 * UNIT * UNIT)),
				"up faces=" + describe(faces));
		assertTrue(Arrays.stream(faces)
				.anyMatch(face -> face.normalDirection() == Direction.EAST && near(face.minVector().x(), 8.0f * UNIT) && !face.isOnOuterFace()),
				"the step between the 8x8 and 8x4 spans must mesh an inner east face: " + describe(faces));
		assertTrue(Arrays.stream(faces)
				.filter(face -> face.normalDirection() == Direction.NORTH)
				.anyMatch(face -> near(faceArea(face), 16.0 * UNIT * UNIT)),
				"the full-width north plane must merge into one face: " + describe(faces));
	}

	@Test
	void materialBoundaryProducesNoInteriorFace() {
		final boolean[][][] stoneCells = new boolean[BITS][BITS][BITS];
		final boolean[][][] glassCells = new boolean[BITS][BITS][BITS];

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					if (x < 8) {
						stoneCells[x][y][z] = true;
					} else {
						glassCells[x][y][z] = true;
					}
				}
			}
		}

		final GreedyMeshBuilder.MaterialProvider materials = (x, y, z) -> stoneCells[x][y][z] ? STONE : (glassCells[x][y][z] ? GLASS : AIR);
		final GreedyMeshFace[] faces = GreedyMeshBuilder.buildMesh(materials);

		assertEquals(10, faces.length, "faces=" + describe(faces));
		assertEquals(5, Arrays.stream(faces).filter(face -> face.faceValue().equals(STONE)).count(), "stone faces=" + describe(faces));
		assertEquals(5, Arrays.stream(faces).filter(face -> face.faceValue().equals(GLASS)).count(), "glass faces=" + describe(faces));
		assertTrue(Arrays.stream(faces).noneMatch(face -> near(face.minVector().x(), 8.0f * UNIT) && near(face.maxVector().x(), 8.0f * UNIT)),
				"the stone/glass seam must not mesh interior faces: " + describe(faces));
		assertTrue(Arrays.stream(faces)
				.anyMatch(face -> face.faceValue().equals(STONE) && face.normalDirection() == Direction.WEST),
				"west stone face missing=" + describe(faces));
	}

	private static boolean near(final double actual, final double expected) {
		return Math.abs(actual - expected) < 1e-6;
	}

	private static boolean inBounds(final float value) {
		return value >= UNIT - 1e-6f && value <= 2.0f * UNIT + 1e-6f;
	}

	private static double faceArea(final GreedyMeshFace face) {
		final float dx = face.maxVector().x() - face.minVector().x();
		final float dy = face.maxVector().y() - face.minVector().y();
		final float dz = face.maxVector().z() - face.minVector().z();

		return switch (face.normalDirection()) {
		case UP, DOWN -> dx * dz;
		case NORTH, SOUTH -> dx * dy;
		case EAST, WEST -> dy * dz;
		};
	}

	private static String describe(final GreedyMeshFace[] faces) {
		return Arrays.stream(faces)
				.map(face -> face.normalDirection() + " " + face.minVector() + ".." + face.maxVector() + " mat=" + face.faceValue().blockState().getBlock() + " outer=" + face.isOnOuterFace())
				.collect(Collectors.joining(" | "));
	}
}

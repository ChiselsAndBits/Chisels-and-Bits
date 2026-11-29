package mod.chiselsandbits.forge.test;

import static mod.chiselsandbits.forge.test.BitFixtures.BITS;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.client.model.meshing.GreedyMeshBuilder;
import mod.chiselsandbits.client.model.meshing.GreedyMeshFace;
import org.joml.Vector3f;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Geometry contract tests for {@link GreedyMeshBuilder#buildMesh(MaterialProvider)}. The mesher needs booted Minecraft
 * registries to construct {@code BlockInformation}, so these live in the NeoForge game-test tier alongside BitFixtures.
 *
 * <p>Tests build a {@code MaterialProvider} from an explicit set of occupied bit coordinates (plain 0..15 indices, one
 * stone bit per entry and air elsewhere) and assert on the faces the greedy mesher produces: which normals appear, where
 * each quad sits in normalized space, its area, and how it covers the boundary cells of its plane.
 */
final class MesherGeometryGameTest {
	private static final double BIT = 1.0 / BITS;
	private static final double EPSILON = 1e-6d;

	static void mesherEmptyProducesNoFaces(GameTestHelper helper) {
		final GreedyMeshFace[] faces = GreedyMeshBuilder.buildMesh((x, y, z) -> BlockInformation.AIR);
		helper.assertTrue(faces.length == 0, "empty provider should produce no faces but got: " + faces.length);
		helper.succeed();
	}

	static void mesherSingleBitProducesSixUnitQuads(GameTestHelper helper) {
		final GreedyMeshFace[] faces = mesh(Set.of("0,0,0"));
		helper.assertTrue(faces.length == 6, "single bit should produce six faces but got " + faces.length + ":" + describe(faces));

		final EnumSet<Direction> seen = EnumSet.noneOf(Direction.class);

		for (final GreedyMeshFace face : faces) {
			helper.assertTrue(seen.add(face.normalDirection()), "expected each direction once, duplicate: " + face.normalDirection());

			helper.assertTrue(unitCorner(face.minVector()), "single-bit min corner not on {0,BIT}: " + face.minVector());
			helper.assertTrue(unitCorner(face.maxVector()), "single-bit max corner not on {0,BIT}: " + face.maxVector());
			helper.assertTrue(near(area(face), BIT * BIT), "single-bit quad area should be bit^2 but got " + area(face));

			// Negative-normal faces sit at coordinate 0 (outer); positive-normal faces sit at the far side of the bit.
			helper.assertTrue(face.isOnOuterFace() == face.normalDirection().getAxisDirection().equals(Direction.AxisDirection.NEGATIVE),
					"isOnOuterFace mismatch for " + face.normalDirection() + ": " + face.isOnOuterFace());
		}

		helper.assertTrue(seen.equals(EnumSet.allOf(Direction.class)), "expected all six directions, got " + seen);
		helper.succeed();
	}

	static void mesherFullCubeProducesSixMergedPlanes(GameTestHelper helper) {
		final Set<String> cube = new HashSet<>();

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					cube.add(x + "," + y + "," + z);
				}
			}
		}

		final GreedyMeshFace[] faces = mesh(cube);
		helper.assertTrue(faces.length == 6, "full cube should produce six merged planes but got " + faces.length + ":" + describe(faces));

		for (final GreedyMeshFace face : faces) {
			helper.assertTrue(face.isOnOuterFace(), "every full-cube face sits on the outer boundary: " + describe(new GreedyMeshFace[]{face}));
			helper.assertTrue(near(area(face), 1.0d), "full-cube plane should cover the whole unit square but got area " + area(face));

			final Set<String> covered = planeCells(face);
			helper.assertTrue(covered.size() == BITS * BITS, "full-cube face should tile all boundary cells once, covering " + covered.size() + ": " + covered);
		}

		helper.succeed();
	}

	static void mesherSingleLayerSlabProducesMixedOuterFaces(GameTestHelper helper) {
		final Set<String> slab = new HashSet<>();

		for (int x = 0; x < BITS; x++) {
			for (int z = 0; z < BITS; z++) {
				slab.add(x + ",0," + z);
			}
		}

		final GreedyMeshFace[] faces = mesh(slab);
		helper.assertTrue(faces.length == 6, "slab should produce six faces but got " + faces.length + ":" + describe(faces));

		for (final GreedyMeshFace face : faces) {
			switch (face.normalDirection().getAxis()) {
			case X, Z:
				helper.assertTrue(face.isOnOuterFace(), "side faces of the slab sit on the outer boundary: " + describe(new GreedyMeshFace[]{face}));
				helper.assertTrue(near(area(face), BIT), "slab side face area should be one row (bit) but got " + area(face));
				break;
			case Y:
				if (face.normalDirection().getAxisDirection().equals(Direction.AxisDirection.NEGATIVE)) {
					helper.assertTrue(face.isOnOuterFace(), "bottom of the slab sits on the outer boundary: " + describe(new GreedyMeshFace[]{face}));
				} else {
					helper.assertTrue(!face.isOnOuterFace(), "top of the slab sits inside the volume: " + describe(new GreedyMeshFace[]{face}));
				}

				helper.assertTrue(near(area(face), 1.0d), "slab top/bottom should cover a full plane but got area " + area(face));
				break;
			}
		}

		helper.succeed();
	}

	private static GreedyMeshFace[] mesh(final Set<String> occupied) {
		return GreedyMeshBuilder.buildMesh((x, y, z) ->
				occupied.contains(x + "," + y + "," + z) ? BitFixtures.stone() : BlockInformation.AIR);
	}

	private static boolean near(final double a, final double b) {
		return Math.abs(a - b) < EPSILON;
	}

	private static boolean unitCorner(final Vector3f corner) {
		return (near(corner.x, 0.0d) || near(corner.x, BIT))
				&& (near(corner.y, 0.0d) || near(corner.y, BIT))
				&& (near(corner.z, 0.0d) || near(corner.z, BIT));
	}

	private static double area(final GreedyMeshFace face) {
		final Vector3f min = face.minVector();
		final Vector3f max = face.maxVector();
		switch (face.normalDirection().getAxis()) {
		case X:
			return Math.abs(max.y - min.y) * Math.abs(max.z - min.z);
		case Y:
			return Math.abs(max.x - min.x) * Math.abs(max.z - min.z);
		default:
			return Math.abs(max.x - min.x) * Math.abs(max.y - min.y);
		}
	}

	private static Set<String> planeCells(final GreedyMeshFace face) {
		final Vector3f min = face.minVector();
		final Vector3f max = face.maxVector();
		switch (face.normalDirection().getAxis()) {
		case X:
			return quad(min.y, max.y, min.z, max.z);
		case Y:
			return quad(min.x, max.x, min.z, max.z);
		default:
			return quad(min.x, max.x, min.y, max.y);
		}
	}

	private static Set<String> quad(final double minA, final double maxA, final double minB, final double maxB) {
		final int scale = BITS;
		final Set<String> cells = new HashSet<>();
		final int startA = (int) Math.floor(minA * scale + 1e-9);
		final int countA = (int) Math.round((maxA - minA) * scale);
		final int startB = (int) Math.floor(minB * scale + 1e-9);
		final int countB = (int) Math.round((maxB - minB) * scale);

		for (int i = startA; i < startA + countA; i++) {
			for (int j = startB; j < startB + countB; j++) {
				cells.add(i + "," + j);
			}
		}

		return cells;
	}

	private static String describe(final GreedyMeshFace[] faces) {
		final StringBuilder sb = new StringBuilder();

		for (final GreedyMeshFace face : faces) {
			sb.append(String.format("%s onOuter=%b area=%.6f min=%s max=%s%n",
					face.normalDirection(), face.isOnOuterFace(), area(face), face.minVector(), face.maxVector()));
		}

		return sb.toString();
	}
}

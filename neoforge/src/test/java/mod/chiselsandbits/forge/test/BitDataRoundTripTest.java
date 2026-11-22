package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import mod.chiselsandbits.aabb.AABBCompressor;
import mod.chiselsandbits.api.axissize.CollisionType;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.api.util.constants.NbtConstants;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.serialization.CompressedDataFindingCodec;
import org.junit.jupiter.api.Test;

import net.minecraft.world.phys.AABB;

/**
 * Bit data round-trips on the booted tier: fixture layouts, statistics, the compressed-data finding codec
 * and AABB compression.
 */
class BitDataRoundTripTest {
	private static final int BITS = StateEntrySize.current().getBitsPerBlockSide();

	@Test
	void fixtureLayoutsHaveTheExpectedBitCounts() {
		assertEquals(0, BitFixtures.count(BitFixtures.empty()));
		assertEquals(BITS * BITS * BITS, BitFixtures.count(BitFixtures.full(BitFixtures.stone())));
		assertEquals(1, BitFixtures.count(BitFixtures.single()));
		assertEquals(2048, BitFixtures.count(BitFixtures.checker()));
		assertEquals(256, BitFixtures.count(BitFixtures.border()));
	}

	@Test
	void statisticsReportTheDominantStateAndItsCount() {
		final SimpleSnapshot snapshot = BitFixtures.checker();
		final SimpleSnapshot.SimpleStatistics statistics = (SimpleSnapshot.SimpleStatistics) snapshot.getStatics();

		assertEquals(BitFixtures.stone(), statistics.getPrimaryState(), "the checker fixture is dominated by stone");
		assertEquals(2048, statistics.getStateCounts().get(BitFixtures.stone()));
		assertEquals(2048, statistics.getStateCounts().get(BitFixtures.air()));
	}

	@Test
	void fullSnapshotsCompressIntoBitAlignedSlabsCoveringTheBlock() {
		final SimpleSnapshot full = BitFixtures.full(BitFixtures.stone());
		final List<AABB> boxes = AABBCompressor.compressStates(full, CollisionType.NONE_AIR);

		assertFalse(boxes.isEmpty(), "a full block must produce collision boxes");
		assertTrue(boxes.stream().allMatch(box -> isBitAligned(box) && isInsideUnitCube(box)), "every box must be bit aligned and inside the block");
		assertEquals(allCells(), cellsOf(boxes), "the compressed boxes must cover exactly the occupied bits");
	}

	@Test
	void checkerSnapshotsKeepEveryBitAsItsOwnBox() {
		final SimpleSnapshot checker = BitFixtures.checker();
		final List<AABB> boxes = AABBCompressor.compressStates(checker, CollisionType.NONE_AIR);

		assertEquals(2048, boxes.size(), "isolated bits can not be merged");
		boxes.forEach(box -> assertTrue(isBitAligned(box), box + " is not aligned to the bit grid"));
		assertEquals(BitFixtures.occupied(checker), cellsOf(boxes), "the compressed boxes must cover exactly the occupied bits");
	}

	@Test
	void borderSnapshotsCompressIntoPlatesOnTheXZeroFace() {
		final SimpleSnapshot border = BitFixtures.border();
		final List<AABB> boxes = AABBCompressor.compressStates(border, CollisionType.NONE_AIR);

		boxes.forEach(box -> {
			assertTrue(isBitAligned(box), box + " is not aligned to the bit grid");
			assertEquals(0.0, box.minX, box + " must start on the x=0 face");
			assertEquals(1.0 / BITS, box.maxX, box + " must not reach past the x=0 face");
		});

		assertEquals(BitFixtures.occupied(border), cellsOf(boxes), "the compressed boxes must cover exactly the occupied face");
	}

	@Test
	void compressedDataCodecFindsThePayloadAndRoundTripsTheLayout() {
		final SimpleSnapshot snapshot = BitFixtures.checker();
		snapshot.getStatics();
		final DataResult<JsonElement> encoded = SimpleSnapshot.CODEC.encodeStart(JsonOps.INSTANCE, snapshot);
		final JsonObject payload = encoded.getOrThrow().getAsJsonObject();
		final JsonObject wrapper = new JsonObject();
		wrapper.addProperty(NbtConstants.COMPRESSED, true);
		wrapper.add(NbtConstants.DATA, payload);

		final SimpleSnapshot decoded = CompressedDataFindingCodec
				.of(SimpleSnapshot.CODEC)
				.decode(JsonOps.INSTANCE, wrapper)
				.getOrThrow()
				.getFirst();

		assertEquals(BitFixtures.occupied(snapshot), BitFixtures.occupied(decoded), "decode must restore the exact bit layout");
	}

	private static Set<String> cellsOf(final List<AABB> boxes) {
		final Set<String> cells = new TreeSet<>();

		boxes.forEach(box -> {
			final int xFrom = (int) Math.round(box.minX * BITS);
			final int xTo = (int) Math.round(box.maxX * BITS) - 1;
			final int yFrom = (int) Math.round(box.minY * BITS);
			final int yTo = (int) Math.round(box.maxY * BITS) - 1;
			final int zFrom = (int) Math.round(box.minZ * BITS);
			final int zTo = (int) Math.round(box.maxZ * BITS) - 1;

			for (int x = xFrom; x <= xTo; x++) {
				for (int y = yFrom; y <= yTo; y++) {
					for (int z = zFrom; z <= zTo; z++) {
						cells.add(x + "," + y + "," + z);
					}
				}
			}
		});

		return cells;
	}

	private static Set<String> allCells() {
		final Set<String> cells = new TreeSet<>();

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					cells.add(x + "," + y + "," + z);
				}
			}
		}

		return cells;
	}

	private static boolean isInsideUnitCube(final AABB box) {
		return box.minX >= 0.0 && box.maxX <= 1.0
				&& box.minY >= 0.0 && box.maxY <= 1.0
				&& box.minZ >= 0.0 && box.maxZ <= 1.0;
	}

	private static boolean isBitAligned(final AABB box) {
		return isAligned(box.minX) && isAligned(box.minY) && isAligned(box.minZ)
				&& isAligned(box.maxX) && isAligned(box.maxY) && isAligned(box.maxZ);
	}

	private static boolean isAligned(final double value) {
		final double scaled = value * BITS;

		return Math.abs(scaled - Math.round(scaled)) < 1.0e-6;
	}
}

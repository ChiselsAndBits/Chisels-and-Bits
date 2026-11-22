package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class CompressionUtilsTest {
	@Test
	void decompressesWhatItCompressed() throws Exception {
		final byte[] original = new byte[4096];

		for (int index = 0; index < original.length; index++) {
			original[index] = (byte) index;
		}

		final byte[] compressed = CompressionUtils.compress(original);
		final byte[] decompressed = CompressionUtils.decompress(compressed);

		assertArrayEquals(original, decompressed);
		assertTrue(compressed.length < original.length, "repetitive data should compress, was " + compressed.length);
	}

	@Test
	void roundTripsAnEmptyPayload() throws Exception {
		final byte[] original = new byte[0];

		assertArrayEquals(original, CompressionUtils.decompress(CompressionUtils.compress(original)));
	}

	@Test
	void roundTripsIncompressibleData() throws Exception {
		final Random random = new Random(20261121L);
		final byte[] original = new byte[2048];
		random.nextBytes(original);

		final byte[] compressed = CompressionUtils.compress(original);

		assertArrayEquals(original, CompressionUtils.decompress(compressed));
		assertTrue(compressed.length >= original.length, "noise should not shrink, was " + compressed.length);
	}
}

package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class SimpleMaxSizedCacheTest {
	@Test
	void evictsTheOldestKeyWhenTheLimitIsReached() {
		final SimpleMaxSizedCache<String, Integer> cache = new SimpleMaxSizedCache<>(2);

		cache.put("a", 1);
		cache.put("b", 2);
		cache.put("c", 3);

		assertNull(cache.get("a"), "the oldest key should have been evicted");
		assertEquals(2, cache.get("b"));
		assertEquals(3, cache.get("c"));
	}

	@Test
	void computesAndStoresAMissingValue() {
		final SimpleMaxSizedCache<String, Integer> cache = new SimpleMaxSizedCache<>(4);

		assertEquals(7, cache.get("missing", () -> 7));
		assertEquals(Optional.of(7), cache.getIfPresent("missing"));
	}

	@Test
	void keepsTheExistingValueOnRepeatedPuts() {
		final SimpleMaxSizedCache<String, Integer> cache = new SimpleMaxSizedCache<>(2);

		cache.put("a", 1);
		cache.put("a", 2);

		assertEquals(2, cache.get("a"));
	}

	@Test
	void clearingEmptiesTheCache() {
		final SimpleMaxSizedCache<String, Integer> cache = new SimpleMaxSizedCache<>(2);

		cache.put("a", 1);
		cache.clear();

		assertEquals(Optional.empty(), cache.getIfPresent("a"));
	}
}

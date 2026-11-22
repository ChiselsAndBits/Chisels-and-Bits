package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimpleMaxSizedListTest {
	@Test
	void trimsFromTheFrontWhenTheLimitIsExceeded() {
		final SimpleMaxSizedList<String> list = new SimpleMaxSizedList<>(() -> 2);

		list.add(0, "a");
		list.add(1, "b");
		list.add(2, "c");

		assertEquals(2, list.size());
		assertFalse(list.contains("a"), "the oldest entry should have been trimmed");
		assertTrue(list.contains("b"));
		assertTrue(list.contains("c"));
		assertEquals("b", list.get(0));
	}

	@Test
	void ignoresDuplicateEntries() {
		final SimpleMaxSizedList<String> list = new SimpleMaxSizedList<>(() -> 3);

		list.add(0, "a");
		list.add(1, "b");
		list.add(0, "b");

		assertEquals(2, list.size(), "adding an existing element must not grow the list");
	}

	@Test
	void supportsRemovalByIndex() {
		final SimpleMaxSizedList<String> list = new SimpleMaxSizedList<>(() -> 3);

		list.add(0, "a");
		list.add(1, "b");
		list.add(2, "c");

		assertEquals("b", list.remove(1));
		assertEquals(2, list.size());
		assertFalse(list.contains("b"));
	}
}

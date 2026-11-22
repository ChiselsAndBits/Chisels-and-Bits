package mod.chiselsandbits.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class StringUtilsTest {
	@Test
	void joinPutsTheDelimiterBetweenEntriesOnly() {
		assertEquals("a,b,c", StringUtils.join(",", List.of("a", "b", "c").iterator()));
	}

	@Test
	void joinOfAnEmptySourceIsEmpty() {
		assertEquals("", StringUtils.join(",", Collections.emptyIterator()));
	}

	@Test
	void joinOfASingleEntryHasNoDelimiter() {
		assertEquals("a", StringUtils.join(",", List.of("a").iterator()));
	}

	@Test
	void padExtendsShortStringsToTheRequestedLength() {
		assertEquals("ab000", StringUtils.pad("ab", 5, '0'));
	}

	@Test
	void padLeavesLongerStringsUntouched() {
		assertEquals("abcdef", StringUtils.pad("abcdef", 3, '0'));
	}

	@Test
	void padIsIdempotentOnceTheLengthIsReached() {
		assertEquals("ab00", StringUtils.pad(StringUtils.pad("ab", 4, '0'), 4, '0'));
	}
}

package mod.chiselsandbits.forge.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mod.chiselsandbits.inventory.bit.SlottedBitInventory;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;

import org.junit.jupiter.api.Test;

/**
 * Bit inventory and storage-statistic contract tests for the plain-JVM booted tier.
 *
 * <p>Bit stacks carry the {@code BLOCK_INFORMATION} data component, which can only be built once the component
 * registry is bound, so seeding inventory contents lives in {@link BitInventoryGameTest}. The assertions kept here
 * need no item stacks: they cover the empty inventory's capacity reporting and the statistics of a fully filled
 * snapshot.
 */
class BitInventoryTest {
	private static final int BITS = BitFixtures.BITS;

	@Test
	void emptyInventoryHasNoBitsAndReportsItsFullCapacity() {
		final SlottedBitInventory inventory = new SlottedBitInventory(BITS * BITS * BITS);

		assertTrue(inventory.isEmpty(), "a freshly built inventory starts with no bits");
		assertEquals(0, inventory.getMaxExtractAmount(BitFixtures.stone()), "an empty inventory can extract nothing");
		assertEquals(
				BITS * BITS * BITS * 64,
				inventory.getMaxInsertAmount(BitFixtures.stone()),
				"each slot of the empty inventory offers a single full stack of 64 bits"
		);
	}

	@Test
	void storageStatisticsCountEveryBitUnderTheFillingState() {
		final SimpleSnapshot full = BitFixtures.full(BitFixtures.stone());
		final SimpleSnapshot.SimpleStatistics statistics = (SimpleSnapshot.SimpleStatistics) full.getStatics();

		assertEquals(BITS * BITS * BITS, statistics.getStateCounts().get(BitFixtures.stone()), "a fully filled block reports every bit slot under its one state");
		assertEquals(BitFixtures.stone(), statistics.getPrimaryState(), "the dominant recorded state is the one that fills the block");
	}
}

package mod.chiselsandbits.forge.test;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.inventory.bit.SlottedBitInventory;
import mod.chiselsandbits.registrars.ModDataComponentTypes;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

/**
 * Bit inventory contract tests.
 *
 * <p>Bit stacks carry the {@code BLOCK_INFORMATION} data component, which can only be built once the component
 * registry is bound, so these tests run inside the booted game test server rather than in the plain
 * {@code testJunit} JVM. The inventory logic itself is exercised directly; no level, block entity or player is
 * involved.
 */
public final class BitInventoryGameTest {
	private static final int MAX_STACK_SIZE = 64;

	static void insertingIntoAnExistingStackGrowsItToItsMaxStack(GameTestHelper helper) {
		final FillableSlotted inventory = new FillableSlotted(1);
		inventory.place(0, bitOf(BitFixtures.stone(), 1));

		if (inventory.getMaxInsertAmount(BitFixtures.stone()) != MAX_STACK_SIZE - 1) {
			helper.fail("the seeded stack should leave room for " + (MAX_STACK_SIZE - 1) + " more bits");
			return;
		}

		inventory.insert(BitFixtures.stone(), MAX_STACK_SIZE - 1);

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != MAX_STACK_SIZE) {
			helper.fail("the seeded stack should grow to a full stack of " + MAX_STACK_SIZE + " bits");
			return;
		}

		helper.succeed();
	}

	static void insertingAndThenExtractingDrainsTheStack(GameTestHelper helper) {
		final FillableSlotted inventory = new FillableSlotted(1);
		inventory.place(0, bitOf(BitFixtures.stone(), 1));

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 1) {
			helper.fail("the seeded bit should be extractable on its own");
			return;
		}

		inventory.insert(BitFixtures.stone(), MAX_STACK_SIZE - 1);

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != MAX_STACK_SIZE) {
			helper.fail("the slot should hold a full stack after inserting the remaining bits");
			return;
		}

		inventory.extract(BitFixtures.stone(), MAX_STACK_SIZE);

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 0) {
			helper.fail("draining the entire stack should leave no bits behind");
			return;
		}

		helper.succeed();
	}

	static void insertingBeyondCapacityIsRejected(GameTestHelper helper) {
		final FillableSlotted inventory = new FillableSlotted(1);
		inventory.place(0, bitOf(BitFixtures.stone(), MAX_STACK_SIZE));

		if (inventory.canInsert(BitFixtures.stone(), 1)) {
			helper.fail("a full inventory should not accept any more bits");
			return;
		}

		try {
			inventory.insert(BitFixtures.stone(), 1);
			helper.fail("inserting beyond capacity should be rejected with an exception");
			return;
		} catch (final IllegalArgumentException e) {
			// The contract: over-insertion is refused.
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != MAX_STACK_SIZE) {
			helper.fail("the rejected insert should leave the full stack intact");
			return;
		}

		helper.succeed();
	}

	static void extractingMoreThanPresentIsRejected(GameTestHelper helper) {
		final FillableSlotted inventory = new FillableSlotted(1);
		inventory.place(0, bitOf(BitFixtures.stone(), MAX_STACK_SIZE));

		if (!inventory.canExtract(BitFixtures.stone(), MAX_STACK_SIZE)) {
			helper.fail("exactly the present amount should be extractable");
			return;
		}

		if (inventory.canExtract(BitFixtures.stone(), MAX_STACK_SIZE + 1)) {
			helper.fail("extracting more than present should be refused");
			return;
		}

		try {
			inventory.extract(BitFixtures.stone(), MAX_STACK_SIZE + 1);
			helper.fail("over-extraction should be rejected with an exception");
			return;
		} catch (final IllegalArgumentException e) {
			// The contract: over-extraction is refused.
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != MAX_STACK_SIZE) {
			helper.fail("the failed extraction should leave every bit in place");
			return;
		}

		helper.succeed();
	}

	static void identicalStateBitsAreSummedAcrossSlots(GameTestHelper helper) {
		final FillableSlotted inventory = new FillableSlotted(2);
		inventory.place(0, bitOf(BitFixtures.stone(), MAX_STACK_SIZE));
		inventory.place(1, bitOf(BitFixtures.stone(), 1));

		if (!inventory.contains(BitFixtures.stone())) {
			helper.fail("the duplicated state should be present in the inventory");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != MAX_STACK_SIZE + 1) {
			helper.fail("bits of one state spread across slots should be summed, got "
					+ inventory.getMaxExtractAmount(BitFixtures.stone()));
			return;
		}

		helper.succeed();
	}

	private static ItemStack bitOf(final BlockInformation information, final int count) {
		final ItemStack stack = new ItemStack(ModItems.ITEM_BLOCK_BIT.get());
		stack.set(ModDataComponentTypes.BLOCK_INFORMATION.get(), information);
		stack.setCount(count);
		return stack;
	}

	/** A {@link SlottedBitInventory} with a public setter, so tests can seed stacks without routing through chiselable eligibility. */
	private static final class FillableSlotted extends SlottedBitInventory {
		FillableSlotted(final int size) {
			super(size);
		}

		void place(final int index, final ItemStack stack) {
			setItem(index, stack);
		}
	}
}

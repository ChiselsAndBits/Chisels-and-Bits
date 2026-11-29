package mod.chiselsandbits.forge.test;

import java.util.UUID;

import mod.chiselsandbits.api.inventory.bit.IBitInventory;
import mod.chiselsandbits.api.inventory.management.IBitInventoryManager;
import mod.chiselsandbits.logic.BitStackPickupHandler;
import mod.chiselsandbits.registrars.ModDataComponentTypes;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Pickup boundary tests for dropped bit stacks. The handler runs the bit inventory merge directly, so the tests
 * assert what reaches the player inventory, what stays on the ground and which drops are refused.
 */
public final class BitPickupGameTest {
	private static final int PLAYER_MAIN_SIZE = 36;
	private static final int OFFHAND_SLOT = 40;

	static void bitStackIsAbsorbedIntoThePlayerBitInventory(final GameTestHelper helper) {
		final ServerPlayer player = creativePlayer(helper);
		final IBitInventory inventory = IBitInventoryManager.getInstance().create(player);

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 0) {
			helper.fail("the mock player should start without bits");
			return;
		}

		final ItemEntity drop = spawnBitDrop(helper, player, 100);

		if (!BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("a bit stack with no pickup delay must be picked up");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 100) {
			helper.fail("the whole drop should be absorbed into the player bit inventory, got "
					+ inventory.getMaxExtractAmount(BitFixtures.stone()));
			return;
		}

		if (!drop.isRemoved()) {
			helper.fail("a fully absorbed drop must be removed from the world");
			return;
		}

		helper.succeed();
	}

	static void overflowStaysOnTheGroundWhenTheInventoryIsFull(final GameTestHelper helper) {
		final ServerPlayer player = creativePlayer(helper);
		fillWithFullBitStacks(player);

		final IBitInventory inventory = IBitInventoryManager.getInstance().create(player);
		final int before = inventory.getMaxExtractAmount(BitFixtures.stone());

		final ItemEntity drop = spawnBitDrop(helper, player, 5);

		if (!BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("the handler reports success for an overflowing drop");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != before) {
			helper.fail("no bits may be inserted into a full inventory, got "
					+ inventory.getMaxExtractAmount(BitFixtures.stone()) + " of " + before);
			return;
		}

		if (drop.getItem().getCount() != 5 || drop.isRemoved()) {
			helper.fail("the overflowing drop must stay on the ground with its full count, got "
					+ drop.getItem().getCount() + " and removed=" + drop.isRemoved());
			return;
		}

		helper.succeed();
	}

	static void dropWithPickupDelayIsRefused(final GameTestHelper helper) {
		final ServerPlayer player = creativePlayer(helper);
		final IBitInventory inventory = IBitInventoryManager.getInstance().create(player);

		final ItemEntity drop = spawnBitDrop(helper, player, 10);
		drop.setPickUpDelay(60);

		if (BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("a drop inside its pickup delay must be refused");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 0 || drop.getItem().getCount() != 10) {
			helper.fail("a refused pickup must leave the drop untouched, got count "
					+ drop.getItem().getCount() + " and bits "
					+ inventory.getMaxExtractAmount(BitFixtures.stone()));
			return;
		}

		helper.succeed();
	}

	static void dropOwnedByAnotherPlayerIsRefused(final GameTestHelper helper) {
		final ServerPlayer player = creativePlayer(helper);
		final IBitInventory inventory = IBitInventoryManager.getInstance().create(player);

		final ItemEntity drop = spawnBitDrop(helper, player, 10);
		drop.setTarget(new UUID(0xdeadbeefL, 0xfeedfaceL));

		if (BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("a drop targeted at another player must be refused");
			return;
		}

		drop.setTarget(player.getUUID());

		if (!BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("the owner of a targeted drop must be able to pick it up");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 10) {
			helper.fail("the owner pickup should absorb the drop, got "
					+ inventory.getMaxExtractAmount(BitFixtures.stone()));
			return;
		}

		helper.succeed();
	}

	static void plainBlockDropIsRefused(final GameTestHelper helper) {
		final ServerPlayer player = creativePlayer(helper);
		final IBitInventory inventory = IBitInventoryManager.getInstance().create(player);

		final ItemEntity drop = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(),
				new ItemStack(Blocks.STONE));
		helper.getLevel().addFreshEntity(drop);

		if (BitStackPickupHandler.pickupItems(drop, player)) {
			helper.fail("a plain block drop is not a bit stack and must be refused");
			return;
		}

		if (inventory.getMaxExtractAmount(BitFixtures.stone()) != 0) {
			helper.fail("refusing a plain block drop must not change the bit inventory");
			return;
		}

		helper.succeed();
	}

	private static ServerPlayer creativePlayer(final GameTestHelper helper) {
		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.CREATIVE);
		return player;
	}

	private static ItemEntity spawnBitDrop(final GameTestHelper helper, final ServerPlayer player, final int count) {
		final ItemEntity drop = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(),
				bitStack(count));
		helper.getLevel().addFreshEntity(drop);
		return drop;
	}

	private static ItemStack bitStack(final int count) {
		final ItemStack stack = new ItemStack(ModItems.ITEM_BLOCK_BIT.get());
		stack.set(ModDataComponentTypes.BLOCK_INFORMATION.get(), BitFixtures.stone());
		stack.setCount(count);
		return stack;
	}

	private static void fillWithFullBitStacks(final ServerPlayer player) {
		final ItemStack template = bitStack(1);

		for (int slot = 0; slot < PLAYER_MAIN_SIZE; ++slot) {
			player.getInventory().setItem(slot, bitStack(template.getMaxStackSize()));
		}

		player.getInventory().setItem(OFFHAND_SLOT, bitStack(template.getMaxStackSize()));
	}
}

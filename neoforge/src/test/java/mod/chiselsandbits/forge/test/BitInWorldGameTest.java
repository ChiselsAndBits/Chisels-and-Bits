package mod.chiselsandbits.forge.test;

import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.registrars.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Places a chiseled block in a live level, writes two bits into it, and asserts the block holds exactly those bits.
 *
 * <p>In-area coordinates are fractions of the block; a bit on a 16x16x16 grid sits at index divided by sixteen.
 * Positions are relative to the structure origin, which {@code GameTestHelper} converts to absolute internally.
 */
final class BitInWorldGameTest {
	private static final BlockPos PLACEMENT = new BlockPos(2, 2, 2);
	private static final double BIT = 1.0 / 16.0;
	private static final Vec3 FIRST_BIT = new Vec3(0.0, 0.0, 0.0);
	private static final Vec3 SECOND_BIT = new Vec3(BIT, 0.0, 0.0);
	private static final Vec3 THIRD_BIT = new Vec3(2 * BIT, 0.0, 0.0);

	private static final BlockInformation STONE = new BlockInformation(
			Blocks.STONE.defaultBlockState(),
			Optional.empty()
	);

	private BitInWorldGameTest() {
		throw new IllegalStateException("Can not instantiate an instance of: BitInWorldGameTest. This is a utility class");
	}

	static void bitRoundTrip(final GameTestHelper helper) {
		helper.setBlock(PLACEMENT, ModBlocks.CHISELED_BLOCK.get().defaultBlockState());
		helper.assertBlockPresent(ModBlocks.CHISELED_BLOCK.get(), PLACEMENT);

		final ChiseledBlockEntity entity = helper.getBlockEntity(PLACEMENT, ChiseledBlockEntity.class);

		try {
			entity.initializeWith(BlockInformation.AIR);
			entity.setInAreaTarget(STONE, FIRST_BIT);
			entity.setInAreaTarget(STONE, SECOND_BIT);
		} catch (final SpaceOccupiedException e) {
			helper.fail("writing a bit into free space threw: " + e);
			return;
		}

		final long bits = entity.stream()
				.filter(entry -> !entry.getBlockInformation().isAir())
				.count();

		helper.assertTrue(bits == 2, "expected two non-air bits in the placed chiseled block, found " + bits);
		helper.assertTrue(
				!entity.getInAreaTarget(FIRST_BIT).get().getBlockInformation().isAir(),
				"the bit at the block origin should be stone"
		);
		helper.assertTrue(
				entity.getInAreaTarget(THIRD_BIT).get().getBlockInformation().isAir(),
				"the bit at index two should still be air"
		);

		helper.succeed();
	}
}

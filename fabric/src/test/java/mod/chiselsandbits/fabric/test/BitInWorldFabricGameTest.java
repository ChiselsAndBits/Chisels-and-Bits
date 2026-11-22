package mod.chiselsandbits.fabric.test;

import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.registrars.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Fabric-side game test. Discovered by the {@code fabric-gametest} entry point, which scans this class for
 * {@code @GameTest} methods: they must be public, non-static, void and take exactly one {@code GameTestHelper}.
 *
 * <p>The class lives in the fabric test source set, packaged as the dev-only {@code chiselsandbits_gametest}
 * mod, so the release jar never carries it.
 */
public final class BitInWorldFabricGameTest {
	private static final BlockPos PLACEMENT = new BlockPos(2, 2, 2);
	private static final double BIT = 1.0 / 16.0;
	private static final Vec3 FIRST_BIT = new Vec3(0.0, 0.0, 0.0);
	private static final Vec3 SECOND_BIT = new Vec3(BIT, 0.0, 0.0);
	private static final Vec3 THIRD_BIT = new Vec3(2 * BIT, 0.0, 0.0);

	@GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 400, setupTicks = 1)
	public void bitRoundTrip(final GameTestHelper helper) {
		helper.setBlock(PLACEMENT, ModBlocks.CHISELED_BLOCK.get().defaultBlockState());
		helper.assertBlockPresent(ModBlocks.CHISELED_BLOCK.get(), PLACEMENT);

		final ChiseledBlockEntity entity = helper.getBlockEntity(PLACEMENT, ChiseledBlockEntity.class);

		try {
			entity.initializeWith(BlockInformation.AIR);
			entity.setInAreaTarget(stone(), FIRST_BIT);
			entity.setInAreaTarget(stone(), SECOND_BIT);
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

	// Must stay lazy: the game test scanner loads this class before Chisels & Bits initializes its API,
	// so a static BlockInformation (via its codec) would hit an uninitialized variant manager.
	private static BlockInformation stone() {
		return new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	}
}

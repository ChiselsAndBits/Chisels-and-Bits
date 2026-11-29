/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */

package mod.chiselsandbits.forge.test;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

import mod.chiselsandbits.block.ChiseledBlock;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.registrars.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/**
 * Block-state rotation and mirroring of a chiseled block, the path structure machinery uses:
 * {@code ChiseledBlock.rotate} and {@code ChiseledBlock.mirror} forward to the block entity, which rotates
 * (or mirrors) the stored bits around the block center. The L-shaped seed makes every mapping observable:
 * one bit on each of the three axes.
 */
public final class ChiseledRotationGameTest {
	private static final BlockPos BLOCK_POS = new BlockPos(2, 2, 2);

	static void rotateClockwise90(final GameTestHelper helper) {
		final ChiseledBlockEntity entity = Levels.placeChiseled(helper, BLOCK_POS, lShape());

		final ChiseledBlock block = (ChiseledBlock) ModBlocks.CHISELED_BLOCK.get();
		block.rotate(helper.getBlockState(BLOCK_POS), helper.getLevel(), helper.absolutePos(BLOCK_POS), Rotation.CLOCKWISE_90);

		Levels.assertBitsEqual(
				helper,
				mapBits(L_SHAPE, (bit) -> new int[] {15 - bit[2], bit[1], bit[0]}),
				Levels.bitsOf(entity.createSnapshot()),
				"clockwise 90"
		);

		helper.succeed();
	}

	static void rotateCounterclockwise90(final GameTestHelper helper) {
		final ChiseledBlockEntity entity = Levels.placeChiseled(helper, BLOCK_POS, lShape());

		final ChiseledBlock block = (ChiseledBlock) ModBlocks.CHISELED_BLOCK.get();
		block.rotate(helper.getBlockState(BLOCK_POS), helper.getLevel(), helper.absolutePos(BLOCK_POS), Rotation.COUNTERCLOCKWISE_90);

		Levels.assertBitsEqual(
				helper,
				mapBits(L_SHAPE, (bit) -> new int[] {bit[2], bit[1], 15 - bit[0]}),
				Levels.bitsOf(entity.createSnapshot()),
				"counterclockwise 90"
		);

		helper.succeed();
	}

	static void mirrorOverX(final GameTestHelper helper) {
		final ChiseledBlockEntity entity = Levels.placeChiseled(helper, BLOCK_POS, lShape());

		final ChiseledBlock block = (ChiseledBlock) ModBlocks.CHISELED_BLOCK.get();
		block.mirror(helper.getBlockState(BLOCK_POS), helper.getLevel(), helper.absolutePos(BLOCK_POS), Mirror.FRONT_BACK);

		Levels.assertBitsEqual(
				helper,
				mapBits(L_SHAPE, (bit) -> new int[] {15 - bit[0], bit[1], bit[2]}),
				Levels.bitsOf(entity.createSnapshot()),
				"mirror over X"
		);

		helper.succeed();
	}

	/** The L: two bits along Z and one along X, at {@code 2,3,4}, {@code 2,3,5} and {@code 3,3,4}. */
	private static final int[][] L_SHAPE = {{2, 3, 4}, {2, 3, 5}, {3, 3, 4}};

	private static SimpleSnapshot lShape() {
		final SimpleSnapshot snapshot = BitFixtures.empty();

		for (final int[] bit : L_SHAPE) {
			BitFixtures.set(snapshot, bit[0], bit[1], bit[2], BitFixtures.stone());
		}

		return snapshot;
	}

	private static Set<String> mapBits(final int[][] bits, final Function<int[], int[]> mapping) {
		final Set<String> rotated = new TreeSet<>();

		for (final int[] bit : bits) {
			final int[] target = mapping.apply(bit);
			rotated.add(target[0] + "," + target[1] + "," + target[2]);
		}

		return rotated;
	}
}

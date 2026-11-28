package mod.chiselsandbits.forge.test;

import java.util.Set;

import mod.chiselsandbits.api.item.pattern.IPatternItem;
import mod.chiselsandbits.api.multistate.snapshot.IMultiStateSnapshot;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.registrars.ModPatternPlacementTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Pattern placement integration: the default placement mode writes a pattern's bits into empty space,
 * the merge mode writes them into an existing chiseled block, and a plain, non-chiseled block is rejected.
 */
public final class PatternPlacementGameTest {
	private static final BlockPos TARGET_POS = new BlockPos(1, 2, 1);

	private PatternPlacementGameTest() {
		throw new IllegalStateException("Can not instantiate an instance of: PatternPlacementGameTest.This is a utility class");
	}

	public static void patternPlacesBitsIntoEmptySpace(final GameTestHelper helper) {
		helper.setBlock(TARGET_POS, Blocks.AIR.defaultBlockState());

		final ItemStack pattern = BitFixtures.single().toItemStack().toPatternStack();
		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(0, pattern);
		player.setShiftKeyDown(true);

		final InteractionResult result = usePattern(helper, player, pattern, TARGET_POS);
		helper.assertTrue(result == InteractionResult.SUCCESS || result == InteractionResult.CONSUME, "the pattern use on the empty target did not succeed: " + result);

		final Vec3 center = Vec3.atCenterOf(helper.absolutePos(TARGET_POS));
		final ChiseledBlockEntity placed = helper.getLevel().getBlockEntity(helper.absolutePos(TARGET_POS)) instanceof ChiseledBlockEntity be ? be : null;
		helper.assertTrue(
				placed != null,
				"PROBE: target block=" + helper.getBlockState(TARGET_POS) + " at " + helper.absolutePos(TARGET_POS) + " center=" + center + " BE=" + helper.getLevel().getBlockEntity(helper.absolutePos(TARGET_POS))
		);

		final Set<String> bits = BitFixtures.occupied(placed.createSnapshot());
		helper.assertTrue(bits.contains("8,8,8"), "the pattern bit was not written into the target center: " + bits);
		helper.succeed();
	}

	public static void patternMergeWritesBitsIntoChiseledBlock(final GameTestHelper helper) {
		final ChiseledBlockEntity target = Levels.placeChiseled(helper, TARGET_POS, BitFixtures.seedBitAt(7, 7, 7));

		final ItemStack pattern = BitFixtures.single().toItemStack().toPatternStack();
		((IPatternItem) pattern.getItem()).setMode(pattern, ModPatternPlacementTypes.MERGE.get());

		final ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(0, pattern);
		player.setShiftKeyDown(true);

		final InteractionResult result = usePattern(helper, player, pattern, TARGET_POS);
		helper.assertTrue(result == InteractionResult.SUCCESS || result == InteractionResult.CONSUME, "the merge pattern use on the chiseled target did not succeed: " + result);

		final IMultiStateSnapshot placed = target.createSnapshot();
		final Set<String> bits = BitFixtures.occupied(placed);
		helper.assertTrue(bits.contains("7,7,7"), "the seed bit was lost: " + bits);
		helper.assertTrue(bits.contains("8,8,8"), "the merge pattern wrote no bits into the target: " + bits);
		helper.succeed();
	}

	public static void patternRejectedOnPlainBlock(final GameTestHelper helper) {
		helper.setBlock(TARGET_POS, Blocks.STONE.defaultBlockState());

		final ItemStack pattern = BitFixtures.single().toItemStack().toPatternStack();
		final ServerPlayer player = helper.makeMockServerPlayerInLevel();

		final InteractionResult result = usePattern(helper, player, pattern, TARGET_POS);
		helper.assertTrue(result == InteractionResult.FAIL, "the pattern was not rejected on plain stone: " + result);
		helper.succeed();
	}

	private static InteractionResult usePattern(final GameTestHelper helper, final ServerPlayer player, final ItemStack pattern, final BlockPos targetPos) {
		final BlockHitResult hit = new BlockHitResult(
				Vec3.atCenterOf(helper.absolutePos(targetPos)),
				Direction.UP,
				helper.absolutePos(targetPos),
				false
		);

		return pattern.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}
}

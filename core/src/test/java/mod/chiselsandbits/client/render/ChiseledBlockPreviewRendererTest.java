package mod.chiselsandbits.client.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import mod.chiselsandbits.api.client.render.preview.placement.PlacementPreviewRenderMode;
import mod.chiselsandbits.api.item.wireframe.IWireframeProvidingItem;
import mod.chiselsandbits.api.placement.PlacementResult;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

class ChiseledBlockPreviewRendererTest {
	@Test
	void absentOrMissedTargetDoesNotExtract() {
		final BlockHitResult miss = BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
		assertDoesNotThrow(() -> extract(null));
		assertDoesNotThrow(() -> extract(miss));
	}

	private void extract(final BlockHitResult hit) {
		ChiseledBlockPreviewRenderer.getInstance().extract(null, null, null, null, hit, null, null, null, null, null, false, false);
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void forwardsTheActualHitToWireframeAndPropagatesErrors(final boolean asWireframe) {
		final BlockHitResult hit = new BlockHitResult(new Vec3(1.25, 2.5, 3.75), Direction.WEST, new BlockPos(1, 2, 3), false);
		final RuntimeException failure = new RuntimeException("wireframe failure");
		final TestItem item = new TestItem(failure);
		assertSame(failure, assertThrows(RuntimeException.class, () -> ChiseledBlockPreviewRenderer.getInstance().extract(
				null, null, Vec3.ZERO, null, hit, item, null, PlacementResult.failure(new Vector4f()),
				PlacementPreviewRenderMode.GHOST_BLOCK_MODEL, PlacementPreviewRenderMode.GHOST_BLOCK_MODEL, false, asWireframe)));
		assertSame(hit, item.hit);
	}

	private static final class TestItem implements IWireframeProvidingItem {
		private final RuntimeException failure;
		private BlockHitResult hit;

		private TestItem(final RuntimeException failure) {
			this.failure = failure;
		}

		@Override
		public VoxelShape getWireFrame(final ItemStack stack, final Player player, final BlockHitResult hit) {
			this.hit = hit;
			throw failure;
		}

		@Override
		public Vector4f getWireFrameColor(final ItemStack stack, final Player player, final BlockHitResult hit) {
			throw new AssertionError();
		}

		@Override
		public Vec3 getTargetedPosition(final ItemStack stack, final Player player, final BlockHitResult hit) {
			throw new AssertionError();
		}
	}
}

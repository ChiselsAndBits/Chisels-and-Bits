package mod.chiselsandbits.fabric.test;

import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.registrars.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Fabric client game test: joins a flat singleplayer world through the client gametest harness, places a
 * chiseled block on the server thread, writes bits into it and reads the layout back.
 *
 * <p>The client gametest harness needs a real client (window + GL), so this runs locally, not in headless CI.
 * {@code scripts/fabric-client-gametest-check.sh} runs it and asserts the marker line in the log.
 */
public final class BitInWorldFabricClientGameTest implements FabricClientGameTest {
	private static final BlockPos TARGET = new BlockPos(0, 4, 0);
	private static final double BIT = 1.0 / 16.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		final TestSingleplayerContext world = context.worldBuilder().create();

		world.getConnection().waitForChunksDownload();

		world.getServer().runOnServer(server -> {
			final ServerLevel level = server.overworld();

			level.setBlock(TARGET, ModBlocks.CHISELED_BLOCK.get().defaultBlockState(),
					Block.UPDATE_ALL);

			final ChiseledBlockEntity entity = (ChiseledBlockEntity) level.getBlockEntity(TARGET);

			if (entity == null) {
				throw new AssertionError("no chiseled block entity at " + TARGET);
			}

			entity.initializeWith(BlockInformation.AIR);

			try {
				entity.setInAreaTarget(stone(), new Vec3(0.0, 0.0, 0.0));
				entity.setInAreaTarget(stone(), new Vec3(BIT, 0.0, 0.0));
			} catch (final SpaceOccupiedException e) {
				throw new AssertionError("writing bits into a fresh chiseled block collided: " + e, e);
			}

			final long bits = entity.stream().filter(entry -> !entry.getBlockInformation().isAir()).count();

			if (bits != 2) {
				throw new AssertionError("expected 2 bits at " + TARGET + ", found " + bits);
			}

			if (!entity.getInAreaTarget(new Vec3(2 * BIT, 0.0, 0.0)).get().getBlockInformation().isAir()) {
				throw new AssertionError("the third bit slot must be air");
			}
		});

		System.out.println("FABRIC-CLIENT-GAMETEST PASSED bit round trip at " + TARGET.toShortString());

		world.close();

		// The harness returns to the title screen when the test ends; stop the client so the
		// scripted check terminates instead of idling at the menu.
		context.runOnClient(client -> client.stop());
	}

	private static BlockInformation stone() {
		return new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	}
}

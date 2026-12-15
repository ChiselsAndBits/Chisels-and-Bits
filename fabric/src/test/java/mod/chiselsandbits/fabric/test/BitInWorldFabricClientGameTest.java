package mod.chiselsandbits.fabric.test;

import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.block.entities.ChiseledBlockEntity;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModModelProperties;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/**
 * Fabric client game test: joins a flat singleplayer world through the client gametest harness, places a
 * chiseled blocks on the server, and checks remote chunk synchronization, model data and save/reload.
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

		remoteChunkRoundTrip(context);
	}

	private static void remoteChunkRoundTrip(final ClientGameTestContext context) {
		final TestSingleplayerContext world = context.worldBuilder().create();
		world.getConnection().waitForChunksDownload();
		final TestWorldSave save = world.getWorldSave();
		final BlockPos target = world.getServer().computeOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			final ServerLevel level = player.level();
			final ChunkPos playerChunk = player.chunkPosition();
			final BlockPos pos = new BlockPos((playerChunk.x() + 2) * 16 + 1, player.blockPosition().getY(), playerChunk.z() * 16 + 1);
			level.setBlock(pos, ModBlocks.CHISELED_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
			final ChiseledBlockEntity entity = (ChiseledBlockEntity) level.getBlockEntity(pos);

			try {
				entity.setInAreaTarget(stone(), Vec3.ZERO);
			} catch (final SpaceOccupiedException e) {
				throw new AssertionError("writing into a fresh chiseled block failed", e);
			}

			return pos;
		});

		context.waitFor(client -> hasStone(client.level == null ? null : client.level.getBlockEntity(target)));
		world.getServer().runOnServer(server -> {
			final ChiseledBlockEntity entity = (ChiseledBlockEntity) server.overworld().getBlockEntity(target);

			try {
				entity.setInAreaTarget(stone(), new Vec3(BIT, 0, 0));
			} catch (final SpaceOccupiedException e) {
				throw new AssertionError("writing a second bit failed", e);
			}
		});
		context.waitFor(client -> client.level != null
				&& client.level.getBlockEntity(target) instanceof ChiseledBlockEntity entity
				&& entity.getInAreaTarget(new Vec3(BIT, 0, 0)).get().getBlockInformation().equals(stone()));
		world.getServer().runOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			final ChunkPos chunk = ChunkPos.containing(target);

			if (chunk.equals(player.chunkPosition())) {
				throw new AssertionError("test target must be outside the player's chunk");
			}

			player.connection.chunkSender.dropChunk(player, chunk);
		});
		context.waitFor(client -> client.level != null && client.level.getBlockEntity(target) == null);
		world.getServer().runOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.connection.chunkSender.markChunkPendingToSend(player.level().getChunkAt(target));
		});
		context.waitFor(client -> hasStone(client.level == null ? null : client.level.getBlockEntity(target)));
		context.waitFor(client -> hasModel(client.level == null ? null : client.level.getBlockEntity(target)));
		world.close();

		final TestSingleplayerContext reloaded = save.open();
		reloaded.getConnection().waitForChunksDownload();
		reloaded.getServer().waitFor(server -> hasStone(server.overworld().getBlockEntity(target)));
		context.waitFor(client -> hasStone(client.level == null ? null : client.level.getBlockEntity(target)));
		context.waitFor(client -> hasModel(client.level == null ? null : client.level.getBlockEntity(target)));
		reloaded.close();
		System.out.println("FABRIC-CLIENT-GAMETEST PASSED remote chunk synchronization and save reload");
	}

	private static boolean hasStone(final BlockEntity entity) {
		return entity instanceof ChiseledBlockEntity chiseled
				&& chiseled.getInAreaTarget(Vec3.ZERO).get().getBlockInformation().equals(stone());
	}

	private static boolean hasModel(final BlockEntity entity) {
		return entity instanceof ChiseledBlockEntity chiseled
				&& chiseled.getBlockModelData().getData(ModModelProperties.MODEL) != null
				&& !chiseled.getBlockModelData().getData(ModModelProperties.MODEL).parts().isEmpty();
	}

	private static BlockInformation stone() {
		return new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	}
}

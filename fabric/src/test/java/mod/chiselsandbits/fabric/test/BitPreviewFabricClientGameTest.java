package mod.chiselsandbits.fabric.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import com.mojang.blaze3d.platform.NativeImage;
import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.item.bit.IBitItemManager;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

public final class BitPreviewFabricClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		final TestSingleplayerContext world = context.worldBuilder().create();
		world.getConnection().waitForChunksDownload();
		final BlockPos target = world.getServer().computeOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			final BlockPos pos = player.blockPosition().offset(0, 1, 3);
			player.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			player.setItemInHand(InteractionHand.MAIN_HAND, IBitItemManager.getInstance()
					.create(new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty()), 64));
			return pos;
		});

		context.waitFor(client -> client.player != null && !client.player.getMainHandItem().isEmpty()
				&& client.level.getBlockState(target).is(Blocks.STONE));
		context.getInput().lookAt(target);
		context.waitTicks(30);

		if (!hasOutline(context.takeScreenshot("bit-placement-preview"), true)) {
			throw new AssertionError("stone bit placement preview is not visible");
		}

		context.runOnClient(client -> client.options.improvedTransparency().set(true));
		context.waitTicks(30);

		if (!hasOutline(context.takeScreenshot("bit-placement-preview-transparency"), true)) {
			throw new AssertionError("stone bit placement preview is not visible with improved transparency");
		}

		context.runOnClient(client -> client.options.improvedTransparency().set(false));
		context.waitTicks(20);

		context.getInput().lookAt(0, -70);
		context.waitTicks(20);

		if (hasOutline(context.takeScreenshot("bit-preview-looking-away"), true)) {
			throw new AssertionError("bit placement preview remained visible when looking away");
		}

		context.getInput().lookAt(target);
		context.waitTicks(20);
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
						.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ITEM_CHISEL_STONE.get())));
		context.waitFor(client -> client.player.getMainHandItem().is(ModItems.ITEM_CHISEL_STONE.get()));
		context.waitTicks(20);

		if (!hasOutline(context.takeScreenshot("chisel-preview"), false)) {
			throw new AssertionError("chisel preview is not visible");
		}

		world.getServer().runOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.setItemInHand(InteractionHand.OFF_HAND, IBitItemManager.getInstance()
					.create(new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty()), 64));
		});
		context.waitFor(client -> client.player.getMainHandItem().isEmpty() && !client.player.getOffhandItem().isEmpty());
		context.waitTicks(20);

		if (!hasOutline(context.takeScreenshot("offhand-bit-preview"), true)) {
			throw new AssertionError("offhand bit placement preview is not visible");
		}

		context.getInput().pressMouse(1);
		context.waitTicks(20);

		world.getServer().runOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		});
		context.waitFor(client -> client.player.getOffhandItem().isEmpty());
		context.waitTicks(20);
		final Path emptyHand = context.takeScreenshot("empty-hand");

		if (hasOutline(emptyHand, true) || hasOutline(emptyHand, false)) {
			throw new AssertionError("custom preview remained visible with empty hands");
		}

		context.runOnClient(client -> client.options.improvedTransparency().set(true));
		context.waitTicks(20);
		final Path noGhost = context.takeScreenshot("no-ghost-transparency");
		world.getServer().runOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, new SimpleSnapshot(
					new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty())).toItemStack().toBlockStack());
		});
		context.waitFor(client -> client.player.getMainHandItem().is(ModItems.CHISELED_BLOCK.get()));
		context.waitTicks(40);

		if (!hasGhostDifference(noGhost, context.takeScreenshot("chiseled-block-preview-transparency"))) {
			throw new AssertionError("chiseled block ghost is not visible with improved transparency");
		}

		context.runOnClient(client -> client.options.keyShift.setDown(true));
		context.waitTicks(30);
		context.getInput().lookAt(target);
		context.waitTicks(20);

		if (!hasOutline(context.takeScreenshot("failed-block-preview-transparency"), false)) {
			throw new AssertionError("failed chiseled block preview is not visible with improved transparency");
		}

		context.runOnClient(client -> client.options.keyShift.setDown(false));
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
						.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
		context.waitFor(client -> client.player.getMainHandItem().isEmpty());
		context.getInput().lookAt(target);
		context.waitTicks(30);
		final Path noPattern = context.takeScreenshot("no-pattern-transparency");
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
						.setItemInHand(InteractionHand.MAIN_HAND, new SimpleSnapshot(
								new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty())).toItemStack().toPatternStack()));
		context.waitFor(client -> client.player.getMainHandItem().is(ModItems.SINGLE_USE_PATTERN_ITEM.get()));
		context.waitTicks(30);

		if (!hasGhostDifference(noPattern, context.takeScreenshot("pattern-preview-transparency"))) {
			throw new AssertionError("pattern preview is not visible with improved transparency");
		}

		world.close();
		System.out.println("FABRIC-CLIENT-GAMETEST PASSED visible bit, chisel and offhand previews and look-away");
	}

	private static boolean hasGhostDifference(final Path before, final Path after) {
		try (var beforeInput = Files.newInputStream(before); var beforeImage = NativeImage.read(beforeInput);
				var afterInput = Files.newInputStream(after); var afterImage = NativeImage.read(afterInput)) {
			int changed = 0;
			final int centerX = beforeImage.getWidth() / 2;
			final int centerY = beforeImage.getHeight() / 2;

			for (int y = centerY - 30; y <= centerY + 30; y++) {
				for (int x = centerX - 30; x <= centerX + 30; x++) {
					final int a = beforeImage.getPixel(x, y);
					final int b = afterImage.getPixel(x, y);

					if (Math.abs(ARGB.red(a) - ARGB.red(b)) + Math.abs(ARGB.green(a) - ARGB.green(b))
							+ Math.abs(ARGB.blue(a) - ARGB.blue(b)) > 30) {
						changed++;
					}
				}
			}

			return changed > 100;
		} catch (final IOException e) {
			throw new AssertionError("could not read ghost preview screenshots", e);
		}
	}

	private static boolean hasOutline(final Path screenshot, final boolean placement) {
		try (var input = Files.newInputStream(screenshot); var image = NativeImage.read(input)) {
			final int centerX = image.getWidth() / 2;
			final int centerY = image.getHeight() / 2;

			for (int y = centerY - 30; y <= centerY + 30; y++) {
				for (int x = centerX - 30; x <= centerX + 30; x++) {
					final int pixel = image.getPixel(x, y);
					final int primary = placement ? ARGB.green(pixel) : ARGB.red(pixel);
					final int secondary = placement ? ARGB.red(pixel) : ARGB.green(pixel);

					if (primary > 60 && primary > secondary * 1.4 && primary > ARGB.blue(pixel) * 1.4) {
						return true;
					}
				}
			}

			return false;
		} catch (final IOException e) {
			throw new AssertionError("could not read preview screenshot", e);
		}
	}
}

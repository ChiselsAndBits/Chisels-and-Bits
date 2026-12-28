package mod.chiselsandbits.fabric.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.platform.NativeImage;
import mod.chiselsandbits.api.item.withmode.IWithModeItem;
import mod.chiselsandbits.client.screens.ToolModeSelectionScreen;
import mod.chiselsandbits.keys.KeyBindingManager;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Fabric client game test for issue #1413: pressing the "Open Tool menu" hotkey with a chisel in hand must
 * show the radial mode selection. The reporter sees the screen dim and the game pause, so the screen opening
 * itself works; what is missing is the radial widget rendering on top of it.
 *
 * <p>The test presses the real keybinding, waits for {@link ToolModeSelectionScreen} to open, then checks via
 * screenshot that the radial actually rendered: the mode icons and their white display-name text
 * (drawn with color 0xCCFFFFFF) produce bright pixels in the ring around the screen centre (the torus spans
 * radii 40..80 GUI pixels, icons and names sit at radius 60). The dimmed in-world menu background (black at
 * 25% alpha over the blurred world, so world brightness is scaled to 75%) cannot reach the brightness
 * threshold used here, and the crosshair (screen centre) and hotbar/held-item HUD text (bottom of the screen)
 * are excluded from the sampled region.
 */
public final class ToolMenuRadialFabricClientGameTest implements FabricClientGameTest {
	/** Bright pixels (all RGB channels >= {@link #MIN_CHANNEL}) required to consider the radial rendered. */
	private static final int MIN_CHANNEL = 220;
	private static final int MIN_BRIGHT_PIXELS = 15;

	@Override
	public void runTest(final ClientGameTestContext context) {
		final TestSingleplayerContext world = context.worldBuilder().create();
		world.getConnection().waitForChunksDownload();

		// The tool menu keybinding only acts on items with modes; give the player a stone chisel.
		world.getServer().computeOnServer(server -> {
			final ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ITEM_CHISEL_STONE.get()));
			return null;
		});

		context.waitFor(client -> client.player != null
				&& client.player.getMainHandItem().getItem() instanceof IWithModeItem);

		// Press the real keybinding, exactly like a player would.
		context.getInput().holdKey(options -> KeyBindingManager.getInstance().getOpenToolMenuKeybinding());
		context.waitForScreen(ToolModeSelectionScreen.class);
		context.getInput().releaseKey(options -> KeyBindingManager.getInstance().getOpenToolMenuKeybinding());

		// Let a few frames render with the screen open.
		context.waitTicks(20);

		final Path screenshot = context.takeScreenshot("tool-menu-radial-default-scale");

		final int guiScaledWidth = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
		final int guiScaledHeight = context.computeOnClient(client -> client.getWindow().getGuiScaledHeight());

		try (var input = Files.newInputStream(screenshot); NativeImage image = NativeImage.read(input)) {
			final double guiScale = image.getWidth() / (double) guiScaledWidth;
			final int bright = countRadialPixels(image, guiScale, guiScaledHeight);

			if (bright < MIN_BRIGHT_PIXELS) {
				throw new AssertionError("the tool menu radial did not render: the screen opened, but only "
						+ bright + " bright pixels were found in the mode ring, where the mode icons and names "
						+ "must be visible (gui scale " + guiScale + ")");
			}
		} catch (final IOException e) {
			throw new AssertionError("could not read the tool menu screenshot", e);
		}

		System.out.println("FABRIC-CLIENT-GAMETEST PASSED tool menu radial renders with a chisel in hand");

		world.close();
	}

	/**
	 * Counts pixels that can only come from the radial widget: bright (near-white) pixels in the annulus
	 * around the screen centre where the mode icons and their names are drawn, excluding the crosshair at
	 * the centre and the HUD strip at the bottom (hotbar and held item name).
	 */
	private static int countRadialPixels(final NativeImage image, final double guiScale, final int guiScaledHeight) {
		final int width = image.getWidth();
		final int height = image.getHeight();
		final int centerX = width / 2;
		final int centerY = height / 2;

		final double innerRadiusSq = (35.0 * guiScale) * (35.0 * guiScale);
		final double outerRadiusSq = (90.0 * guiScale) * (90.0 * guiScale);

		// The HUD hotbar and the held item name are drawn at the bottom of the screen; never sample there.
		final int hudStripTop = (int) (height - 40.0 * guiScale);

		int bright = 0;

		for (int y = 0; y < Math.min(height, hudStripTop); y++) {
			for (int x = 0; x < width; x++) {
				final double dx = x - centerX;
				final double dy = y - centerY;
				final double distanceSq = dx * dx + dy * dy;

				if (distanceSq < innerRadiusSq || distanceSq > outerRadiusSq) {
					continue;
				}

				final int pixel = image.getPixel(x, y);

				if (ARGB.red(pixel) >= MIN_CHANNEL && ARGB.green(pixel) >= MIN_CHANNEL && ARGB.blue(pixel) >= MIN_CHANNEL) {
					bright++;
				}
			}
		}

		return bright;
	}
}

package mod.chiselsandbits.fabric.test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.client.clipboard.ICreativeClipboardManager;
import mod.chiselsandbits.api.config.IClientConfiguration;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.api.item.multistate.IMultiStateItemStack;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.api.util.constants.Constants;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.multistate.snapshot.SnapshotFactory;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Creative clipboard coverage on the real client: the clipboard manager is client-only (its add path
 * refreshes the creative tab through {@code Minecraft.getInstance()}), so it can only be exercised in a
 * client game test. This covers the in-memory cache (add, dedupe, ordered removal, out-of-range removal,
 * eviction at the configured size limit) and the disk round trip: entries added through the public API are
 * written by {@code addEntry} and restored by the join-world load when a second world is created.
 *
 * <p>The client gametest harness needs a real client (window + GL), so this runs locally, not in headless CI.
 * {@code scripts/fabric-client-gametest-check.sh} runs it and asserts the marker line in the log.
 */
public final class ClipboardGameTest implements FabricClientGameTest {
	private static final int BITS = StateEntrySize.current().getBitsPerBlockSide();

	private final IMultiStateItemStack fullStone = itemOf(fullStoneSnapshot());
	private final IMultiStateItemStack checker = itemOf(checkerSnapshot());

	@Override
	public void runTest(final ClientGameTestContext context) {
		final TestSingleplayerContext world = context.worldBuilder().create();
		world.getConnection().waitForChunksDownload();

		context.runOnClient(client -> {
			final HolderLookup.Provider provider = client.level.registryAccess();
			final ICreativeClipboardManager manager = ICreativeClipboardManager.getInstance();

			manager.clear(provider);
			checkSize(manager.getClipboard(), 0, "after clearing the clipboard");

			manager.addEntry(fullStone, provider);
			checkSize(manager.getClipboard(), 1, "after the first add");
			check(manager.getClipboard().get(0).equals(fullStone), "the added entry is not the first clipboard entry");

			manager.addEntry(fullStone, provider);
			checkSize(manager.getClipboard(), 1, "after adding the same entry twice");

			final IMultiStateItemStack border = itemOf(borderSnapshot());
			manager.addEntry(checker, provider);
			manager.addEntry(border, provider);
			checkSize(manager.getClipboard(), 3, "after adding three distinct entries");
			check(manager.getClipboard().get(0).equals(fullStone), "the oldest entry was displaced");
			check(manager.getClipboard().get(1).equals(checker), "the checker entry is not the second entry");

			manager.removeEntry(0, provider);
			checkSize(manager.getClipboard(), 2, "after removing the oldest entry");
			check(manager.getClipboard().get(0).equals(checker), "the checker entry did not become the oldest");

			manager.removeEntry(-1, provider);
			manager.removeEntry(99, provider);
			checkSize(manager.getClipboard(), 2, "out-of-range removals must be no-ops");

			check(new File(Constants.MOD_ID + "/clipboard.dat").exists(), "adding an entry did not write the clipboard file");

			final int max = IClientConfiguration.getInstance().getClipboardSize().get();

			if (max > 0) {
				manager.clear(provider);

				final List<IMultiStateItemStack> seeds = new ArrayList<>();

				for (int index = 0; index <= max; index++) {
					seeds.add(itemOf(seedBit(index % BITS, index / BITS, 0)));
				}

				seeds.forEach(seed -> manager.addEntry(seed, provider));
				checkSize(manager.getClipboard(), max, "after adding one entry over the size limit");
				check(manager.getClipboard().get(0).equals(seeds.get(1)), "the oldest entry was not evicted at the size limit");
				check(manager.getClipboard().get(max - 1).equals(seeds.get(max)), "the newest entry is not the last clipboard entry");
			}

			manager.clear(provider);
			manager.addEntry(fullStone, provider);
			manager.addEntry(checker, provider);
		});

		world.close();

		final TestSingleplayerContext reloaded = context.worldBuilder().create();
		reloaded.getConnection().waitForChunksDownload();

		context.runOnClient(client -> {
			final List<IMultiStateItemStack> restored = ICreativeClipboardManager.getInstance().getClipboard();
			checkSize(restored, 2, "after reloading the world");
			check(restored.get(0).equals(fullStone), "the first entry was not restored from disk");
			check(restored.get(1).equals(checker), "the second entry was not restored from disk");
		});

		reloaded.close();

		System.out.println("FABRIC-CLIENT-GAMETEST PASSED clipboard add/dedupe/removal/eviction/disk round trip");
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static void checkSize(final List<IMultiStateItemStack> clipboard, final int expected, final String stage) {
		if (clipboard.size() != expected) {
			throw new AssertionError(stage + ": expected " + expected + " clipboard entries, found " + clipboard.size());
		}
	}

	private static IMultiStateItemStack itemOf(final SimpleSnapshot snapshot) {
		return snapshot.toItemStack();
	}

	private static SimpleSnapshot fullStoneSnapshot() {
		return new SimpleSnapshot(stone());
	}

	private static SimpleSnapshot checkerSnapshot() {
		final SimpleSnapshot snapshot = emptySnapshot();

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					if ((x + y + z) % 2 == 0) {
						set(snapshot, x, y, z);
					}
				}
			}
		}

		return snapshot;
	}

	private static SimpleSnapshot borderSnapshot() {
		final SimpleSnapshot snapshot = emptySnapshot();

		for (int y = 0; y < BITS; y++) {
			for (int z = 0; z < BITS; z++) {
				set(snapshot, 0, y, z);
			}
		}

		return snapshot;
	}

	private static SimpleSnapshot seedBit(final int x, final int y, final int z) {
		final SimpleSnapshot snapshot = emptySnapshot();
		set(snapshot, x, y, z);
		return snapshot;
	}

	private static SimpleSnapshot emptySnapshot() {
		return (SimpleSnapshot) SnapshotFactory.getInstance().singleBlock(BlockInformation.AIR);
	}

	private static void set(final SimpleSnapshot snapshot, final int x, final int y, final int z) {
		final Vec3 center = new Vec3((x + 0.5) / BITS, (y + 0.5) / BITS, (z + 0.5) / BITS);

		try {
			snapshot.setInAreaTarget(stone(), center);
		} catch (final SpaceOccupiedException e) {
			throw new IllegalStateException("bit " + x + "," + y + "," + z + " was already occupied", e);
		}
	}

	private static BlockInformation stone() {
		return new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	}
}

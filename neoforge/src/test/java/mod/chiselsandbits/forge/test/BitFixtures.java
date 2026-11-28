package mod.chiselsandbits.forge.test;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.exceptions.SpaceOccupiedException;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.api.multistate.snapshot.IMultiStateSnapshot;
import mod.chiselsandbits.multistate.snapshot.SimpleSnapshot;
import mod.chiselsandbits.multistate.snapshot.SnapshotFactory;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Bit-layout fixtures for the Minecraft-booted test tier.
 *
 * <p>Every fixture is built from plain bit coordinates (0..15 per axis at the default 1/16 entry size), so
 * expected layouts are data, not code. The bit set convention used across suites is a sorted set of
 * {@code "x,y,z"} strings, which is exactly what {@link Golden} stores.
 */
public final class BitFixtures {
	public static final int BITS = StateEntrySize.current().getBitsPerBlockSide();

	private BitFixtures() {
		throw new IllegalStateException("Can not instantiate an instance of: BitFixtures.This is a utility class");
	}

	public static BlockInformation air() {
		return BlockInformation.AIR;
	}

	public static BlockInformation stone() {
		return new BlockInformation(Blocks.STONE.defaultBlockState(), Optional.empty());
	}

	public static SimpleSnapshot empty() {
		return (SimpleSnapshot) SnapshotFactory.getInstance().singleBlock(BlockInformation.AIR);
	}

	public static SimpleSnapshot full(final BlockInformation blockInformation) {
		return new SimpleSnapshot(blockInformation);
	}

	public static SimpleSnapshot single() {
		final SimpleSnapshot snapshot = empty();
		set(snapshot, 0, 0, 0, stone());
		return snapshot;
	}

	public static SimpleSnapshot checker() {
		final SimpleSnapshot snapshot = empty();

		for (int x = 0; x < BITS; x++) {
			for (int y = 0; y < BITS; y++) {
				for (int z = 0; z < BITS; z++) {
					if ((x + y + z) % 2 == 0) {
						set(snapshot, x, y, z, stone());
					}
				}
			}
		}

		return snapshot;
	}

	public static SimpleSnapshot border() {
		final SimpleSnapshot snapshot = empty();

		for (int y = 0; y < BITS; y++) {
			for (int z = 0; z < BITS; z++) {
				set(snapshot, 0, y, z, stone());
			}
		}

		return snapshot;
	}

	public static void set(
			final SimpleSnapshot snapshot,
			final int x,
			final int y,
			final int z,
			final BlockInformation blockInformation
	) {
		if (x < 0 || x >= BITS || y < 0 || y >= BITS || z < 0 || z >= BITS) {
			throw new IllegalArgumentException("bit coordinate out of range: " + x + "," + y + "," + z);
		}

		try {
			snapshot.setInAreaTarget(blockInformation, center(x, y, z));
		} catch (final SpaceOccupiedException e) {
			throw new IllegalStateException("bit " + x + "," + y + "," + z + " was already occupied", e);
		}
	}

	public static SimpleSnapshot seedBitAt(final int x, final int y, final int z) {
		final SimpleSnapshot snapshot = empty();
		set(snapshot, x, y, z, stone());
		return snapshot;
	}

	public static Vec3 center(final int x, final int y, final int z) {
		return new Vec3((x + 0.5) / BITS, (y + 0.5) / BITS, (z + 0.5) / BITS);
	}

	public static Set<String> occupied(final IMultiStateSnapshot snapshot) {
		final Set<String> bits = new TreeSet<>();

		snapshot.stream().forEach(entry -> {
			if (!entry.getBlockInformation().isAir()) {
				bits.add(toBit(entry.getStartPoint()));
			}
		});

		return bits;
	}

	public static int count(final IMultiStateSnapshot snapshot) {
		return occupied(snapshot).size();
	}

	public static String toBit(final Vec3 startPoint) {
		return (int) Math.floor(startPoint.x() * BITS) + "," + (int) Math.floor(startPoint.y() * BITS) + "," + (int) Math.floor(startPoint.z() * BITS);
	}
}
